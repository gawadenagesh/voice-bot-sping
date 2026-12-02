package com.voicebot.service;

public class SttProxyException extends RuntimeException {

    public SttProxyException(String message) {
        super(message);
    }

    public SttProxyException(String message, Throwable cause) {
        super(message, cause);
    }
}
