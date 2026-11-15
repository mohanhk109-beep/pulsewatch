package com.pulsewatch.dto;

import com.pulsewatch.entity.AlertSeverity;
import java.time.Instant;

public record AlertResponse(
        Long id,
        Long monitoredApiId,
        String monitoredApiName,
        String message,
        AlertSeverity severity,
        Instant createdAt,
        boolean read) {
}
