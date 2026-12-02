package com.voicebot.service;

import com.voicebot.dto.ChatResponse;

public interface ChatProvider {

    String id();

    ChatResponse chat(String message, String modelOverride);
}
