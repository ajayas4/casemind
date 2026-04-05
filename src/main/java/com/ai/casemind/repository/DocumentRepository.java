package com.ai.casemind.repository;

import com.ai.casemind.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findAllByTenantId(UUID tenantId);
    List<Document> findAllByTenantIdAndCaseId(UUID tenantId, String caseId);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT d.caseId FROM Document d WHERE d.tenantId = :tenantId")
    List<String> findDistinctCaseIdsByTenantId(@org.springframework.data.repository.query.Param("tenantId") UUID tenantId);
}
