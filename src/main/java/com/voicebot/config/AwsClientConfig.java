package com.voicebot.config;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.transcribestreaming.TranscribeStreamingAsyncClient;

/**
 * AWS SDK clients for Bedrock (chat) and Transcribe streaming (STT). Credentials are resolved
 * by the SDK's default chain: a Bedrock API key bearer token (AWS_BEARER_TOKEN_BEDROCK) works
 * for {@link BedrockRuntimeClient} out of the box; Transcribe streaming needs real AWS
 * credentials (access key/secret, SSO, or an instance/task role) since it has no bearer-token
 * auth scheme.
 */
@Configuration
public class AwsClientConfig {

    @Bean
    public BedrockRuntimeClient bedrockRuntimeClient(VoiceBotProperties properties) {
        VoiceBotProperties.Bedrock bedrock = properties.bedrock();
        return BedrockRuntimeClient.builder()
                .region(Region.of(bedrock.region()))
                .overrideConfiguration(b -> b.apiCallTimeout(Duration.ofSeconds(bedrock.timeoutSeconds())))
                .build();
    }

    @Bean
    public TranscribeStreamingAsyncClient transcribeStreamingAsyncClient(VoiceBotProperties properties) {
        VoiceBotProperties.Transcribe transcribe = properties.transcribe();
        return TranscribeStreamingAsyncClient.builder()
                .region(Region.of(transcribe.region()))
                .build();
    }
}
