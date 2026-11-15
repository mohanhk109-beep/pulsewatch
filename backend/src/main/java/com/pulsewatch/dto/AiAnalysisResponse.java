package com.pulsewatch.dto;

import java.time.Instant;

public record AiAnalysisResponse(Long id, Long monitoringResultId, String possibleCause,
                                 String explanation, String recommendations, Instant createdAt) {
}
