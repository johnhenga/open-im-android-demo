package io.openim.android.demo.spike;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;

import io.openim.android.ouicore.sdk.ChatCallback;
import io.openim.android.ouicore.sdk.ChatConnectionListener;
import io.openim.android.ouicore.sdk.ChatSDK;

/**
 * Throwaway vertical-slice harness: drives the ChatSDK facade with a mock-CSP token passed via
 * intent extras. Not part of the product.
 *
 * Launch:
 *   adb shell am start -n io.openim.android.os.demo/io.openim.android.demo.spike.SpikeActivity \
 *       --es userID spike_alice --es token <MOCK_TOKEN> --es peer spike_bob
 */
public class SpikeActivity extends Activity {
    private static final String TAG = "SPIKE";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String userID = getIntent().getStringExtra("userID");
        String token = getIntent().getStringExtra("token");
        final String peer = getIntent().getStringExtra("peer");
        Log.e(TAG, "start userID=" + userID + " peer=" + peer);

        ChatSDK.addConnectionListener(new ChatConnectionListener() {
            @Override public void onConnecting() { Log.e(TAG, "onConnecting"); }
            @Override public void onConnected() { Log.e(TAG, "onConnected"); }
            @Override public void onConnectFailed(int code, String message) { Log.e(TAG, "onConnectFailed " + code + " " + message); }
            @Override public void onTokenExpired() { Log.e(TAG, "onTokenExpired"); }
            @Override public void onTokenInvalid(String reason) { Log.e(TAG, "onTokenInvalid " + reason); }
            @Override public void onKickedOffline() { Log.e(TAG, "onKickedOffline"); }
        });

        ChatSDK.login(userID, token, new ChatCallback<String>() {
            @Override public void onSuccess(String data) {
                Log.e(TAG, "login onSuccess uid=" + data);
                if (peer != null) ChatSDK.openSingleChat(SpikeActivity.this, peer);
                finish();
            }
            @Override public void onError(int code, String message) {
                Log.e(TAG, "login onError code=" + code + " msg=" + message);
                finish();
            }
        });
    }
}
