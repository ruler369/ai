package org.example.ai.chat.service;

import dev.langchain4j.service.TokenStream;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.example.ai.platform.paper.mapper.PaperMapper;
import org.example.ai.platform.paper.model.PaperEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.net.ssl.SSLHandshakeException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Service
public class ChatService {

    private final ResearchAssistant researchAssistant;
    private final PaperMapper paperMapper;

    public ChatService(ResearchAssistant researchAssistant, PaperMapper paperMapper) {
        this.researchAssistant = researchAssistant;
        this.paperMapper = paperMapper;
    }

    public void streamChat(String message,
                           Long projectId,
                           Long paperId,
                           Consumer<String> onPartialResponse,
                           Runnable onComplete,
                           Consumer<Throwable> onError) {
        AtomicBoolean sentPartial = new AtomicBoolean(false);
        TokenStream tokenStream = researchAssistant.chat(buildPrompt(message, projectId, paperId));

        tokenStream
                .onPartialResponse(token -> {
                    sentPartial.set(true);
                    onPartialResponse.accept(token);
                })
                .onCompleteResponse(response -> {
                    if (!sentPartial.get()) {
                        String finalText = safeCompleteText(response);
                        onPartialResponse.accept(StringUtils.hasText(finalText)
                                ? finalText
                                : "AI returned an empty response. Please retry.");
                    }
                    onComplete.run();
                })
                .onError(error -> handleStreamError(error, message, projectId, paperId, onPartialResponse, onComplete, onError))
                .start();
    }

    private String safeCompleteText(ChatResponse response) {
        if (response == null || response.aiMessage() == null) {
            return "";
        }
        String text = response.aiMessage().text();
        return text == null ? "" : text;
    }

    private String buildPrompt(String message, Long projectId, Long paperId) {
        if (paperId == null) {
            return message;
        }

        PaperEntity paper = paperMapper.findById(paperId);
        if (paper == null) {
            return message;
        }

        StringBuilder prompt = new StringBuilder();
        prompt.append("You are helping with research discussion. Prefer the provided paper context when it is relevant.\n\n")
                .append("Paper title: ").append(paper.getTitle()).append('\n');

        if (paper.getCategory() != null) {
            prompt.append("Category: ").append(paper.getCategory()).append('\n');
        }
        if (paper.getAuthorsText() != null) {
            prompt.append("Authors: ").append(paper.getAuthorsText()).append('\n');
        }
        if (projectId != null) {
            prompt.append("Project ID: ").append(projectId).append('\n');
        }
        if (paper.getContentText() != null && !paper.getContentText().isBlank()) {
            String excerpt = paper.getContentText().length() > 4000
                    ? paper.getContentText().substring(0, 4000)
                    : paper.getContentText();
            prompt.append("\nPaper excerpt:\n").append(excerpt).append("\n");
        }

        prompt.append("\nUser question: ").append(message);
        return prompt.toString();
    }

    private void handleStreamError(Throwable error,
                                   String userQuestion,
                                   Long projectId,
                                   Long paperId,
                                   Consumer<String> onPartialResponse,
                                   Runnable onComplete,
                                   Consumer<Throwable> onError) {
        if (!isSslHandshakeError(error)) {
            onError.accept(error);
            return;
        }

        onPartialResponse.accept(buildHandshakeFallback(userQuestion, projectId, paperId));
        onComplete.run();
    }

    private boolean isSslHandshakeError(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof SSLHandshakeException) {
                return true;
            }
            String message = current.getMessage();
            if (StringUtils.hasText(message) && message.toLowerCase().contains("handshake")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String buildHandshakeFallback(String userQuestion, Long projectId, Long paperId) {
        StringBuilder fallback = new StringBuilder();
        fallback.append("AI upstream TLS handshake failed, so this answer is returned in fallback mode.\n\n");

        if (paperId != null) {
            PaperEntity paper = paperMapper.findById(paperId);
            if (paper != null) {
                fallback.append("Current paper: ").append(paper.getTitle()).append('\n');
                if (StringUtils.hasText(paper.getContentText())) {
                    String excerpt = paper.getContentText().length() > 320
                            ? paper.getContentText().substring(0, 320)
                            : paper.getContentText();
                    fallback.append("Parsed excerpt: ").append(excerpt).append("\n\n");
                }
            }
        }

        if (projectId != null) {
            fallback.append("Project ID: ").append(projectId).append('\n');
        }
        fallback.append("Your question: ").append(userQuestion).append("\n\n");
        fallback.append("Action needed: verify `app.ai.base-url` reachability/certificate chain, then retry.");
        return fallback.toString();
    }
}
