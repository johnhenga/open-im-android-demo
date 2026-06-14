package com.sevenapp.chathost;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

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
 * Stand-in host screen / test harness. Two entry modes:
 *  - Launched WITH intent extras (adb)  -> runs headlessly, results via logcat tag SPIKE.
 *      adb shell am start -n com.sevenapp.chathost/.SpikeActivity \
 *          --es userID demo_alice --es peer demo_bob --es proxyUrl http://192.168.1.54:8088
 *  - Launched WITHOUT extras (Run button) -> shows a small form to drive it manually.
 *
 * Either way it: fetches a token from the (mock) 7app proxy, ChatSDK.login, then opens a chat.
 */
public class SpikeActivity extends Activity {
    private static final String TAG = "SPIKE";
    private static final String DEFAULT_PROXY = "http://192.168.1.54:8088";

    private TextView status;        // non-null only in UI mode
    private final StringBuilder log = new StringBuilder();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ChatSDK.addConnectionListener(new ChatConnectionListener() {
            @Override public void onConnecting() { report("onConnecting"); }
            @Override public void onConnected() { report("onConnected ✓"); }
            @Override public void onConnectFailed(int code, String message) { report("onConnectFailed " + code + " " + message); }
            @Override public void onTokenExpired() { report("onTokenExpired"); }
            @Override public void onTokenInvalid(String reason) { report("onTokenInvalid " + reason); }
            @Override public void onKickedOffline() { report("onKickedOffline"); }
        });

        String userID = getIntent().getStringExtra("userID");
        String peer = getIntent().getStringExtra("peer");
        String proxy = getIntent().getStringExtra("proxyUrl");

        if (userID != null) {
            // Headless mode (adb): preserve the scripted flow exactly.
            startFlow(userID, peer, proxy != null ? proxy : DEFAULT_PROXY);
        } else {
            buildUi();
        }
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        final EditText userIdField = field("userID", "demo_alice");
        final EditText peerField = field("peer (optional)", "demo_bob");
        final EditText proxyField = field("proxy URL", DEFAULT_PROXY);

        Button start = new Button(this);
        start.setText("Start chat");
        root.addView(userIdField);
        root.addView(peerField);
        root.addView(proxyField);
        root.addView(start);

        status = new TextView(this);
        status.setText("Ready.");
        ScrollView scroll = new ScrollView(this);
        scroll.addView(status);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        start.setOnClickListener(v -> {
            String uid = userIdField.getText().toString().trim();
            String peer = peerField.getText().toString().trim();
            String proxy = proxyField.getText().toString().trim();
            if (uid.isEmpty()) { report("enter a userID"); return; }
            log.setLength(0);
            startFlow(uid, peer.isEmpty() ? null : peer, proxy.isEmpty() ? DEFAULT_PROXY : proxy);
        });

        setContentView(root);
    }

    private EditText field(String hint, String preset) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(preset);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        return e;
    }

    private void startFlow(final String userID, final String peer, final String proxyUrl) {
        report("start userID=" + userID + " peer=" + peer + " proxy=" + proxyUrl);
        new Thread(() -> {
            try {
                final String token = fetchToken(proxyUrl, userID);
                report("proxy returned token len=" + token.length());
                runOnUiThread(() -> ChatSDK.login(userID, token, new ChatCallback<String>() {
                    @Override public void onSuccess(String data) {
                        report("login onSuccess uid=" + data);
                        if (peer != null) ChatSDK.openSingleChat(SpikeActivity.this, peer);
                    }
                    @Override public void onError(int code, String message) {
                        report("login onError code=" + code + " msg=" + message);
                    }
                }));
            } catch (Exception e) {
                report("token fetch failed: " + e);
            }
        }).start();
    }

    /** Log to logcat (SPIKE) and, in UI mode, append to the on-screen status. */
    private void report(String msg) {
        Log.e(TAG, msg);
        if (status != null) {
            runOnUiThread(() -> {
                log.append(msg).append('\n');
                status.setText(log.toString());
            });
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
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
