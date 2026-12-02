package com.voicebot.service;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.ChatResponse;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Chats via the OpenAI Chat Completions API, or any OpenAI-compatible endpoint reachable at
 * {@code voice-bot.openai.base-url} (overridable with OPENAI_BASE_URL). The API key is read
 * from OPENAI_API_KEY at startup and never stored in application.yml.
 */
@Service
public class OpenAiChatProvider implements ChatProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiChatProvider.class);

    private final RestClient restClient;
    private final VoiceBotProperties.Openai openAiProperties;

    @Autowired
    public OpenAiChatProvider(@Qualifier("openAiRestClient") RestClient openAiRestClient, VoiceBotProperties properties) {
        this(openAiRestClient, properties.openai());
    }

    OpenAiChatProvider(RestClient openAiRestClient, VoiceBotProperties.Openai openAiProperties) {
        this.restClient = openAiRestClient;
        this.openAiProperties = openAiProperties;
    }

    @Override
    public String id() {
        return "openai";
    }

    @Override
    public ChatResponse chat(String message, String modelOverride) {
        String model = (modelOverride != null && !modelOverride.isBlank()) ? modelOverride : openAiProperties.model();

        long start = System.nanoTime();
        OpenAiChatCompletionResponse response;
        try {
            response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new OpenAiChatCompletionRequest(model, List.of(new OpenAiMessage("user", message))))
                    .retrieve()
                    .body(OpenAiChatCompletionResponse.class);
        } catch (RestClientException ex) {
            throw new ChatException("Could not reach OpenAI at " + openAiProperties.baseUrl() + ": " + ex.getMessage(), ex);
        }

        if (response == null
                || response.choices() == null
                || response.choices().isEmpty()
                || response.choices().get(0).message() == null
                || response.choices().get(0).message().content() == null) {
            throw new ChatException("OpenAI response did not contain message content");
        }

        long latencyMs = (System.nanoTime() - start) / 1_000_000;
        log.info("Chat completed latencyMs={} model={} provider=openai", latencyMs, model);
        return new ChatResponse(response.choices().get(0).message().content().strip(), model, latencyMs);
    }

    private record OpenAiChatCompletionRequest(String model, List<OpenAiMessage> messages) {
    }

    private record OpenAiMessage(String role, String content) {
    }

    private record OpenAiChoice(OpenAiMessage message) {
    }

    private record OpenAiChatCompletionResponse(List<OpenAiChoice> choices) {
    }
}
