package com.voicebot.service;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.ChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

/**
 * Chats via Amazon Bedrock's Converse API. Credentials are resolved by the AWS SDK's default
 * chain, which picks up a Bedrock API key bearer token from AWS_BEARER_TOKEN_BEDROCK with no
 * further configuration.
 */
@Service
public class BedrockChatProvider implements ChatProvider {

    private static final Logger log = LoggerFactory.getLogger(BedrockChatProvider.class);

    private final BedrockRuntimeClient bedrockRuntimeClient;
    private final VoiceBotProperties.Bedrock bedrockProperties;

    public BedrockChatProvider(BedrockRuntimeClient bedrockRuntimeClient, VoiceBotProperties properties) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
        this.bedrockProperties = properties.bedrock();
    }

    @Override
    public String id() {
        return "bedrock";
    }

    @Override
    public ChatResponse chat(String message, String modelOverride) {
        String modelId = (modelOverride != null && !modelOverride.isBlank()) ? modelOverride : bedrockProperties.modelId();

        long start = System.nanoTime();
        ConverseResponse response;
        try {
            response = bedrockRuntimeClient.converse(ConverseRequest.builder()
                    .modelId(modelId)
                    .messages(Message.builder()
                            .role(ConversationRole.USER)
                            .content(ContentBlock.fromText(message))
                            .build())
                    .build());
        } catch (SdkException ex) {
            throw new ChatException("Could not reach Bedrock model " + modelId + ": " + ex.getMessage(), ex);
        }

        String reply = response.output().message().content().stream()
                .map(ContentBlock::text)
                .filter(text -> text != null && !text.isBlank())
                .findFirst()
                .orElseThrow(() -> new ChatException("Bedrock response did not contain message content"));

        long latencyMs = (System.nanoTime() - start) / 1_000_000;
        log.info("Chat completed latencyMs={} model={} provider=bedrock", latencyMs, modelId);
        return new ChatResponse(reply.strip(), modelId, latencyMs);
    }
}
