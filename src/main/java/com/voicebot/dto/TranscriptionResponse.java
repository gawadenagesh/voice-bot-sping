package com.voicebot.dto;

public record TranscriptionResponse(String text, String language, long latencyMs) {
}
