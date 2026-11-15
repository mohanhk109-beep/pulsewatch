package com.pulsewatch.dto;

import java.util.List;

public record MonitoringHistoryResponse(
        List<MonitoringResultResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
