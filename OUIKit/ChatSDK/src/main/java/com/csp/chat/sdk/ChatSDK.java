package com.csp.chat.sdk;

import android.app.Activity;
import android.app.Application;
import android.text.TextUtils;

import com.alibaba.android.arouter.launcher.ARouter;
import com.vanniktech.emoji.EmojiManager;
import com.vanniktech.emoji.google.GoogleEmojiProvider;

import io.openim.android.ouicore.base.BaseApp;
import io.openim.android.ouicore.base.vm.injection.Easy;
import io.openim.android.ouicore.entity.LoginCertificate;
import io.openim.android.ouicore.im.IM;
import io.openim.android.ouicore.im.IMEvent;
import io.openim.android.ouicore.utils.Constants;
import io.openim.android.ouicore.utils.Routes;
import io.openim.android.ouicore.utils.SharedPreferencesUtil;
import io.openim.android.ouicore.vm.UserLogic;
import io.openim.android.sdk.OpenIMClient;
import io.openim.android.sdk.listener.OnBase;
import io.openim.android.sdk.listener.OnConnListener;

/**
 * Public entry point (facade) for the chat experience. Wraps the underlying chat engine so the host
 * app only deals with these few calls. See the partner developer guide for usage.
 */
public final class ChatSDK {

    private ChatSDK() {}

    /** Configure the SDK. Call once early in Application.onCreate(). Does not connect.
     *  The host app does NOT need to extend any SDK class — this sets up the runtime by composition. */
    public static void init(Application app, ChatConfig config) {
        // Initialize the SDK runtime against the host's own Application (no inheritance required).
        BaseApp.initFrom(app);
        if (config != null) {
            if (!TextUtils.isEmpty(config.apiUrl))
                SharedPreferencesUtil.get(app).setCache("IM_API_URL", config.apiUrl);
            if (!TextUtils.isEmpty(config.wsUrl))
                SharedPreferencesUtil.get(app).setCache("IM_WS_URL", config.wsUrl);
        }
        // IM.initSdk wires listeners that resolve UserLogic via Easy; register it first.
        Easy.installVM(UserLogic.class);
        // Chat UI uses emoji widgets that require an installed provider before any view inflates.
        EmojiManager.install(new GoogleEmojiProvider());
        IM.initSdk(app);
    }

    /** Connect the signed-in user with a token obtained from the host backend (CSP). */
    public static void login(final String userID, String token, final ChatCallback<String> cb) {
        final LoginCertificate cert = new LoginCertificate();
        cert.userID = userID;
        cert.imToken = token;
        OpenIMClient.getInstance().login(new OnBase<String>() {
            @Override
            public void onError(int code, String error) {
                if (cb != null) cb.onError(code, error);
            }

            @Override
            public void onSuccess(String data) {
                cert.cache(BaseApp.inst());
                BaseApp.inst().loginCertificate = cert;
                if (cb != null) cb.onSuccess(userID);
            }
        }, userID, token);
    }

    /** Observe connection state / token expiry. */
    public static void addConnectionListener(final ChatConnectionListener l) {
        IMEvent.getInstance().addConnListener(new OnConnListener() {
            @Override
            public void onConnecting() {
                l.onConnecting();
            }

            @Override
            public void onConnectSuccess() {
                l.onConnected();
            }

            @Override
            public void onConnectFailed(int code, String error) {
                l.onConnectFailed(code, error);
            }

            @Override
            public void onKickedOffline() {
                l.onKickedOffline();
            }

            @Override
            public void onUserTokenExpired() {
                l.onTokenExpired();
            }

            @Override
            public void onUserTokenInvalid(String reason) {
                l.onTokenInvalid(reason);
            }
        });
    }

    /** Open a 1:1 chat with the given peer user. */
    public static void openSingleChat(Activity from, String userID) {
        ARouter.getInstance().build(Routes.Conversation.CHAT)
            .withString(Constants.K_ID, userID).navigation(from);
    }

    /** Open a group chat (e.g. an order room). */
    public static void openGroupChat(Activity from, String groupID) {
        ARouter.getInstance().build(Routes.Conversation.CHAT)
            .withString(Constants.K_GROUP_ID, groupID).navigation(from);
    }

    /** Register the device FCM token so the service can send offline push. */
    public static void registerPushToken(String fcmToken) {
        OpenIMClient.getInstance().updateFcmToken(new OnBase<String>() {
            @Override
            public void onError(int code, String error) {}

            @Override
            public void onSuccess(String data) {}
        }, fcmToken, 604800L);
    }

    /** Disconnect and clear the session. */
    public static void logout(final ChatCallback<Void> cb) {
        OpenIMClient.getInstance().logout(new OnBase<String>() {
            @Override
            public void onError(int code, String error) {
                if (cb != null) cb.onError(code, error);
            }

            @Override
            public void onSuccess(String data) {
                LoginCertificate.clear();
                BaseApp.inst().loginCertificate = null;
                if (cb != null) cb.onSuccess(null);
            }
        });
    }
}
