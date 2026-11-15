package com.pulsewatch.dto;

import com.pulsewatch.entity.HttpMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MonitoredApiRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 2048) String url,
        @NotNull HttpMethod httpMethod,
        @Min(30) @Max(86400) int monitoringIntervalSeconds,
        @Min(500) @Max(120000) int timeoutMillis,
        @Min(100) @Max(599) int expectedStatusCode,
        boolean enabled,
        boolean confirmWriteMethodMonitoring,
        @Size(max = 100000) String requestBody,
        @Size(max = 100) String contentType) {
}
