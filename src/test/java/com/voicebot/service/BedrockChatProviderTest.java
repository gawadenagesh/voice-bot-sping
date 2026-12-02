package com.voicebot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.ChatResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseOutput;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

class BedrockChatProviderTest {

    private BedrockRuntimeClient bedrockRuntimeClient;
    private BedrockChatProvider chatProvider;

    @BeforeEach
    void setUp() {
        bedrockRuntimeClient = mock(BedrockRuntimeClient.class);
        VoiceBotProperties.Bedrock bedrockProperties =
                new VoiceBotProperties.Bedrock("us-east-1", "anthropic.claude-3-5-sonnet-20241022-v2:0", 60);
        VoiceBotProperties properties = new VoiceBotProperties(
                null, bedrockProperties, null, null, null, "ollama", "whisper", 0, java.util.List.of());
        chatProvider = new BedrockChatProvider(bedrockRuntimeClient, properties);
    }

    @Test
    void id_isBedrock() {
        assertThat(chatProvider.id()).isEqualTo("bedrock");
    }

    @Test
    void chat_returnsReplyAndDefaultModel() {
        given(bedrockRuntimeClient.converse(any(ConverseRequest.class))).willReturn(ConverseResponse.builder()
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText(" hi there "))
                                .build())
                        .build())
                .build());

        ChatResponse result = chatProvider.chat("hello", null);

        assertThat(result.reply()).isEqualTo("hi there");
        assertThat(result.model()).isEqualTo("anthropic.claude-3-5-sonnet-20241022-v2:0");
    }

    @Test
    void chat_withModelOverride_usesOverride() {
        given(bedrockRuntimeClient.converse(any(ConverseRequest.class))).willReturn(ConverseResponse.builder()
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText("hi"))
                                .build())
                        .build())
                .build());

        ChatResponse result = chatProvider.chat("hello", "meta.llama3-70b-instruct-v1:0");

        assertThat(result.model()).isEqualTo("meta.llama3-70b-instruct-v1:0");
    }

    @Test
    void chat_whenBedrockUnreachable_throwsChatException() {
        given(bedrockRuntimeClient.converse(any(ConverseRequest.class)))
                .willThrow(SdkException.builder().message("boom").build());

        assertThatThrownBy(() -> chatProvider.chat("hello", null))
                .isInstanceOf(ChatException.class);
    }
}
