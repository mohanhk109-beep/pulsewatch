package com.pulsewatch.controller;

import com.pulsewatch.dto.AlertPageResponse;
import com.pulsewatch.dto.AlertResponse;
import com.pulsewatch.dto.MarkAllReadResponse;
import com.pulsewatch.dto.UnreadAlertCountResponse;
import com.pulsewatch.service.AlertService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public AlertPageResponse list(@AuthenticationPrincipal Jwt user,
                                  @RequestParam(defaultValue = "false") boolean unreadOnly,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        return alertService.list(user.getSubject(), unreadOnly, page, size);
    }

    @GetMapping("/unread-count")
    public UnreadAlertCountResponse unreadCount(@AuthenticationPrincipal Jwt user) {
        return alertService.unreadCount(user.getSubject());
    }

    @PatchMapping("/{id}/read")
    public AlertResponse markRead(@AuthenticationPrincipal Jwt user, @PathVariable Long id) {
        return alertService.markRead(user.getSubject(), id);
    }

    @PatchMapping("/read-all")
    public MarkAllReadResponse markAllRead(@AuthenticationPrincipal Jwt user) {
        return new MarkAllReadResponse(alertService.markAllRead(user.getSubject()));
    }
}
