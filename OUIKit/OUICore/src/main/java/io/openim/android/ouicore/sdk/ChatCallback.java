package io.openim.android.ouicore.sdk;

/**
 * Result callback for ChatSDK async operations.
 */
public interface ChatCallback<T> {
    void onSuccess(T data);

    void onError(int code, String message);
}
