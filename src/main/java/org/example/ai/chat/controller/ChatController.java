package org.example.ai.chat.controller;

import jakarta.validation.Valid;
import org.example.ai.chat.dto.ChatRequest;
import org.example.ai.chat.service.ChatService;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final long SSE_TIMEOUT_MS = 35_000L;

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);

        emitter.onTimeout(() -> {
            sendEvent(emitter, "error", "Chat stream timed out.");
            sendEvent(emitter, "done", "[DONE]");
            emitter.complete();
        });
        emitter.onCompletion(() -> {
        });

        chatService.streamChat(
                request.message(),
                request.projectId(),
                request.paperId(),
                chunk -> sendEvent(emitter, "message", Map.of("content", chunk)),
                () -> {
                    sendEvent(emitter, "done", "[DONE]");
                    emitter.complete();
                },
                error -> {
                    sendEvent(emitter, "error", resolveErrorMessage(error));
                    sendEvent(emitter, "done", "[DONE]");
                    emitter.complete();
                }
        );

        return emitter;
    }

    private void sendEvent(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        } catch (IOException ignored) {
        }
    }

    private String resolveErrorMessage(Throwable error) {
        if (error != null && "ModelNotFoundException".equals(error.getClass().getSimpleName())) {
            return "Model not found. For LangChain4j OpenAI-compatible mode, use DashScope base URL '/compatible-mode/v1' and verify app.ai.model-name.";
        }
        Throwable current = error;
        while (current != null) {
            if (StringUtils.hasText(current.getMessage())) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        String typeName = error == null ? "Exception" : error.getClass().getSimpleName();
        return "Upstream AI request failed without details (" + typeName + "). Check backend logs.";
    }
}
