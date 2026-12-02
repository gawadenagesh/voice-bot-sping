package com.voicebot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.ChatResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ChatServiceTest {

    private ChatProvider ollama;
    private ChatProvider bedrock;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        ollama = mock(ChatProvider.class);
        given(ollama.id()).willReturn("ollama");
        bedrock = mock(ChatProvider.class);
        given(bedrock.id()).willReturn("bedrock");

        VoiceBotProperties properties = new VoiceBotProperties(
                null, null, null, null, null, "ollama", "whisper", 0, List.of());
        chatService = new ChatService(List.of(ollama, bedrock), properties);
    }

    @Test
    void sendMessage_withNoProviderOverride_usesDefaultProvider() {
        given(ollama.chat("hi", null)).willReturn(new ChatResponse("hello", "llama3.2", 1));

        ChatResponse result = chatService.sendMessage("hi", null, null);

        assertThat(result.reply()).isEqualTo("hello");
    }

    @Test
    void sendMessage_withProviderOverride_routesToThatProvider() {
        given(bedrock.chat(any(), any())).willReturn(new ChatResponse("hi from claude", "anthropic.claude-3-5-sonnet-20241022-v2:0", 2));

        ChatResponse result = chatService.sendMessage("hi", null, "bedrock");

        assertThat(result.reply()).isEqualTo("hi from claude");
    }

    @Test
    void sendMessage_withUnknownProvider_throws400() {
        assertThatThrownBy(() -> chatService.sendMessage("hi", null, "does-not-exist"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unknown chat provider");
    }
}
