package com.ai.casemind.config;

import io.milvus.client.MilvusServiceClient;
import io.milvus.param.MetricType;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.milvus.MilvusVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Explicit MilvusVectorStore bean.
 *
 * Overrides the auto-configured bean to guarantee:
 *   - Collection name and database name are correct
 *   - Embedding dimension is explicitly 1536 (text-embedding-3-small)
 *   - MetricType is COSINE
 *   - Schema is initialized on startup
 *
 * Metadata (tenant_id, case_id, etc.) is stored in the JSON "metadata" field.
 * Spring AI's MilvusFilterExpressionConverter automatically rewrites
 * FilterExpressionBuilder keys as metadata["key"] == value, which is
 * valid Milvus JSON-path filter syntax.
 */
@Configuration
public class MilvusConfig {

    @Value("${spring.ai.vectorstore.milvus.collection-name:casemind}")
    private String collectionName;

    @Value("${spring.ai.vectorstore.milvus.database-name:default}")
    private String databaseName;

    @Bean
    public MilvusVectorStore vectorStore(MilvusServiceClient milvusClient,
                                         EmbeddingModel embeddingModel) {
        return MilvusVectorStore.builder(milvusClient, embeddingModel)
                .collectionName(collectionName)
                .databaseName(databaseName)
                .embeddingDimension(1536)
                .metricType(MetricType.COSINE)
                .initializeSchema(true)
                .build();
    }
}
