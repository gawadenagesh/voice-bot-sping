package com.voicebot.controller;

import com.voicebot.config.VoiceBotProperties;
import com.voicebot.dto.TranscriptionResponse;
import com.voicebot.service.SttService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class TranscribeController {

    private final SttService sttService;
    private final VoiceBotProperties properties;

    public TranscribeController(SttService sttService, VoiceBotProperties properties) {
        this.sttService = sttService;
        this.properties = properties;
    }

    @PostMapping(value = "/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TranscriptionResponse transcribe(
            @RequestParam("audio_file") MultipartFile audioFile,
            @RequestParam(value = "provider", required = false) String provider) {
        if (audioFile.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded audio file is empty");
        }
        if (audioFile.getSize() > properties.maxUploadBytes()) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Audio file exceeds the size limit");
        }
        return sttService.transcribe(audioFile, provider);
    }
}
