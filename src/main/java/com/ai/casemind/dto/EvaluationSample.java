package com.ai.casemind.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationSample {
    private String question;
    private String answer;
    private List<String> contexts;
    private String ground_truth;
}
