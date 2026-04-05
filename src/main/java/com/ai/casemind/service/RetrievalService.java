package com.ai.casemind.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class RetrievalService {

    private final VectorStore vectorStore;

    // Milvus COSINE scores for text-embedding-3-small
    private static final double SIMILARITY_THRESHOLD = 0.30;

    public List<Document> retrieveRelevantChunks(String question, UUID tenantId, String caseId) {
        log.info("Retrieving relevant chunks for tenant: {}, caseId: {}", tenantId, caseId);

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression filterExpression;

        if (caseId != null) {
            filterExpression = b.and(
                    b.eq("tenant_id", tenantId.toString()),
                    b.eq("case_id", caseId.toString())
            ).build();
        } else {
            filterExpression = b.eq("tenant_id", tenantId.toString()).build();
        }

        log.info("Vector search filter enforced: {}", filterExpression);

        // Use a higher topK for global search to cast a wider net across all cases
        int topK = caseId != null ? 20 : 30;

        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(topK)
                .similarityThreshold(SIMILARITY_THRESHOLD)
                .filterExpression(filterExpression)
                .build();

        List<Document> results = vectorStore.similaritySearch(request);
        log.info("First stage: retrieved {} results", results.size());

        List<Document> reRanked = results.stream()
                .filter(doc -> doc.getScore() != null && doc.getScore() >= SIMILARITY_THRESHOLD)
                .sorted((d1, d2) -> {
                    double score1 = calculateHybridScore(d1, question);
                    double score2 = calculateHybridScore(d2, question);
                    return Double.compare(score2, score1);
                })
                .limit(5)
                .toList();

        log.info("Second stage (re-ranking): selected top {} chunks", reRanked.size());
        return reRanked;
    }

    private double calculateHybridScore(Document doc, String question) {
        double semanticScore = doc.getScore() != null ? doc.getScore() : 0.0;
        double keywordScore = calculateKeywordOverlap(doc.getText().toLowerCase(), question.toLowerCase());

        // Prefer TEXT chunks over TABLE chunks.
        // TABLE chunks often contain question text / headers rather than answer prose,
        // causing them to score misleadingly high in keyword overlap.
        String chunkType = (String) doc.getMetadata().getOrDefault("type", "TEXT");
        double typeBoost = "TEXT".equalsIgnoreCase(chunkType) ? 0.10 : -0.05;

        return (semanticScore * 0.7) + (keywordScore * 0.2) + typeBoost;
    }

    private double calculateKeywordOverlap(String text, String query) {
        String[] textWords = text.split("\\W+");
        String[] queryWords = query.split("\\W+");

        java.util.Set<String> textSet = new java.util.HashSet<>(java.util.Arrays.asList(textWords));
        java.util.Set<String> querySet = new java.util.HashSet<>(java.util.Arrays.asList(queryWords));

        long intersection = querySet.stream().filter(textSet::contains).count();
        if (querySet.isEmpty()) return 0.0;

        return (double) intersection / querySet.size();
    }
}
