package com.pulsewatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "ai_analyses")
public class AiAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitoring_result_id", nullable = false, unique = true)
    private MonitoringResult monitoringResult;

    @Column(name = "possible_cause", columnDefinition = "text")
    private String possibleCause;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(nullable = false, columnDefinition = "text")
    private String recommendations;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AiAnalysis() {
    }

    public AiAnalysis(MonitoringResult monitoringResult, String possibleCause,
                      String explanation, String recommendations) {
        this.monitoringResult = monitoringResult;
        this.possibleCause = possibleCause;
        this.explanation = explanation;
        this.recommendations = recommendations;
    }

    public Long getId() { return id; }
    public MonitoringResult getMonitoringResult() { return monitoringResult; }
    public String getPossibleCause() { return possibleCause; }
    public String getExplanation() { return explanation; }
    public String getRecommendations() { return recommendations; }
    public Instant getCreatedAt() { return createdAt; }
    @Override
    public String toString() {
        return "AiAnalysis{id=" + id + "}";
    }
}


