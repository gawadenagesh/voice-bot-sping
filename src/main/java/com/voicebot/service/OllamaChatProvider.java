package com.voicebot.service;

import com.fasterxml.jackson.annotation.JsonProperty;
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

@Service
public class OllamaChatProvider implements ChatProvider {

    private static final Logger log = LoggerFactory.getLogger(OllamaChatProvider.class);

    private final RestClient restClient;
    private final VoiceBotProperties.Ollama ollamaProperties;

    @Autowired
    public OllamaChatProvider(@Qualifier("ollamaRestClient") RestClient ollamaRestClient, VoiceBotProperties properties) {
        this(ollamaRestClient, properties.ollama());
    }

    OllamaChatProvider(RestClient ollamaRestClient, VoiceBotProperties.Ollama ollamaProperties) {
        this.restClient = ollamaRestClient;
        this.ollamaProperties = ollamaProperties;
    }

    @Override
    public String id() {
        return "ollama";
    }

    @Override
    public ChatResponse chat(String message, String modelOverride) {
        String model = (modelOverride != null && !modelOverride.isBlank()) ? modelOverride : ollamaProperties.model();

        long start = System.nanoTime();
        OllamaChatResponse response;
        try {
            response = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new OllamaChatRequest(model, false, List.of(new OllamaMessage("user", message))))
                    .retrieve()
                    .body(OllamaChatResponse.class);
        } catch (RestClientException ex) {
            throw new ChatException("Could not reach Ollama at " + ollamaProperties.baseUrl() + ": " + ex.getMessage(), ex);
        }

        if (response == null || response.message() == null || response.message().content() == null) {
            throw new ChatException("Ollama response did not contain message content");
        }

        long latencyMs = (System.nanoTime() - start) / 1_000_000;
        log.info("Chat completed latencyMs={} model={} provider=ollama", latencyMs, model);
        return new ChatResponse(response.message().content().strip(), model, latencyMs);
    }

    private record OllamaChatRequest(String model, boolean stream, List<OllamaMessage> messages) {
    }

    private record OllamaMessage(String role, String content) {
    }

    private record OllamaChatResponse(
            OllamaMessage message,
            @JsonProperty("prompt_eval_count") Integer promptEvalCount,
            @JsonProperty("eval_count") Integer evalCount) {
    }
}
