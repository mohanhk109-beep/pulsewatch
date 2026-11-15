package com.pulsewatch.controller;

import com.pulsewatch.dto.MonitoringAnalyticsResponse;
import com.pulsewatch.dto.MonitoringHistoryResponse;
import com.pulsewatch.service.MonitoringHistoryService;
import java.time.Instant;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/monitored-apis/{apiId}")
public class MonitoringHistoryController {

    private final MonitoringHistoryService historyService;

    public MonitoringHistoryController(MonitoringHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/results")
    public MonitoringHistoryResponse history(@AuthenticationPrincipal Jwt user,
                                             @PathVariable Long apiId,
                                             @RequestParam(required = false) Instant from,
                                             @RequestParam(required = false) Instant to,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return historyService.history(user.getSubject(), apiId, from, to, status, page, size);
    }

    @GetMapping("/analytics")
    public MonitoringAnalyticsResponse analytics(@AuthenticationPrincipal Jwt user,
                                                 @PathVariable Long apiId,
                                                 @RequestParam(required = false) Instant from,
                                                 @RequestParam(required = false) Instant to) {
        return historyService.analytics(user.getSubject(), apiId, from, to);
    }
}
