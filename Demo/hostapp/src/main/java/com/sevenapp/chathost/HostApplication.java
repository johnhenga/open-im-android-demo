package com.sevenapp.chathost;

import android.app.Application;

import com.alibaba.android.arouter.launcher.ARouter;

import com.csp.chat.sdk.ChatConfig;
import com.csp.chat.sdk.ChatSDK;

/**
 * Stand-in for the 7app host application. Uses its OWN Application base (no SDK class to extend) —
 * ChatSDK.init sets up the SDK runtime by composition.
 */
public class HostApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ARouter.init(this);
        ChatSDK.init(this, new ChatConfig.Builder()
            .apiUrl("http://192.168.1.54:10002")
            .wsUrl("ws://192.168.1.54:10001")
            .build());
    }
}
