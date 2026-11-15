package com.pulsewatch.controller;

import com.pulsewatch.dto.MonitoredApiRequest;
import com.pulsewatch.dto.MonitoredApiResponse;
import com.pulsewatch.dto.MonitoringResultResponse;
import com.pulsewatch.monitoring.MonitoringCoordinator;
import com.pulsewatch.service.MonitoredApiService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/monitored-apis")
public class MonitoredApiController {

    private final MonitoredApiService monitoredApiService;
    private final MonitoringCoordinator monitoringCoordinator;

    public MonitoredApiController(MonitoredApiService monitoredApiService,
                                  MonitoringCoordinator monitoringCoordinator) {
        this.monitoredApiService = monitoredApiService;
        this.monitoringCoordinator = monitoringCoordinator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MonitoredApiResponse create(@AuthenticationPrincipal Jwt user,
                                       @Valid @RequestBody MonitoredApiRequest request) {
        return monitoredApiService.create(user.getSubject(), request);
    }

    @GetMapping
    public List<MonitoredApiResponse> list(@AuthenticationPrincipal Jwt user) {
        return monitoredApiService.list(user.getSubject());
    }

    @GetMapping("/{id}")
    public MonitoredApiResponse get(@AuthenticationPrincipal Jwt user, @PathVariable Long id) {
        return monitoredApiService.get(user.getSubject(), id);
    }

    @PutMapping("/{id}")
    public MonitoredApiResponse update(@AuthenticationPrincipal Jwt user, @PathVariable Long id,
                                       @Valid @RequestBody MonitoredApiRequest request) {
        return monitoredApiService.update(user.getSubject(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt user, @PathVariable Long id) {
        monitoredApiService.delete(user.getSubject(), id);
    }

    @PostMapping("/{id}/checks")
    public MonitoringResultResponse checkNow(@AuthenticationPrincipal Jwt user, @PathVariable Long id) {
        return monitoringCoordinator.checkNow(user.getSubject(), id);
    }
}


