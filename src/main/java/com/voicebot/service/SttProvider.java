package com.voicebot.service;

import com.voicebot.dto.TranscriptionResponse;
import org.springframework.web.multipart.MultipartFile;

public interface SttProvider {

    String id();

    TranscriptionResponse transcribe(MultipartFile audioFile);
}
