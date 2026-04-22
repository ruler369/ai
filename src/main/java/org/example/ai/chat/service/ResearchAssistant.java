package org.example.ai.chat.service;

import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

public interface ResearchAssistant {

    TokenStream chat(@UserMessage String message);
}
