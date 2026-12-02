package com.voicebot.service;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.TranscriptionResponse;
import java.io.IOException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.services.transcribestreaming.TranscribeStreamingAsyncClient;
import software.amazon.awssdk.services.transcribestreaming.model.MediaEncoding;
import software.amazon.awssdk.services.transcribestreaming.model.StartStreamTranscriptionRequest;
import software.amazon.awssdk.services.transcribestreaming.model.StartStreamTranscriptionResponseHandler;
import software.amazon.awssdk.services.transcribestreaming.model.TranscriptEvent;

/**
 * Transcribes audio by streaming it to Amazon Transcribe's streaming API in chunks, as if it
 * were live audio. The uploaded file must already be raw PCM (signed 16-bit little-endian,
 * mono) at {@code voice-bot.transcribe.sample-rate-hz} — unlike Whisper, Transcribe streaming
 * does not decode containers like WAV/MP3/WebM itself.
 *
 * <p>Language is auto-detected between English and Japanese via {@code identifyLanguage}
 * rather than pinned to {@code voice-bot.transcribe.language-code}, matching the set of
 * languages the Whisper path auto-detects ({@link WhisperSttProvider}) — a fixed language code
 * otherwise forces every request through the English model and silently mangles Japanese audio.
 */
@Service
public class TranscribeSttProvider implements SttProvider {

    private static final Logger log = LoggerFactory.getLogger(TranscribeSttProvider.class);

    private final TranscribeStreamingAsyncClient client;
    private final VoiceBotProperties.Transcribe properties;

    public TranscribeSttProvider(TranscribeStreamingAsyncClient client, VoiceBotProperties properties) {
        this.client = client;
        this.properties = properties.transcribe();
    }

    @Override
    public String id() {
        return "transcribe";
    }

    @Override
    public TranscriptionResponse transcribe(MultipartFile audioFile) {
        byte[] audio;
        try {
            audio = audioFile.getBytes();
        } catch (IOException ex) {
            throw new SttProxyException("Could not read uploaded audio file", ex);
        }

        StartStreamTranscriptionRequest request = StartStreamTranscriptionRequest.builder()
                .identifyLanguage(true)
                .languageOptions("en-US,ja-JP")
                .mediaEncoding(MediaEncoding.PCM)
                .mediaSampleRateHertz(properties.sampleRateHz())
                .build();

        StringBuilder transcript = new StringBuilder();
        AtomicReference<String> detectedLanguage = new AtomicReference<>(properties.languageCode());
        StartStreamTranscriptionResponseHandler responseHandler = StartStreamTranscriptionResponseHandler.builder()
                .subscriber(event -> {
                    if (event instanceof TranscriptEvent transcriptEvent) {
                        transcriptEvent.transcript().results().forEach(result -> {
                            if (!result.isPartial() && !result.alternatives().isEmpty()) {
                                transcript.append(result.alternatives().get(0).transcript()).append(' ');
                                if (result.languageCodeAsString() != null) {
                                    detectedLanguage.set(result.languageCodeAsString());
                                }
                            }
                        });
                    }
                })
                .build();

        long start = System.nanoTime();
        try {
            client.startStreamTranscription(request, new AudioChunkPublisher(audio), responseHandler)
                    .get(properties.timeoutSeconds(), TimeUnit.SECONDS);
        } catch (TimeoutException ex) {
            throw new SttProxyException("Amazon Transcribe streaming timed out after " + properties.timeoutSeconds() + "s", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new SttProxyException("Amazon Transcribe streaming was interrupted", ex);
        } catch (CompletionException | java.util.concurrent.ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            throw new SttProxyException("Amazon Transcribe streaming failed: " + cause.getMessage(), cause);
        }

        long latencyMs = (System.nanoTime() - start) / 1_000_000;
        String text = transcript.toString().strip();
        String language = detectedLanguage.get();
        log.info(
                "Transcription completed latencyMs={} chars={} language={} provider=transcribe",
                latencyMs,
                text.length(),
                language);
        return new TranscriptionResponse(text, language, latencyMs);
    }
}
