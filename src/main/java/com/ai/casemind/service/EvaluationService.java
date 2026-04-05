package com.ai.casemind.service;

import com.ai.casemind.dto.EvaluationRequest;
import com.ai.casemind.dto.EvaluationResponse;
import com.ai.casemind.dto.EvaluationSample;
import com.ai.casemind.model.EvaluationResult;
import com.ai.casemind.repository.EvaluationResultRepository;
import com.ai.casemind.security.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class EvaluationService {

    private final RestTemplate restTemplate;
    private final EvaluationResultRepository evaluationResultRepository;

    @Value("${app.eval-service.url:http://eval-service:8000}")
    private String evalServiceUrl;

    public EvaluationResult evaluateSingle(String question, String answer, List<String> contexts, String groundTruth, String caseId) {
        UUID tenantId = TenantContext.getTenantId();
        
        EvaluationSample sample = EvaluationSample.builder()
                .question(question)
                .answer(answer)
                .contexts(contexts)
                .ground_truth(groundTruth)
                .build();

        EvaluationRequest request = EvaluationRequest.builder()
                .samples(Collections.singletonList(sample))
                .build();

        long startTime = System.currentTimeMillis();
        try {
            EvaluationResponse response = restTemplate.postForObject(
                    evalServiceUrl + "/evaluate", request, EvaluationResponse.class);

            if (response != null && !response.getScores().isEmpty()) {
                Map<String, Object> scores = response.getScores().get(0);
                
                EvaluationResult result = EvaluationResult.builder()
                        .tenantId(tenantId)
                        .caseId(caseId)
                        .question(question)
                        .answer(answer)
                        .contexts(contexts)
                        .groundTruth(groundTruth)
                        .faithfulness(toDouble(scores.get("faithfulness")))
                        .answerRelevancy(toDouble(scores.get("answer_relevancy")))
                        .contextPrecision(toDouble(scores.get("context_precision")))
                        .latencyMs((double) (System.currentTimeMillis() - startTime))
                        .createdAt(LocalDateTime.now())
                        .build();

                return evaluationResultRepository.save(result);
            }
        } catch (Exception e) {
            log.error("Failed to run Ragas evaluation: {}", e.getMessage());
        }
        return null;
    }

    public List<EvaluationResult> evaluateBatch(List<EvaluationSample> samples, String caseId) {
        UUID tenantId = TenantContext.getTenantId();
        
        EvaluationRequest request = EvaluationRequest.builder()
                .samples(samples)
                .build();

        long startTime = System.currentTimeMillis();
        try {
            EvaluationResponse response = restTemplate.postForObject(
                    evalServiceUrl + "/evaluate", request, EvaluationResponse.class);

            if (response != null && response.getScores().size() == samples.size()) {
                double totalLatency = (double) (System.currentTimeMillis() - startTime);
                
                List<EvaluationResult> results = samples.stream()
                        .map(s -> {
                            int idx = samples.indexOf(s);
                            Map<String, Object> scores = response.getScores().get(idx);
                            return EvaluationResult.builder()
                                    .tenantId(tenantId)
                                    .caseId(caseId)
                                    .question(s.getQuestion())
                                    .answer(s.getAnswer())
                                    .contexts(s.getContexts())
                                    .groundTruth(s.getGround_truth())
                                    .faithfulness(toDouble(scores.get("faithfulness")))
                                    .answerRelevancy(toDouble(scores.get("answer_relevancy")))
                                    .contextPrecision(toDouble(scores.get("context_precision")))
                                    .latencyMs(totalLatency / samples.size())
                                    .createdAt(LocalDateTime.now())
                                    .build();
                        })
                        .collect(Collectors.toList());

                return evaluationResultRepository.saveAll(results);
            }
        } catch (Exception e) {
            log.error("Failed to run Batch Ragas evaluation: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    public List<EvaluationResult> getHistory(String caseId) {
        UUID tenantId = TenantContext.getTenantId();
        if (caseId != null) {
            return evaluationResultRepository.findAllByTenantIdAndCaseId(tenantId, caseId);
        }
        return evaluationResultRepository.findAllByTenantId(tenantId);
    }

    private Double toDouble(Object obj) {
        if (obj instanceof Number) {
            return ((Number) obj).doubleValue();
        }
        return 0.0;
    }
}
