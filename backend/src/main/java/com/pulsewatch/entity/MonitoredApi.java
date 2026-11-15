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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "monitored_apis", indexes = {
        @Index(name = "idx_monitored_api_owner", columnList = "owner_id"),
        @Index(name = "idx_monitored_api_enabled", columnList = "enabled"),
        @Index(name = "idx_monitored_api_next_check", columnList = "next_check_at")
})
public class MonitoredApi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "http_method", nullable = false, length = 10)
    private HttpMethod httpMethod;

    @Column(name = "monitoring_interval_seconds", nullable = false)
    private int monitoringIntervalSeconds;

    @Column(name = "timeout_millis", nullable = false)
    private int timeoutMillis;

    @Column(name = "expected_status_code", nullable = false)
    private int expectedStatusCode;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "request_body", columnDefinition = "text")
    private String requestBody;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "write_method_monitoring_confirmed", nullable = false,
            columnDefinition = "boolean not null default false")
    private boolean writeMethodMonitoringConfirmed;

    @Column(name = "next_check_at")
    private Instant nextCheckAt = Instant.now();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private AppUser owner;

    @OneToMany(mappedBy = "monitoredApi", cascade = CascadeType.REMOVE)
    private List<MonitoringResult> results = new ArrayList<>();

    @OneToMany(mappedBy = "monitoredApi", cascade = CascadeType.REMOVE)
    private List<Alert> alerts = new ArrayList<>();

    protected MonitoredApi() {
    }

    public MonitoredApi(String name, String url, HttpMethod httpMethod,
                        int monitoringIntervalSeconds, int timeoutMillis,
                        int expectedStatusCode, AppUser owner) {
        this.name = name;
        this.url = url;
        this.httpMethod = httpMethod;
        this.monitoringIntervalSeconds = monitoringIntervalSeconds;
        this.timeoutMillis = timeoutMillis;
        this.expectedStatusCode = expectedStatusCode;
        this.owner = owner;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getUrl() { return url; }
    public HttpMethod getHttpMethod() { return httpMethod; }
    public int getMonitoringIntervalSeconds() { return monitoringIntervalSeconds; }
    public int getTimeoutMillis() { return timeoutMillis; }
    public int getExpectedStatusCode() { return expectedStatusCode; }
    public boolean isEnabled() { return enabled; }
    public String getRequestBody() { return requestBody; }
    public String getContentType() { return contentType; }
    public boolean isWriteMethodMonitoringConfirmed() { return writeMethodMonitoringConfirmed; }
    public Instant getNextCheckAt() { return nextCheckAt; }
    public Instant getCreatedAt() { return createdAt; }
    public AppUser getOwner() { return owner; }
    public List<MonitoringResult> getResults() { return List.copyOf(results); }
    public List<Alert> getAlerts() { return List.copyOf(alerts); }

    public void updateConfiguration(String name, String url, HttpMethod httpMethod,
                                    int monitoringIntervalSeconds, int timeoutMillis,
                                    int expectedStatusCode, boolean enabled,
                                    String requestBody, String contentType,
                                    boolean writeMethodMonitoringConfirmed) {
        this.name = name;
        this.url = url;
        this.httpMethod = httpMethod;
        this.monitoringIntervalSeconds = monitoringIntervalSeconds;
        this.timeoutMillis = timeoutMillis;
        this.expectedStatusCode = expectedStatusCode;
        this.enabled = enabled;
        this.requestBody = requestBody;
        this.contentType = contentType;
        this.writeMethodMonitoringConfirmed = writeMethodMonitoringConfirmed;
        this.nextCheckAt = Instant.now();
    }

    public void scheduleNextCheck(Instant nextCheckAt) {
        this.nextCheckAt = nextCheckAt;
    }

    @Override
    public String toString() {
        return "MonitoredApi{id=" + id + ", name='" + name + "', url='" + url + "'}";
    }
}

