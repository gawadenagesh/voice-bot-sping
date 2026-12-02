package com.voicebot.service;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.TranscriptionResponse;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Routes a transcription request to the configured {@link SttProvider} (e.g. "whisper", "transcribe").
 */
@Service
public class SttService {

    private final Map<String, SttProvider> providers;
    private final String defaultProvider;

    public SttService(List<SttProvider> providers, VoiceBotProperties properties) {
        this.providers = providers.stream().collect(Collectors.toMap(SttProvider::id, Function.identity()));
        this.defaultProvider = properties.defaultSttProvider();
    }

    public TranscriptionResponse transcribe(MultipartFile audioFile, String providerOverride) {
        String providerId = (providerOverride != null && !providerOverride.isBlank()) ? providerOverride : defaultProvider;
        SttProvider provider = providers.get(providerId);
        if (provider == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown STT provider: " + providerId);
        }
        return provider.transcribe(audioFile);
    }
}
