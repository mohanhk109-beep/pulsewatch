package com.pulsewatch.entity;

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
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "alerts", indexes = {
        @Index(name = "idx_alert_api_created_at", columnList = "monitored_api_id, created_at"),
        @Index(name = "idx_alert_is_read", columnList = "is_read")
})
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertSeverity severity;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitored_api_id", nullable = false)
    private MonitoredApi monitoredApi;

    protected Alert() {
    }

    public Alert(String message, AlertSeverity severity, MonitoredApi monitoredApi) {
        this.message = message;
        this.severity = severity;
        this.monitoredApi = monitoredApi;
    }

    public Long getId() { return id; }
    public String getMessage() { return message; }
    public AlertSeverity getSeverity() { return severity; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isRead() { return read; }
    public MonitoredApi getMonitoredApi() { return monitoredApi; }

    public void markRead() {
        this.read = true;
    }
    @Override
    public String toString() {
        return "Alert{id=" + id + ", severity=" + severity + ", read=" + read + "}";
    }
}

