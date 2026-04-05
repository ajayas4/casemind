package com.ai.casemind.service;

import com.ai.casemind.model.Chunk;
import com.ai.casemind.model.Tenant;
import com.ai.casemind.repository.ChunkRepository;
import com.ai.casemind.repository.DocumentRepository;
import com.ai.casemind.repository.TenantRepository;
import com.ai.casemind.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DemoCleanupService {

    private static final String DEMO_SLUG_PREFIX = "apex-law-firm-";

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;
    private final VectorStore vectorStore;

    @Transactional
    public int cleanup() {
        List<Tenant> demoTenants = tenantRepository.findBySlugStartingWith(DEMO_SLUG_PREFIX);

        if (demoTenants.isEmpty()) {
            log.info("Demo cleanup: no demo tenants found, nothing to clean.");
            return 0;
        }

        log.info("Demo cleanup: found {} demo tenant(s) to remove.", demoTenants.size());

        for (Tenant tenant : demoTenants) {
            UUID tenantId = tenant.getId();
            log.info("Demo cleanup: processing tenant {} ({})", tenant.getSlug(), tenantId);

            // 1. Collect Milvus embedding IDs from chunks
            List<Chunk> chunks = chunkRepository.findAllByTenantId(tenantId);
            List<String> embeddingIds = chunks.stream()
                    .map(Chunk::getEmbeddingId)
                    .filter(id -> id != null && !id.isBlank())
                    .collect(Collectors.toList());

            // 2. Delete vectors from Milvus
            if (!embeddingIds.isEmpty()) {
                try {
                    vectorStore.delete(embeddingIds);
                    log.info("Demo cleanup: deleted {} vectors from Milvus for tenant {}", embeddingIds.size(), tenantId);
                } catch (Exception e) {
                    log.warn("Demo cleanup: failed to delete Milvus vectors for tenant {}: {}", tenantId, e.getMessage());
                }
            }

            // 3. Delete chunks from PostgreSQL
            chunkRepository.deleteAll(chunks);

            // 4. Delete documents
            documentRepository.deleteAll(documentRepository.findAllByTenantId(tenantId));

            // 5. Delete users
            userRepository.deleteAll(userRepository.findByTenantId(tenantId));

            // 6. Delete the tenant itself
            tenantRepository.delete(tenant);

            log.info("Demo cleanup: tenant {} fully removed.", tenant.getSlug());
        }

        return demoTenants.size();
    }
}
