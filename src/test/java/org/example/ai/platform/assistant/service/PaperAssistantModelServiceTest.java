package org.example.ai.platform.assistant.service;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.example.ai.chat.config.AiChatProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static dev.langchain4j.data.message.AiMessage.aiMessage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaperAssistantModelServiceTest {

    @Test
    void skipsModelCallsWhenApiKeyIsNotConfigured() {
        ChatModel chatModel = mock(ChatModel.class);
        PaperAssistantModelService service = new PaperAssistantModelService(chatModel, properties("YOUR_API_KEY_HERE"));

        Optional<String> response = service.complete("system", List.of(TextContent.from("user")));

        assertFalse(response.isPresent());
        verifyNoInteractions(chatModel);
    }

    @Test
    void sendsSystemAndUserMessagesToChatModelWhenConfigured() {
        ChatModel chatModel = mock(ChatModel.class);
        when(chatModel.chat(anyList())).thenReturn(ChatResponse.builder().aiMessage(aiMessage("AI answer")).build());
        PaperAssistantModelService service = new PaperAssistantModelService(chatModel, properties("test-key"));

        Optional<String> response = service.complete("system prompt", List.of(TextContent.from("user prompt")));

        assertTrue(response.isPresent());
        assertEquals("AI answer", response.get());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ChatMessage>> messagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(chatModel).chat(messagesCaptor.capture());
        List<ChatMessage> messages = messagesCaptor.getValue();
        assertEquals(2, messages.size());
        assertInstanceOf(SystemMessage.class, messages.get(0));
        assertEquals("system prompt", ((SystemMessage) messages.get(0)).text());
        assertInstanceOf(UserMessage.class, messages.get(1));
        List<Content> contents = ((UserMessage) messages.get(1)).contents();
        assertEquals(1, contents.size());
        assertEquals("user prompt", ((TextContent) contents.get(0)).text());
    }

    private AiChatProperties properties(String apiKey) {
        AiChatProperties properties = new AiChatProperties();
        properties.setApiKey(apiKey);
        properties.setBaseUrl("https://api.example.com/v1");
        properties.setModelName("test-model");
        return properties;
    }
}
