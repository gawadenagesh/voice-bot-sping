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

class OpenAiChatProviderTest {

    private MockRestServiceServer server;
    private OpenAiChatProvider chatProvider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://openai.test");
        server = MockRestServiceServer.bindTo(builder).build();
        VoiceBotProperties.Openai openAiProperties =
                new VoiceBotProperties.Openai("http://openai.test", "gpt-4o-mini", 60);
        chatProvider = new OpenAiChatProvider(builder.build(), openAiProperties);
    }

    @Test
    void id_isOpenai() {
        assertThat(chatProvider.id()).isEqualTo("openai");
    }

    @Test
    void chat_returnsReplyAndDefaultModel() {
        server.expect(requestTo("http://openai.test/chat/completions"))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\" hi there \"}}]}",
                        MediaType.APPLICATION_JSON));

        ChatResponse result = chatProvider.chat("hello", null);

        assertThat(result.reply()).isEqualTo("hi there");
        assertThat(result.model()).isEqualTo("gpt-4o-mini");
    }

    @Test
    void chat_withModelOverride_usesOverride() {
        server.expect(requestTo("http://openai.test/chat/completions"))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"hi\"}}]}",
                        MediaType.APPLICATION_JSON));

        ChatResponse result = chatProvider.chat("hello", "gpt-4.1");

        assertThat(result.model()).isEqualTo("gpt-4.1");
    }

    @Test
    void chat_whenOpenAiUnreachable_throwsChatException() {
        server.expect(requestTo("http://openai.test/chat/completions")).andRespond(withServerError());

        assertThatThrownBy(() -> chatProvider.chat("hello", null))
                .isInstanceOf(ChatException.class);
    }
}
