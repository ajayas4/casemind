package com.ai.casemind.repository;

import com.ai.casemind.model.Chunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChunkRepository extends JpaRepository<Chunk, UUID> {
    List<Chunk> findAllByTenantId(UUID tenantId);
    List<Chunk> findAllByTenantIdAndDocumentId(UUID tenantId, UUID documentId);
    List<Chunk> findAllByTenantIdAndIdIn(UUID tenantId, List<UUID> ids);
}
