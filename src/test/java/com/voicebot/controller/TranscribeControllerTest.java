package com.voicebot.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.TranscriptionResponse;
import com.voicebot.service.SttService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TranscribeController.class)
class TranscribeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SttService sttService;

    @MockitoBean
    private VoiceBotProperties properties;

    @Test
    void transcribe_returnsTranscriptionResult() throws Exception {
        given(properties.maxUploadBytes()).willReturn(26_214_400L);
        given(sttService.transcribe(any(), isNull())).willReturn(new TranscriptionResponse("hello world", "en", 120));

        MockMultipartFile audio = new MockMultipartFile("audio_file", "sample.wav", "audio/wav", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/v1/transcribe").file(audio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("hello world"))
                .andExpect(jsonPath("$.language").value("en"));
    }

    @Test
    void transcribe_withProvider_passesProviderToService() throws Exception {
        given(properties.maxUploadBytes()).willReturn(26_214_400L);
        given(sttService.transcribe(any(), eq("transcribe")))
                .willReturn(new TranscriptionResponse("hi", "en-US", 50));

        MockMultipartFile audio = new MockMultipartFile("audio_file", "sample.pcm", "audio/pcm", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/v1/transcribe").file(audio).param("provider", "transcribe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("hi"));
    }

    @Test
    void transcribe_emptyFile_returns400() throws Exception {
        given(properties.maxUploadBytes()).willReturn(26_214_400L);

        MockMultipartFile audio = new MockMultipartFile("audio_file", "sample.wav", "audio/wav", new byte[0]);

        mockMvc.perform(multipart("/api/v1/transcribe").file(audio))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Uploaded audio file is empty"));
    }

    @Test
    void transcribe_oversizedFile_returns413() throws Exception {
        given(properties.maxUploadBytes()).willReturn(2L);

        MockMultipartFile audio = new MockMultipartFile("audio_file", "sample.wav", "audio/wav", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/v1/transcribe").file(audio))
                .andExpect(status().isPayloadTooLarge());
    }
}
