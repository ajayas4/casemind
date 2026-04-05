package com.ai.casemind.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryRequest {
    @NotBlank(message = "Question cannot be blank")
    private String question;
    
    private String caseId; // Optional: searches across all cases if null
    
    private List<Message> conversation; // Optional: last few turns of conversation
}
