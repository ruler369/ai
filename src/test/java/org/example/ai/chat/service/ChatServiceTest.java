package org.example.ai.chat.service;

import dev.langchain4j.service.TokenStream;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.data.message.AiMessage;
import org.example.ai.platform.paper.mapper.PaperMapper;
import org.example.ai.platform.paper.model.PaperEntity;
import org.junit.jupiter.api.Test;

import javax.net.ssl.SSLHandshakeException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatServiceTest {

    @Test
    void emitsFinalResponseWhenStreamHasNoPartialTokens() {
        ResearchAssistant researchAssistant = mock(ResearchAssistant.class);
        PaperMapper paperMapper = mock(PaperMapper.class);
        ChatService chatService = new ChatService(researchAssistant, paperMapper);

        mockTokenStreamWithCompleteOnly(researchAssistant, "final complete response");

        StringBuilder partials = new StringBuilder();
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicBoolean errorCalled = new AtomicBoolean(false);

        chatService.streamChat(
                "hello",
                null,
                null,
                partials::append,
                () -> completed.set(true),
                error -> errorCalled.set(true)
        );

        assertEquals("final complete response", partials.toString());
        assertTrue(completed.get());
        assertFalse(errorCalled.get());
    }

    @Test
    void emitsFallbackWhenCompleteResponseTextIsEmpty() {
        ResearchAssistant researchAssistant = mock(ResearchAssistant.class);
        PaperMapper paperMapper = mock(PaperMapper.class);
        ChatService chatService = new ChatService(researchAssistant, paperMapper);

        mockTokenStreamWithCompleteOnly(researchAssistant, "");

        StringBuilder partials = new StringBuilder();
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicBoolean errorCalled = new AtomicBoolean(false);

        chatService.streamChat(
                "hello",
                null,
                null,
                partials::append,
                () -> completed.set(true),
                error -> errorCalled.set(true)
        );

        assertEquals("AI returned an empty response. Please retry.", partials.toString());
        assertTrue(completed.get());
        assertFalse(errorCalled.get());
    }

    @Test
    void returnsFallbackMessageWhenSslHandshakeFails() throws Exception {
        ResearchAssistant researchAssistant = mock(ResearchAssistant.class);
        PaperMapper paperMapper = mock(PaperMapper.class);
        ChatService chatService = new ChatService(researchAssistant, paperMapper);

        PaperEntity paper = new PaperEntity();
        paper.setId(9L);
        paper.setTitle("TLS Paper");
        paper.setContentText("This paper explains replication and consistency.");
        when(paperMapper.findById(9L)).thenReturn(paper);

        TokenStream tokenStream = mockTokenStream(
                researchAssistant,
                new SSLHandshakeException("Remote host terminated the handshake")
        );

        AtomicReference<String> partial = new AtomicReference<>();
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicBoolean errorCalled = new AtomicBoolean(false);

        chatService.streamChat(
                "What is the core contribution?",
                3L,
                9L,
                partial::set,
                () -> completed.set(true),
                error -> errorCalled.set(true)
        );

        assertNotNull(tokenStream);
        assertTrue(completed.get());
        assertFalse(errorCalled.get());
        assertNotNull(partial.get());
        assertTrue(partial.get().contains("TLS handshake failed"));
        assertTrue(partial.get().contains("Current paper: TLS Paper"));
    }

    @Test
    void keepsOriginalErrorFlowForNonSslErrors() {
        ResearchAssistant researchAssistant = mock(ResearchAssistant.class);
        PaperMapper paperMapper = mock(PaperMapper.class);
        ChatService chatService = new ChatService(researchAssistant, paperMapper);

        mockTokenStream(researchAssistant, new RuntimeException("upstream unavailable"));

        AtomicReference<String> partial = new AtomicReference<>();
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicBoolean errorCalled = new AtomicBoolean(false);

        chatService.streamChat(
                "hello",
                null,
                null,
                partial::set,
                () -> completed.set(true),
                error -> errorCalled.set(true)
        );

        assertTrue(errorCalled.get());
        assertFalse(completed.get());
        assertTrue(partial.get() == null || partial.get().isBlank());
    }

    private TokenStream mockTokenStream(ResearchAssistant researchAssistant, Throwable throwable) {
        TokenStream tokenStream = mock(TokenStream.class);
        when(researchAssistant.chat(anyString())).thenReturn(tokenStream);

        AtomicReference<Consumer<Throwable>> errorConsumer = new AtomicReference<>();
        when(tokenStream.onPartialResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onCompleteResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onError(any())).thenAnswer(invocation -> {
            errorConsumer.set(invocation.getArgument(0));
            return tokenStream;
        });
        doAnswer(invocation -> {
            errorConsumer.get().accept(throwable);
            return null;
        }).when(tokenStream).start();

        return tokenStream;
    }

    private TokenStream mockTokenStreamWithCompleteOnly(ResearchAssistant researchAssistant, String completeText) {
        TokenStream tokenStream = mock(TokenStream.class);
        when(researchAssistant.chat(anyString())).thenReturn(tokenStream);

        AtomicReference<Consumer<ChatResponse>> completeConsumer = new AtomicReference<>();
        when(tokenStream.onPartialResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onCompleteResponse(any())).thenAnswer(invocation -> {
            completeConsumer.set(invocation.getArgument(0));
            return tokenStream;
        });
        when(tokenStream.onError(any())).thenReturn(tokenStream);
        doAnswer(invocation -> {
            ChatResponse response = ChatResponse.builder()
                    .aiMessage(AiMessage.from(completeText))
                    .build();
            completeConsumer.get().accept(response);
            return null;
        }).when(tokenStream).start();

        return tokenStream;
    }
}
