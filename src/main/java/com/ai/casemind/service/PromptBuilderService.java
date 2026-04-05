package com.ai.casemind.service;

import com.ai.casemind.dto.Message;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PromptBuilderService {

    private static final String SYSTEM_PROMPT = """
            You are a senior legal assistant for CaseMind. 
            Answer the user's question based ONLY on the provided context AND conversation history below.
            
            Strict Guidelines:
            1. Answer only from the context provided. Do not use outside knowledge.
            2. Do not hallucinate. If the answer is not in the context, say: "Not found in documents".
            3. Use the conversation history for context-aware follow-up questions.
            4. Cite the document name and page number for every specific claim or clause.
            5. Maintain a formal, analytical legal tone.
            """;

    private static final String CONTEXT_HEADER = "\n[Case: %s | Document: %s | Page: %d]\n";

    public String buildContextString(List<com.ai.casemind.model.Chunk> chunks, java.util.Map<java.util.UUID, String> docNames, java.util.Map<java.util.UUID, String> docCaseIdsMap) {
        StringBuilder sb = new StringBuilder("\nContext:\n");
        for (com.ai.casemind.model.Chunk chunk : chunks) {
            String docName = docNames.getOrDefault(chunk.getDocumentId(), "Unknown");
            String cId = docCaseIdsMap.getOrDefault(chunk.getDocumentId(), "Unknown");
            String caseName = cId.equals("demo-case-001") ? "Contract Review" : "Case: " + cId;
            int page = chunk.getPageNumber();
            
            sb.append(String.format(CONTEXT_HEADER, caseName, docName, page));
            sb.append(chunk.getContent());
            sb.append("\n");
        }
        return sb.toString();
    }

    public String buildConversationContext(List<Message> conversation) {
        if (conversation == null || conversation.isEmpty()) return "";
        
        StringBuilder sb = new StringBuilder("\nConversation:\n");
        for (Message msg : conversation) {
            String role = msg.getRole().equalsIgnoreCase("user") ? "User" : "Assistant";
            sb.append(role).append(": ").append(msg.getContent()).append("\n");
        }
        return sb.toString();
    }

    public String getSystemPrompt() {
        return SYSTEM_PROMPT;
    }
}
