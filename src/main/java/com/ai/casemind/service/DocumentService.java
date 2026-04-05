package com.ai.casemind.service;

import com.ai.casemind.model.Document;
import com.ai.casemind.model.DocumentStatus;
import com.ai.casemind.repository.DocumentRepository;
import com.ai.casemind.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final IngestionService ingestionService;

    @Value("${casemind.upload.dir:uploads}")
    private String uploadDir;

    public List<UUID> uploadDocuments(MultipartFile[] files, String caseId, String uploadedBy) throws IOException {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new RuntimeException("Tenant context not found");
        }

        List<UUID> docIds = new ArrayList<>();
        Path uploadPath = Paths.get(uploadDir, tenantId.toString(), caseId);
        Files.createDirectories(uploadPath);

        for (MultipartFile file : files) {
            String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path filePath = uploadPath.resolve(filename);
            Files.write(filePath, file.getBytes());

            Document doc = Document.builder()
                    .tenantId(tenantId)
                    .caseId(caseId)
                    .originalFilename(file.getOriginalFilename())
                    .storedPath(filePath.toString())
                    .status(DocumentStatus.PENDING)
                    .uploadedBy(uploadedBy)
                    .build();

            doc = documentRepository.save(doc);
            docIds.add(doc.getId());

            // Trigger async processing
            ingestionService.processDocument(doc.getId(), tenantId);
        }

        return docIds;
    }

    public List<String> getAllCases() {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new RuntimeException("Tenant context not found");
        }
        return documentRepository.findDistinctCaseIdsByTenantId(tenantId);
    }

    public Document getDocumentStatus(UUID id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }

    public List<Document> getDocumentsByCase(String caseId) {
        UUID tenantId = TenantContext.getTenantId();
        return documentRepository.findAllByTenantIdAndCaseId(tenantId, caseId);
    }
}
