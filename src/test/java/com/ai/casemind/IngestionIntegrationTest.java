package com.ai.casemind;

import com.ai.casemind.model.*;
import com.ai.casemind.repository.ChunkRepository;
import com.ai.casemind.repository.DocumentRepository;
import com.ai.casemind.repository.TenantRepository;
import com.ai.casemind.repository.UserRepository;
import com.ai.casemind.security.JwtUtils;
import com.ai.casemind.service.PdfExtractionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ai.vectorstore.VectorStore;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class IngestionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private ChunkRepository chunkRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private VectorStore vectorStore;

    @MockitoBean
    private PdfExtractionService pdfExtractionService;

    private String tenantAToken;
    private UUID tenantAId;
    private String tenantBToken;
    private UUID tenantBId;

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
                .passwordHash(passwordEncoder.encode("password"))
                .role(UserRole.ROLE_TENANT_ADMIN)
                .tenantId(tenantAId)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(userA);
        tenantAToken = jwtUtils.generateToken(userA);

        // Setup Tenant B
        Tenant tenantB = Tenant.builder()
                .name("Tenant B")
                .slug("tenant-b")
                .adminEmail("admin@tenantb.com")
                .status(TenantStatus.ACTIVE)
                .build();
        tenantB = tenantRepository.save(tenantB);
        tenantBId = tenantB.getId();

        User userB = User.builder()
                .email("admin@tenantb.com")
                .passwordHash(passwordEncoder.encode("password"))
                .role(UserRole.ROLE_TENANT_ADMIN)
                .tenantId(tenantBId)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(userB);
        tenantBToken = jwtUtils.generateToken(userB);

        // Ensure upload dir exists
        new java.io.File("uploads").mkdirs();
    }

    @Test
    void testFullIngestionFlow() throws Exception {
        // Stub extraction
        DocumentElement text = new DocumentElement("TEXT", "Sample text content", 1, 0);
        DocumentElement table = new DocumentElement("TABLE", "Row: Col1 | Col2 |\nRow: Val1 | Val2 |", 1, 1);
        org.mockito.Mockito.when(pdfExtractionService.extractText(any())).thenReturn(List.of(text));
        org.mockito.Mockito.when(pdfExtractionService.extractTables(any())).thenReturn(List.of(table));

        MockMultipartFile file = new MockMultipartFile(
                "files", "test.pdf", MediaType.APPLICATION_PDF_VALUE, "PDF Content".getBytes());

        // 1. Upload
        mockMvc.perform(multipart("/documents/upload")
                        .file(file)
                        .param("caseId", "case-123")
                        .header("Authorization", "Bearer " + tenantAToken)
                        .header("X-Tenant-ID", tenantAId.toString()))
                .andExpect(status().isAccepted())
                .andExpect(status().isAccepted());

        // 2. Wait for processing (Awaitility)
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Document doc = documentRepository.findAll().stream()
                    .filter(d -> d.getCaseId().equals("case-123"))
                    .findFirst().orElseThrow();
            assertThat(doc.getStatus()).isEqualTo(DocumentStatus.PROCESSED);
        });

        // 3. Validate Chunks
        List<Chunk> chunks = chunkRepository.findAll();
        assertThat(chunks).isNotEmpty();
        assertThat(chunks.stream().anyMatch(c -> c.getContent().contains("Sample text content"))).isTrue();
        // Check for table content - ChunkingService converts table rows to sentences
        assertThat(chunks.stream().anyMatch(c -> c.getContent().contains("Val1") && c.getContent().contains("Val2"))).isTrue();
    }

    @Test
    void testMultiTenantIsolation() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "files", "tenantA.pdf", MediaType.APPLICATION_PDF_VALUE, "Tenant A Private Content".getBytes());

        // Upload for Tenant A
        mockMvc.perform(multipart("/documents/upload")
                        .file(file)
                        .param("caseId", "secret-case")
                        .header("Authorization", "Bearer " + tenantAToken)
                        .header("X-Tenant-ID", tenantAId.toString()))
                .andExpect(status().isAccepted());

        // Wait for Tenant A processing
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<Document> docs = documentRepository.findAllByTenantId(tenantAId);
            assertThat(docs).isNotEmpty();
            assertThat(docs.get(0).getStatus()).isEqualTo(DocumentStatus.PROCESSED);
        });

        // Verify Tenant B cannot see Tenant A's documents
        List<Document> tenantBDocs = documentRepository.findAllByTenantId(tenantBId);
        assertThat(tenantBDocs).isEmpty();

        // Verify Tenant B cannot see Tenant A's chunks
        List<Chunk> tenantBChunks = chunkRepository.findAllByTenantId(tenantBId);
        assertThat(tenantBChunks).isEmpty();
    }

    @Test
    void testIngestionFailure() throws Exception {
        // Mock failure in extraction
        doThrow(new RuntimeException("Extraction failed")).when(pdfExtractionService).extractText(any());

        MockMultipartFile file = new MockMultipartFile(
                "files", "fail.pdf", MediaType.APPLICATION_PDF_VALUE, "Bad PDF".getBytes());

        mockMvc.perform(multipart("/documents/upload")
                        .file(file)
                        .param("caseId", "bad-case")
                        .header("Authorization", "Bearer " + tenantAToken)
                        .header("X-Tenant-ID", tenantAId.toString()))
                .andExpect(status().isAccepted());

        // Wait for failed status
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<Document> docs = documentRepository.findAllByTenantIdAndCaseId(tenantAId, "bad-case");
            assertThat(docs).hasSize(1);
            assertThat(docs.get(0).getStatus()).isEqualTo(DocumentStatus.FAILED);
            assertThat(docs.get(0).getErrorMessage()).contains("Extraction failed");
        });
    }
}
