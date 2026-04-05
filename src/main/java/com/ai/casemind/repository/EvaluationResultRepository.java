package com.ai.casemind.repository;

import com.ai.casemind.model.EvaluationResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EvaluationResultRepository extends JpaRepository<EvaluationResult, UUID> {
    List<EvaluationResult> findAllByTenantId(UUID tenantId);
    List<EvaluationResult> findAllByTenantIdAndCaseId(UUID tenantId, String caseId);
}
