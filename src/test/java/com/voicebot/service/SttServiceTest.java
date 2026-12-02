package com.voicebot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.TranscriptionResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class SttServiceTest {

    private SttProvider whisper;
    private SttProvider transcribe;
    private SttService sttService;

    @BeforeEach
    void setUp() {
        whisper = mock(SttProvider.class);
        given(whisper.id()).willReturn("whisper");
        transcribe = mock(SttProvider.class);
        given(transcribe.id()).willReturn("transcribe");

        VoiceBotProperties properties = new VoiceBotProperties(
                null, null, null, null, null, "ollama", "whisper", 0, List.of());
        sttService = new SttService(List.of(whisper, transcribe), properties);
    }

    @Test
    void transcribe_withNoProviderOverride_usesDefaultProvider() {
        MockMultipartFile audio = new MockMultipartFile("audio_file", "sample.wav", "audio/wav", new byte[]{1, 2, 3});
        given(whisper.transcribe(audio)).willReturn(new TranscriptionResponse("hello", "en", 10));

        TranscriptionResponse result = sttService.transcribe(audio, null);

        assertThat(result.text()).isEqualTo("hello");
    }

    @Test
    void transcribe_withProviderOverride_routesToThatProvider() {
        MockMultipartFile audio = new MockMultipartFile("audio_file", "sample.pcm", "audio/pcm", new byte[]{1, 2, 3});
        given(transcribe.transcribe(any())).willReturn(new TranscriptionResponse("hi", "en-US", 20));

        TranscriptionResponse result = sttService.transcribe(audio, "transcribe");

        assertThat(result.text()).isEqualTo("hi");
    }

    @Test
    void transcribe_withUnknownProvider_throws400() {
        MockMultipartFile audio = new MockMultipartFile("audio_file", "sample.wav", "audio/wav", new byte[]{1});

        assertThatThrownBy(() -> sttService.transcribe(audio, "does-not-exist"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Unknown STT provider");
    }
}
