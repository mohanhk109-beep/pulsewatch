package com.pulsewatch.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "monitoring_results", indexes = {
        @Index(name = "idx_result_api_checked_at", columnList = "monitored_api_id, checked_at")
})
public class MonitoringResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CheckStatus status;

    @Column(name = "http_status_code")
    private Integer httpStatusCode;

    @Column(name = "response_time_ms")
    private Long responseTimeMs;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "checked_at", nullable = false, updatable = false)
    private Instant checkedAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitored_api_id", nullable = false)
    private MonitoredApi monitoredApi;

    @OneToOne(mappedBy = "monitoringResult", cascade = CascadeType.REMOVE)
    private AiAnalysis aiAnalysis;

    protected MonitoringResult() {
    }

    public MonitoringResult(CheckStatus status, Integer httpStatusCode,
                            Long responseTimeMs, String errorMessage, MonitoredApi monitoredApi) {
        this(status, httpStatusCode, responseTimeMs, errorMessage, monitoredApi, Instant.now());
    }

    public MonitoringResult(CheckStatus status, Integer httpStatusCode,
                            Long responseTimeMs, String errorMessage, MonitoredApi monitoredApi,
                            Instant checkedAt) {
        this.status = status;
        this.httpStatusCode = httpStatusCode;
        this.responseTimeMs = responseTimeMs;
        this.errorMessage = errorMessage;
        this.monitoredApi = monitoredApi;
        this.checkedAt = checkedAt;
    }

    public Long getId() { return id; }
    public CheckStatus getStatus() { return status; }
    public Integer getHttpStatusCode() { return httpStatusCode; }
    public Long getResponseTimeMs() { return responseTimeMs; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getCheckedAt() { return checkedAt; }
    public MonitoredApi getMonitoredApi() { return monitoredApi; }
    public AiAnalysis getAiAnalysis() { return aiAnalysis; }
    @Override
    public String toString() {
        return "MonitoringResult{id=" + id + ", status=" + status + ", checkedAt=" + checkedAt + "}";
    }
}

