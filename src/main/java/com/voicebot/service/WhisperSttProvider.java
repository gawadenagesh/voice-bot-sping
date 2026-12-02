package com.voicebot.service;

import com.voicebot.dto.TranscriptionResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

/**
 * Proxies transcription requests to voice-bot-api (the Python/Whisper sidecar),
 * which keeps running unchanged on its own port.
 */
@Service
public class WhisperSttProvider implements SttProvider {

    private static final Logger log = LoggerFactory.getLogger(WhisperSttProvider.class);

    private final RestClient restClient;

    public WhisperSttProvider(@Qualifier("sttRestClient") RestClient sttRestClient) {
        this.restClient = sttRestClient;
    }

    @Override
    public String id() {
        return "whisper";
    }

    @Override
    public TranscriptionResponse transcribe(MultipartFile audioFile) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("audio_file", toResource(audioFile));

        long start = System.nanoTime();
        TranscriptionResponse response;
        try {
            response = restClient.post()
                    .uri("/api/v1/transcribe")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(TranscriptionResponse.class);
        } catch (RestClientResponseException ex) {
            HttpStatusCode status = ex.getStatusCode();
            throw new SttProxyException(
                    "STT service returned HTTP " + status.value() + ": " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            throw new SttProxyException("Could not reach STT service: " + ex.getMessage(), ex);
        }

        if (response == null) {
            throw new SttProxyException("STT service returned an empty response");
        }

        long latencyMs = (System.nanoTime() - start) / 1_000_000;
        log.info("Transcription proxied latencyMs={} chars={} provider=whisper", latencyMs, response.text().length());
        return response;
    }

    private Resource toResource(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            return new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };
        } catch (IOException ex) {
            throw new SttProxyException("Could not read uploaded audio file", ex);
        }
    }
}
