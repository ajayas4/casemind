package com.ai.casemind.controller;

import com.ai.casemind.dto.EvaluationSample;
import com.ai.casemind.model.EvaluationResult;
import com.ai.casemind.service.EvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/eval")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class EvaluationController {

    private final EvaluationService evaluationService;

    @PostMapping("/single")
    public ResponseEntity<EvaluationResult> evaluateSingle(@RequestBody EvaluationSample request, @RequestParam(required = false) String caseId) {
        EvaluationResult result = evaluationService.evaluateSingle(request.getQuestion(), request.getAnswer(), request.getContexts(), request.getGround_truth(), caseId);
        return result != null ? ResponseEntity.ok(result) : ResponseEntity.badRequest().build();
    }

    @PostMapping("/batch")
    public ResponseEntity<List<EvaluationResult>> evaluateBatch(@RequestBody List<EvaluationSample> samples, @RequestParam(required = false) String caseId) {
        List<EvaluationResult> results = evaluationService.evaluateBatch(samples, caseId);
        return !results.isEmpty() ? ResponseEntity.ok(results) : ResponseEntity.badRequest().build();
    }

    @GetMapping("/results")
    public ResponseEntity<List<EvaluationResult>> getResults(@RequestParam(required = false) String caseId) {
        return ResponseEntity.ok(evaluationService.getHistory(caseId));
    }
}
