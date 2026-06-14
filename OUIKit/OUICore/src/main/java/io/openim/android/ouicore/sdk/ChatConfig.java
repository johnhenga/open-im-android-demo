package io.openim.android.ouicore.sdk;

/**
 * Configuration passed to {@link ChatSDK#init}. The host app supplies the chat-service endpoints
 * (provided per environment).
 */
public class ChatConfig {
    public final String apiUrl; // e.g. http://192.168.1.54:10002
    public final String wsUrl;  // e.g. ws://192.168.1.54:10001

    private ChatConfig(Builder b) {
        this.apiUrl = b.apiUrl;
        this.wsUrl = b.wsUrl;
    }

    public static class Builder {
        private String apiUrl;
        private String wsUrl;

        public Builder apiUrl(String v) {
            this.apiUrl = v;
            return this;
        }

        public Builder wsUrl(String v) {
            this.wsUrl = v;
            return this;
        }

        public ChatConfig build() {
            return new ChatConfig(this);
        }
    }
}
