package com.pulsewatch.dto;

import com.pulsewatch.entity.HttpMethod;
import java.time.Instant;

public record MonitoredApiResponse(
        Long id,
        String name,
        String url,
        HttpMethod httpMethod,
        int monitoringIntervalSeconds,
        int timeoutMillis,
        int expectedStatusCode,
        boolean enabled,
        boolean writeMethodMonitoringConfirmed,
        String requestBody,
        String contentType,
        Instant createdAt) {
}
