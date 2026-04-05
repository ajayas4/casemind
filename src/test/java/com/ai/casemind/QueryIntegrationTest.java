package com.ai.casemind;

import com.ai.casemind.dto.QueryRequest;
import com.ai.casemind.model.*;
import com.ai.casemind.repository.ChunkRepository;
import com.ai.casemind.repository.DocumentRepository;
import com.ai.casemind.repository.TenantRepository;
import com.ai.casemind.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class QueryIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private ChunkRepository chunkRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private VectorStore vectorStore;

    @MockitoBean
    private ChatModel chatModel;

    private String tenantAToken;
    private UUID tenantAId;
    private UUID chunkAId;

    @BeforeEach
    void setUp() {
        chunkRepository.deleteAll();
        documentRepository.deleteAll();
        userRepository.deleteAll();
        tenantRepository.deleteAll();

        // Setup Tenant A
        Tenant tenantA = Tenant.builder()
                .name("Tenant A")
                .slug("tenant-a")
                .adminEmail("admin@tenanta.com")
                .status(TenantStatus.ACTIVE)
                .build();
        tenantA = tenantRepository.save(tenantA);
        tenantAId = tenantA.getId();

        User userA = User.builder()
                .email("admin@tenanta.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(UserRole.ROLE_TENANT_ADMIN)
                .tenantId(tenantAId)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(userA);

        // Create Document and Chunk for Tenant A
        Document docA = Document.builder()
                .tenantId(tenantAId)
                .caseId("case-123")
                .originalFilename("contract.pdf")
                .storedPath("/tmp/contract.pdf")
                .uploadedBy("admin@tenanta.com")
                .status(DocumentStatus.PROCESSED)
                .build();
        docA = documentRepository.save(docA);

        Chunk chunkA = Chunk.builder()
                .tenantId(tenantAId)
                .caseId("case-123")
                .documentId(docA.getId())
                .content("The penalty for late payment is 5% per month.")
                .chunkType("TEXT")
                .pageNumber(1)
                .chunkOrder(0)
                .build();
        chunkA = chunkRepository.save(chunkA);
        chunkAId = chunkA.getId();
    }

    @Test
    void testSuccessfulQueryWithReRanking() throws Exception {
        tenantAToken = loginAndGetToken("admin@tenanta.com", "Password123!");

        // Mock Vector Search (Top 20)
        org.springframework.ai.document.Document aiDoc = new org.springframework.ai.document.Document(
                chunkAId.toString(),
                "The penalty for late payment is 5% per month.",
                java.util.Map.of("tenant_id", tenantAId.toString())
        );
        
        // Use Reflection to set the score field (it's private in Spring AI Document)
        org.springframework.test.util.ReflectionTestUtils.setField(aiDoc, "score", 0.9);

        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(aiDoc));

        // Mock LLM Response
        AssistantMessage assistantMessage = new AssistantMessage("The penalty clause specifies a 5% monthly fee.");
        Generation generation = new Generation(assistantMessage);
        ChatResponse chatResponse = new ChatResponse(List.of(generation));
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse);

        QueryRequest request = QueryRequest.builder()
                .question("What is the penalty?")
                .caseId(UUID.randomUUID().toString()) // Use random UUID slug for test
                .build();

        mockMvc.perform(post("/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + tenantAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty())
                .andExpect(jsonPath("$.sources[0].documentName").value("contract.pdf"));
    }

    @Test
    void testLowSimilarityThreshold() throws Exception {
        tenantAToken = loginAndGetToken("admin@tenanta.com", "Password123!");
        
        org.springframework.ai.document.Document lowScoreDoc = new org.springframework.ai.document.Document(
                chunkAId.toString(),
                "Irrelevant content",
                java.util.Map.of("tenant_id", tenantAId.toString())
        );
        
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(lowScoreDoc));

        QueryRequest request = QueryRequest.builder()
                .question("Unrelated question")
                .caseId(null)
                .build();

        mockMvc.perform(post("/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + tenantAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Not found in documents"));
    }
}
