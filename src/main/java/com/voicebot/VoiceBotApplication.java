package com.voicebot;

import com.voicebot.config.VoiceBotProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(VoiceBotProperties.class)
public class VoiceBotApplication {

    public static void main(String[] args) {
        SpringApplication.run(VoiceBotApplication.class, args);
    }
}
