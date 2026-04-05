package com.ai.casemind.service;

import com.ai.casemind.model.*;
import com.ai.casemind.repository.ChunkRepository;
import com.ai.casemind.repository.DocumentRepository;
import com.ai.casemind.security.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionServiceImpl implements IngestionService {

    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;
    private final PdfExtractionService pdfExtractionService;
    private final ChunkingService chunkingService;
    private final VectorStore vectorStore;
    private final DocumentStatusService documentStatusService;

    @Async
    public void processDocument(UUID documentId, UUID tenantId) {
        // Set tenant context for async thread
        TenantContext.setTenantId(tenantId);
        
        try {
            documentStatusService.updateStatus(documentId, DocumentStatus.PROCESSING);
            
            Document doc = documentRepository.findById(documentId).orElseThrow();
            log.info("Starting production ingestion for: {} (Tenant: {})", doc.getOriginalFilename(), tenantId);

            byte[] bytes = Files.readAllBytes(new File(doc.getStoredPath()).toPath());

            // 1. Unified Extraction
            List<DocumentElement> textElements = pdfExtractionService.extractText(bytes);
            List<DocumentElement> tableElements = pdfExtractionService.extractTables(bytes);
            
            List<DocumentElement> allElements = new ArrayList<>();
            allElements.addAll(textElements);
            allElements.addAll(tableElements);
            
            // Fix 2: Merge properly and sort by page then order
            allElements.sort(Comparator
                    .comparingInt(DocumentElement::getPage)
                    .thenComparingInt(DocumentElement::getOrder));

            // 2. Focused Chunking
            List<Chunk> chunks = chunkingService.createChunks(doc, allElements);

            if (chunks.isEmpty()) {
                log.warn("No chunks generated for document {}. Marking as PROCESSED with empty index.", documentId);
                documentStatusService.updateStatus(documentId, DocumentStatus.PROCESSED);
                return;
            }

            // Save chunk metadata to Postgres first so each chunk gets a UUID
            log.info("Saving {} chunks to Postgres...", chunks.size());
            List<Chunk> savedChunks = chunkRepository.saveAll(chunks);

            // Map saved chunks → Spring AI Documents for Milvus
            log.info("Mapping {} chunks to Milvus...", savedChunks.size());
            List<org.springframework.ai.document.Document> aiDocs = savedChunks.stream()
                    .map(chunk -> {
                        String chunkId = chunk.getId().toString();
                        chunk.setEmbeddingId(chunkId);

                        return new org.springframework.ai.document.Document(
                            chunkId,
                            chunk.getContent(),
                            Map.of(
                                    "tenant_id", tenantId.toString(),
                                    "case_id", doc.getCaseId(),
                                    "document_id", doc.getId().toString(),
                                    "chunk_id", chunkId,
                                    "type", chunk.getChunkType(),
                                    "page", String.valueOf(chunk.getPageNumber())
                            )
                        );
                    })
                    .collect(Collectors.toList());

            // Batch add vectors to Milvus (triggers OpenAI embedding call)
            log.info("Storing {} vectors in Milvus for: {}", aiDocs.size(), doc.getOriginalFilename());
            vectorStore.add(aiDocs);

            // Persist embeddingId references back to Postgres
            chunkRepository.saveAll(savedChunks);

            documentStatusService.updateStatus(documentId, DocumentStatus.PROCESSED);
            log.info("Successfully completed ingestion for: {}", doc.getOriginalFilename());

        } catch (Exception e) {
            log.error("Fatal error during ingestion for document {}: {}", documentId, e.getMessage(), e);
            documentStatusService.updateStatusWithError(documentId, DocumentStatus.FAILED, e.getMessage());
        } finally {
            TenantContext.clear();
        }
    }
}
