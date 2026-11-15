package com.pulsewatch.repository;

public record MonitoringAnalyticsSummary(
        Long totalChecks,
        Long successfulChecks,
        Long failedChecks,
        Double averageResponseTimeMs) {
}
