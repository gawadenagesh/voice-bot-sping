package com.voicebot.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.voicebot.dto.ChatResponse;
import com.voicebot.service.ChatException;
import com.voicebot.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    void chat_returnsReply() throws Exception {
        given(chatService.sendMessage(eq("hello"), isNull(), isNull()))
                .willReturn(new ChatResponse("hi there", "llama3.2", 42));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("hi there"))
                .andExpect(jsonPath("$.model").value("llama3.2"))
                .andExpect(jsonPath("$.latency_ms").value(42));
    }

    @Test
    void chat_withProvider_passesProviderToService() throws Exception {
        given(chatService.sendMessage(eq("hello"), isNull(), eq("bedrock")))
                .willReturn(new ChatResponse("hi from claude", "anthropic.claude-3-5-sonnet-20241022-v2:0", 99));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"hello\",\"provider\":\"bedrock\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("hi from claude"));
    }

    @Test
    void chat_blankMessage_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void chat_whenOllamaUnreachable_returns502WithDetail() throws Exception {
        given(chatService.sendMessage(eq("hello"), isNull(), isNull()))
                .willThrow(new ChatException("Could not reach Ollama at http://localhost:11434: boom"));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"hello\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").exists());
    }
}
