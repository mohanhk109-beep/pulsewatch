package com.pulsewatch.dto;

import java.time.Instant;

public record MonitoringAnalyticsResponse(
        Long monitoredApiId,
        Instant from,
        Instant to,
        long totalChecks,
        long successfulChecks,
        long failedChecks,
        double uptimePercentage,
        Double averageResponseTimeMs) {
}
