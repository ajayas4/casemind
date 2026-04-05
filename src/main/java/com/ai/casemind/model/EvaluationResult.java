package com.ai.casemind.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "evaluation_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID tenantId;
    private String caseId;

    @Column(columnDefinition = "TEXT")
    private String question;

    @Column(columnDefinition = "TEXT")
    private String answer;

    @Column(columnDefinition = "TEXT")
    private String groundTruth;

    // Ragas Metrics
    private Double faithfulness;
    private Double answerRelevancy;
    private Double contextPrecision;

    private Double latencyMs;

    @ElementCollection
    @CollectionTable(name = "evaluation_result_contexts", joinColumns = @JoinColumn(name = "evaluation_result_id"))
    @Column(name = "context", columnDefinition = "TEXT")
    private java.util.List<String> contexts;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
