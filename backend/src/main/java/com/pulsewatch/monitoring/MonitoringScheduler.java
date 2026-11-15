package com.pulsewatch.monitoring;

import com.pulsewatch.entity.MonitoredApi;
import com.pulsewatch.repository.MonitoredApiRepository;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.core.task.TaskRejectedException;

@Component
public class MonitoringScheduler {

    private static final Logger logger = LoggerFactory.getLogger(MonitoringScheduler.class);

    private final MonitoredApiRepository apiRepository;
    private final MonitoringCoordinator coordinator;
    private final MonitoringService monitoringService;
    private final TaskExecutor taskExecutor;

    public MonitoringScheduler(MonitoredApiRepository apiRepository, MonitoringCoordinator coordinator,
                               MonitoringService monitoringService,
                               @Qualifier("monitoringTaskExecutor") TaskExecutor taskExecutor) {
        this.apiRepository = apiRepository;
        this.coordinator = coordinator;
        this.monitoringService = monitoringService;
        this.taskExecutor = taskExecutor;
    }

    @Scheduled(fixedDelayString = "${pulsewatch.monitoring.poll-interval-millis:1000}")
    public void scheduleDueChecks() {
        for (MonitoredApi api : apiRepository.findDueApis(Instant.now())) {
            Long apiId = api.getId();
            if (!coordinator.tryLock(apiId)) {
                continue;
            }
            try {
                taskExecutor.execute(() -> {
                    try {
                        monitoringService.checkAndRecord(apiId);
                    } catch (RuntimeException exception) {
                        logger.error("Scheduled monitoring check failed for API id {}.", apiId, exception);
                    } finally {
                        coordinator.release(apiId);
                    }
                });
            } catch (TaskRejectedException exception) {
                coordinator.release(apiId);
                logger.warn("Monitoring queue is full; deferring API id {} to a later scheduler pass.", apiId);
            }
        }
    }
}
