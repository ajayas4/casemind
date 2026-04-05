package com.ai.casemind.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class LLMService {

    private final ChatModel chatModel;

    public String generateAnswer(String systemPrompt, String context, String history, String question) {
        log.info("Generating expert answer from LLM with {} history chars...", (history != null ? history.length() : 0));

        SystemMessage systemMessage = new SystemMessage(systemPrompt);
        
        String userContent = String.format(
            "%s\n\nContext:\n%s\n\nQuestion: %s",
            history != null ? history : "",
            context,
            question
        );
        
        UserMessage userMessage = new UserMessage(userContent);
        Prompt prompt = new Prompt(List.of(systemMessage, userMessage));

        log.debug("Full prompt sent to LLM: sys_len={}, context_len={}, history_len={}", 
            systemPrompt.length(), context.length(), (history != null ? history.length() : 0));
        
        ChatResponse response = chatModel.call(prompt);
        return response.getResult().getOutput().getText();
    }
}
