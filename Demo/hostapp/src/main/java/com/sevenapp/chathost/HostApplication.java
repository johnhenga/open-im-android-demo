package com.sevenapp.chathost;

import com.alibaba.android.arouter.launcher.ARouter;

import io.openim.android.ouicore.base.BaseApp;
import com.csp.chat.sdk.ChatConfig;
import com.csp.chat.sdk.ChatSDK;

/**
 * Stand-in for the 7app host application. Extends the SDK's BaseApp (required so BaseApp.inst()
 * is available to the SDK), initializes ARouter, and configures ChatSDK with the chat-service URLs.
 */
public class HostApplication extends BaseApp {
    @Override
    public void onCreate() {
        super.onCreate();           // BaseApp: sets instance + Realm init
        ARouter.init(this);
        ChatSDK.init(this, new ChatConfig.Builder()
            .apiUrl("http://192.168.1.54:10002")
            .wsUrl("ws://192.168.1.54:10001")
            .build());
    }
}
