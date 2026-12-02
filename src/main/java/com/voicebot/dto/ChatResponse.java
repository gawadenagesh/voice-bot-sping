package com.voicebot.dto;

public record ChatResponse(String reply, String model, long latencyMs) {
}
