package com.voicebot.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    public RestClient ollamaRestClient(RestClient.Builder builder, VoiceBotProperties properties) {
        VoiceBotProperties.Ollama ollama = properties.ollama();
        return builder.clone()
                .baseUrl(ollama.baseUrl())
                .requestFactory(timeoutRequestFactory(ollama.timeoutSeconds()))
                .build();
    }

    @Bean
    public RestClient openAiRestClient(
            RestClient.Builder builder,
            VoiceBotProperties properties,
            @Value("${OPENAI_API_KEY:}") String openAiApiKey) {
        VoiceBotProperties.Openai openai = properties.openai();
        return builder.clone()
                .baseUrl(openai.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + openAiApiKey)
                .requestFactory(timeoutRequestFactory(openai.timeoutSeconds()))
                .build();
    }

    @Bean
    public RestClient sttRestClient(RestClient.Builder builder, VoiceBotProperties properties) {
        VoiceBotProperties.Stt stt = properties.stt();
        return builder.clone()
                .baseUrl(stt.baseUrl())
                .requestFactory(timeoutRequestFactory(stt.timeoutSeconds()))
                .build();
    }

    private static ClientHttpRequestFactory timeoutRequestFactory(long readTimeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(Duration.ofSeconds(readTimeoutSeconds));
        return factory;
    }
}
