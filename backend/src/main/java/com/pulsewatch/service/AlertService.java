package com.pulsewatch.service;

import com.pulsewatch.dto.AlertPageResponse;
import com.pulsewatch.dto.AlertResponse;
import com.pulsewatch.dto.UnreadAlertCountResponse;
import com.pulsewatch.entity.Alert;
import com.pulsewatch.entity.AppUser;
import com.pulsewatch.exception.ResourceNotFoundException;
import com.pulsewatch.repository.AlertRepository;
import com.pulsewatch.repository.AppUserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {

    private final AlertRepository alertRepository;
    private final AppUserRepository userRepository;

    public AlertService(AlertRepository alertRepository, AppUserRepository userRepository) {
        this.alertRepository = alertRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AlertPageResponse list(String email, boolean unreadOnly, int page, int size) {
        validatePage(page, size);
        Long ownerId = findUser(email).getId();
        Page<Alert> alerts = unreadOnly
                ? alertRepository.findAllByMonitoredApiOwnerIdAndReadFalseOrderByCreatedAtDesc(ownerId,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                : alertRepository.findAllByMonitoredApiOwnerIdOrderByCreatedAtDesc(ownerId,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new AlertPageResponse(alerts.getContent().stream().map(this::toResponse).toList(),
                alerts.getNumber(), alerts.getSize(), alerts.getTotalElements(), alerts.getTotalPages());
    }

    @Transactional(readOnly = true)
    public UnreadAlertCountResponse unreadCount(String email) {
        Long ownerId = findUser(email).getId();
        return new UnreadAlertCountResponse(alertRepository.countByMonitoredApiOwnerIdAndReadFalse(ownerId));
    }

    @Transactional
    public AlertResponse markRead(String email, Long alertId) {
        Long ownerId = findUser(email).getId();
        Alert alert = alertRepository.findByIdAndMonitoredApiOwnerId(alertId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found."));
        alert.markRead();
        return toResponse(alert);
    }

    @Transactional
    public int markAllRead(String email) {
        Long ownerId = findUser(email).getId();
        return alertRepository.markAllRead(ownerId);
    }

    private AppUser findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }

    private AlertResponse toResponse(Alert alert) {
        return new AlertResponse(alert.getId(), alert.getMonitoredApi().getId(),
                alert.getMonitoredApi().getName(), alert.getMessage(), alert.getSeverity(),
                alert.getCreatedAt(), alert.isRead());
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }
    }
}
