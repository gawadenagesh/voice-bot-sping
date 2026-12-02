package com.voicebot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.ChatResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OllamaChatProviderTest {

    private MockRestServiceServer server;
    private OllamaChatProvider chatProvider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ollama.test");
        server = MockRestServiceServer.bindTo(builder).build();
        VoiceBotProperties.Ollama ollamaProperties =
                new VoiceBotProperties.Ollama("http://ollama.test", "llama3.2", 60);
        chatProvider = new OllamaChatProvider(builder.build(), ollamaProperties);
    }

    @Test
    void id_isOllama() {
        assertThat(chatProvider.id()).isEqualTo("ollama");
    }

    @Test
    void chat_returnsReplyAndDefaultModel() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andRespond(withSuccess(
                        "{\"message\":{\"role\":\"assistant\",\"content\":\" hi there \"},"
                                + "\"prompt_eval_count\":5,\"eval_count\":3}",
                        MediaType.APPLICATION_JSON));

        ChatResponse result = chatProvider.chat("hello", null);

        assertThat(result.reply()).isEqualTo("hi there");
        assertThat(result.model()).isEqualTo("llama3.2");
    }

    @Test
    void chat_withModelOverride_usesOverride() {
        server.expect(requestTo("http://ollama.test/api/chat"))
                .andRespond(withSuccess(
                        "{\"message\":{\"role\":\"assistant\",\"content\":\"hi\"}}",
                        MediaType.APPLICATION_JSON));

        ChatResponse result = chatProvider.chat("hello", "mistral");

        assertThat(result.model()).isEqualTo("mistral");
    }

    @Test
    void chat_whenOllamaUnreachable_throwsChatException() {
        server.expect(requestTo("http://ollama.test/api/chat")).andRespond(withServerError());

        assertThatThrownBy(() -> chatProvider.chat("hello", null))
                .isInstanceOf(ChatException.class);
    }
}
