package com.voicebot.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "voice-bot")
public record VoiceBotProperties(
        Ollama ollama,
        Bedrock bedrock,
        Openai openai,
        Stt stt,
        Transcribe transcribe,
        String defaultChatProvider,
        String defaultSttProvider,
        long maxUploadBytes,
        List<String> corsAllowOrigins) {

    public record Ollama(String baseUrl, String model, long timeoutSeconds) {
    }

    public record Bedrock(String region, String modelId, long timeoutSeconds) {
    }

    public record Openai(String baseUrl, String model, long timeoutSeconds) {
    }

    public record Stt(String baseUrl, long timeoutSeconds) {
    }

    public record Transcribe(String region, String languageCode, int sampleRateHz, long timeoutSeconds) {
    }
}
