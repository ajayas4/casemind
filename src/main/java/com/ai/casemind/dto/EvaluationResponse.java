package com.ai.casemind.dto;

import lombok.*;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationResponse {
    private List<Map<String, Object>> scores;
    private Map<String, Double> summary;
}
