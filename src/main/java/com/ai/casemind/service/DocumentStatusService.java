package com.ai.casemind.service;

import com.ai.casemind.model.DocumentStatus;
import com.ai.casemind.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentStatusService {

    private final DocumentRepository documentRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateStatus(UUID documentId, DocumentStatus status) {
        documentRepository.findById(documentId).ifPresent(doc -> {
            doc.setStatus(status);
            documentRepository.save(doc);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateStatusWithError(UUID documentId, DocumentStatus status, String error) {
        documentRepository.findById(documentId).ifPresent(doc -> {
            doc.setStatus(status);
            doc.setErrorMessage(error);
            documentRepository.save(doc);
        });
    }
}
