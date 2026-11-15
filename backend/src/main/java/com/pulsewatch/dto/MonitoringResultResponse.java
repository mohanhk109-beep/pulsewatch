package com.pulsewatch.dto;

import com.pulsewatch.entity.CheckStatus;
import java.time.Instant;

public record MonitoringResultResponse(
        Long id,
        Long monitoredApiId,
        CheckStatus status,
        Integer httpStatusCode,
        Long responseTimeMs,
        String errorMessage,
        Instant checkedAt) {
}
