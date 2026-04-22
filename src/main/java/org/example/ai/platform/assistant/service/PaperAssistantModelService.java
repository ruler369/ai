package org.example.ai.platform.assistant.service;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import org.example.ai.chat.config.AiChatProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Service
public class PaperAssistantModelService {

    private static final String PLACEHOLDER_API_KEY = "YOUR_API_KEY_HERE";

    private final ChatModel chatModel;
    private final AiChatProperties aiChatProperties;

    public PaperAssistantModelService(ChatModel chatModel, AiChatProperties aiChatProperties) {
        this.chatModel = chatModel;
        this.aiChatProperties = aiChatProperties;
    }

    public Optional<String> complete(String systemPrompt, List<Content> userContents) {
        if (!isConfigured() || !StringUtils.hasText(systemPrompt) || userContents == null || userContents.isEmpty()) {
            return Optional.empty();
        }

        try {
            List<ChatMessage> messages = List.of(
                    SystemMessage.from(systemPrompt),
                    UserMessage.from(userContents)
            );
            String text = chatModel.chat(messages).aiMessage().text();
            return StringUtils.hasText(text) ? Optional.of(text.trim()) : Optional.empty();
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    private boolean isConfigured() {
        return StringUtils.hasText(aiChatProperties.getApiKey())
                && !PLACEHOLDER_API_KEY.equals(aiChatProperties.getApiKey().trim());
    }
}
