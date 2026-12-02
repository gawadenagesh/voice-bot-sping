package com.voicebot.service;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.ChatResponse;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Routes a chat request to the configured {@link ChatProvider} (e.g. "ollama", "bedrock").
 */
@Service
public class ChatService {

    private final Map<String, ChatProvider> providers;
    private final String defaultProvider;

    public ChatService(List<ChatProvider> providers, VoiceBotProperties properties) {
        this.providers = providers.stream().collect(Collectors.toMap(ChatProvider::id, Function.identity()));
        this.defaultProvider = properties.defaultChatProvider();
    }

    public ChatResponse sendMessage(String message, String modelOverride, String providerOverride) {
        String providerId = (providerOverride != null && !providerOverride.isBlank()) ? providerOverride : defaultProvider;
        ChatProvider provider = providers.get(providerId);
        if (provider == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown chat provider: " + providerId);
        }
        return provider.chat(message, modelOverride);
    }
}
