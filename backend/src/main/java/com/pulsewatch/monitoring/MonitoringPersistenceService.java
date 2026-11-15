package com.pulsewatch.monitoring;

import com.pulsewatch.dto.MonitoringResultResponse;
import com.pulsewatch.entity.Alert;
import com.pulsewatch.entity.AlertSeverity;
import com.pulsewatch.entity.CheckStatus;
import com.pulsewatch.entity.MonitoredApi;
import com.pulsewatch.entity.MonitoringResult;
import com.pulsewatch.exception.ResourceNotFoundException;
import com.pulsewatch.repository.MonitoredApiRepository;
import com.pulsewatch.repository.MonitoringResultRepository;
import com.pulsewatch.repository.AlertRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MonitoringPersistenceService {

    private final MonitoredApiRepository apiRepository;
    private final MonitoringResultRepository resultRepository;
    private final AlertRepository alertRepository;

    public MonitoringPersistenceService(MonitoredApiRepository apiRepository,
                                        MonitoringResultRepository resultRepository,
                                        AlertRepository alertRepository) {
        this.apiRepository = apiRepository;
        this.resultRepository = resultRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional
    public MonitoringResultResponse record(Long apiId, CheckStatus status, Integer statusCode,
                                           long responseTimeMillis, String errorMessage, Instant checkedAt) {
        MonitoredApi api = apiRepository.findById(apiId)
                .orElseThrow(() -> new ResourceNotFoundException("Monitored API was removed during its check."));
        CheckStatus previousStatus = resultRepository.findFirstByMonitoredApiIdOrderByCheckedAtDesc(apiId)
                .map(MonitoringResult::getStatus)
                .orElse(null);
        MonitoringResult result = new MonitoringResult(status, statusCode, responseTimeMillis,
                errorMessage, api, checkedAt);
        MonitoringResult saved = resultRepository.save(result);
        api.scheduleNextCheck(checkedAt.plusSeconds(api.getMonitoringIntervalSeconds()));
        createTransitionAlert(api, previousStatus, status, statusCode, errorMessage);
        return new MonitoringResultResponse(saved.getId(), apiId, saved.getStatus(), saved.getHttpStatusCode(),
                saved.getResponseTimeMs(), saved.getErrorMessage(), saved.getCheckedAt());
    }

    private void createTransitionAlert(MonitoredApi api, CheckStatus previousStatus,
                                       CheckStatus currentStatus, Integer statusCode, String errorMessage) {
        if (currentStatus == CheckStatus.FAILED && previousStatus != CheckStatus.FAILED) {
            String detail = errorMessage != null ? errorMessage
                    : "Unexpected HTTP status " + statusCode + ".";
            AlertSeverity severity = statusCode != null && statusCode >= 400 && statusCode < 500
                    ? AlertSeverity.WARNING : AlertSeverity.CRITICAL;
            alertRepository.save(new Alert(api.getName() + " failed: " + detail, severity, api));
        } else if (currentStatus != CheckStatus.FAILED && previousStatus == CheckStatus.FAILED) {
            alertRepository.save(new Alert(api.getName() + " recovered; the latest check is "
                    + currentStatus + ".", AlertSeverity.INFO, api));
        }
    }
}
