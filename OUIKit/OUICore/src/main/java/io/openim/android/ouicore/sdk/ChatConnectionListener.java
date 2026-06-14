package io.openim.android.ouicore.sdk;

/**
 * Connection-state callbacks. On {@link #onTokenExpired()} / {@link #onTokenInvalid(String)} the
 * host app should fetch a fresh token and call {@link ChatSDK#login} again (the SDK does not
 * auto-refresh).
 */
public interface ChatConnectionListener {
    default void onConnecting() {}

    default void onConnected() {}

    default void onConnectFailed(int code, String message) {}

    default void onTokenExpired() {}

    default void onTokenInvalid(String reason) {}

    default void onKickedOffline() {}
}
