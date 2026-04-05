package com.ai.casemind.service;

import java.util.UUID;

public interface IngestionService {
    void processDocument(UUID documentId, UUID tenantId);
}
