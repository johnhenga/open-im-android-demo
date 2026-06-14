package com.sevenapp.chathost;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import io.openim.android.ouicore.sdk.ChatCallback;
import io.openim.android.ouicore.sdk.ChatConnectionListener;
import io.openim.android.ouicore.sdk.ChatSDK;

/**
 * Stand-in host screen. Realistic flow: fetch a chat token from the mock 7app proxy
 * (app -> proxy -> CSP), then ChatSDK.login + open a chat.
 *
 *   adb shell am start -n com.sevenapp.chathost/.SpikeActivity \
 *       --es userID spike_alice --es peer spike_bob \
 *       --es proxyUrl http://192.168.1.54:8088
 */
public class SpikeActivity extends Activity {
    private static final String TAG = "SPIKE";
    private static final String DEFAULT_PROXY = "http://192.168.1.54:8088";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final String userID = getIntent().getStringExtra("userID");
        final String peer = getIntent().getStringExtra("peer");
        String p = getIntent().getStringExtra("proxyUrl");
        final String proxyUrl = p != null ? p : DEFAULT_PROXY;
        Log.e(TAG, "host start userID=" + userID + " peer=" + peer + " proxy=" + proxyUrl);

        ChatSDK.addConnectionListener(new ChatConnectionListener() {
            @Override public void onConnecting() { Log.e(TAG, "onConnecting"); }
            @Override public void onConnected() { Log.e(TAG, "onConnected"); }
            @Override public void onConnectFailed(int code, String message) { Log.e(TAG, "onConnectFailed " + code + " " + message); }
            @Override public void onTokenExpired() { Log.e(TAG, "onTokenExpired"); }
            @Override public void onTokenInvalid(String reason) { Log.e(TAG, "onTokenInvalid " + reason); }
            @Override public void onKickedOffline() { Log.e(TAG, "onKickedOffline"); }
        });

        if (userID == null) {
            Log.e(TAG, "missing userID extra");
            return;
        }

        // Fetch token from the (mock) 7app proxy off the main thread, then log in.
        new Thread(() -> {
            try {
                final String token = fetchToken(proxyUrl, userID);
                Log.e(TAG, "proxy returned token len=" + token.length());
                runOnUiThread(() -> ChatSDK.login(userID, token, new ChatCallback<String>() {
                    @Override public void onSuccess(String data) {
                        Log.e(TAG, "login onSuccess uid=" + data);
                        if (peer != null) ChatSDK.openSingleChat(SpikeActivity.this, peer);
                    }
                    @Override public void onError(int code, String message) {
                        Log.e(TAG, "login onError code=" + code + " msg=" + message);
                    }
                }));
            } catch (Exception e) {
                Log.e(TAG, "token fetch failed: " + e);
            }
        }).start();
    }

    /** POST {userID} to the proxy with a (mock) app-session Bearer; return the token. */
    private static String fetchToken(String proxyUrl, String userID) throws Exception {
        URL url = new URL(proxyUrl + "/app/chat-token");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        try {
            c.setRequestMethod("POST");
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Authorization", "Bearer mock-7app-session");
            String body = new JSONObject().put("userID", userID).put("nickname", userID).toString();
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
            int code = c.getResponseCode();
            java.io.InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
            String resp = new Scanner(in, "UTF-8").useDelimiter("\\A").next();
            if (code >= 400) throw new RuntimeException("proxy HTTP " + code + ": " + resp);
            return new JSONObject(resp).getString("token");
        } finally {
            c.disconnect();
        }
    }
}
