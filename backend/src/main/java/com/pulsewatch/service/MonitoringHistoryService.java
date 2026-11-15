package com.pulsewatch.service;

import com.pulsewatch.dto.MonitoringAnalyticsResponse;
import com.pulsewatch.dto.MonitoringHistoryResponse;
import com.pulsewatch.dto.MonitoringResultResponse;
import com.pulsewatch.entity.AppUser;
import com.pulsewatch.entity.CheckStatus;
import com.pulsewatch.entity.MonitoredApi;
import com.pulsewatch.entity.MonitoringResult;
import com.pulsewatch.exception.ResourceNotFoundException;
import com.pulsewatch.repository.AppUserRepository;
import com.pulsewatch.repository.MonitoringAnalyticsRepository;
import com.pulsewatch.repository.MonitoringAnalyticsSummary;
import com.pulsewatch.repository.MonitoringResultRepository;
import com.pulsewatch.repository.MonitoredApiRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;

@Service
public class MonitoringHistoryService {

    private final AppUserRepository userRepository;
    private final MonitoredApiRepository apiRepository;
    private final MonitoringResultRepository resultRepository;
    private final MonitoringAnalyticsRepository analyticsRepository;

    public MonitoringHistoryService(AppUserRepository userRepository,
                                    MonitoredApiRepository apiRepository,
                                    MonitoringResultRepository resultRepository,
                                    MonitoringAnalyticsRepository analyticsRepository) {
        this.userRepository = userRepository;
        this.apiRepository = apiRepository;
        this.resultRepository = resultRepository;
        this.analyticsRepository = analyticsRepository;
    }

    @Transactional(readOnly = true)
    public MonitoringHistoryResponse history(String email, Long apiId, Instant from, Instant to,
                                             String statusValue, int page, int size) {
        validateRange(from, to);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }
        Long ownerId = findOwnedApi(email, apiId).getOwner().getId();
        CheckStatus status = null;
        if (statusValue != null && !statusValue.isBlank()) {
            try {
                status = CheckStatus.valueOf(statusValue.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Status must be HEALTHY, SLOW, or FAILED.");
            }
        }
        CheckStatus selectedStatus = status;
        Specification<MonitoringResult> filters = (root, query, builder) -> {
            Join<MonitoringResult, MonitoredApi> api = root.join("monitoredApi");
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(api.get("id"), apiId));
            predicates.add(builder.equal(api.get("owner").get("id"), ownerId));
            if (from != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("checkedAt"), from));
            }
            if (to != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("checkedAt"), to));
            }
            if (selectedStatus != null) {
                predicates.add(builder.equal(root.get("status"), selectedStatus));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        Page<MonitoringResult> results = resultRepository.findAll(filters,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "checkedAt")));
        return new MonitoringHistoryResponse(results.getContent().stream().map(this::toResponse).toList(),
                results.getNumber(), results.getSize(), results.getTotalElements(), results.getTotalPages());
    }

    @Transactional(readOnly = true)
    public MonitoringAnalyticsResponse analytics(String email, Long apiId, Instant from, Instant to) {
        validateRange(from, to);
        Long ownerId = findOwnedApi(email, apiId).getOwner().getId();
        MonitoringAnalyticsSummary summary = analyticsRepository.summarize(apiId, ownerId, from, to);
        long total = valueOrZero(summary.totalChecks());
        long successful = valueOrZero(summary.successfulChecks());
        long failed = valueOrZero(summary.failedChecks());
        double uptime = total == 0 ? 0.0 : Math.round((successful * 10000.0) / total) / 100.0;
        return new MonitoringAnalyticsResponse(apiId, from, to, total, successful, failed,
                uptime, summary.averageResponseTimeMs());
    }

    private MonitoredApi findOwnedApi(String email, Long apiId) {
        AppUser owner = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        return apiRepository.findByIdAndOwnerId(apiId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Monitored API not found."));
    }

    private MonitoringResultResponse toResponse(MonitoringResult result) {
        return new MonitoringResultResponse(result.getId(), result.getMonitoredApi().getId(), result.getStatus(),
                result.getHttpStatusCode(), result.getResponseTimeMs(), result.getErrorMessage(), result.getCheckedAt());
    }

    private void validateRange(Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("The 'from' timestamp must be before or equal to 'to'.");
        }
    }

    private long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }
}



