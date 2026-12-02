package com.voicebot.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI voiceBotOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("voice-bot-spring")
                        .description("Spring Boot gateway: chat via Ollama, STT proxied to voice-bot-api")
                        .version("0.1.0"));
    }
}
