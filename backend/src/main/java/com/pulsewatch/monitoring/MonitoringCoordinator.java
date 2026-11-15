package com.pulsewatch.monitoring;

import com.pulsewatch.dto.MonitoringResultResponse;
import com.pulsewatch.exception.ConflictException;
import com.pulsewatch.exception.ResourceNotFoundException;
import com.pulsewatch.repository.AppUserRepository;
import com.pulsewatch.repository.MonitoredApiRepository;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import org.springframework.stereotype.Component;

@Component
public class MonitoringCoordinator {

    private final ConcurrentHashMap<Long, Semaphore> apiLocks = new ConcurrentHashMap<>();
    private final AppUserRepository userRepository;
    private final MonitoredApiRepository apiRepository;
    private final MonitoringService monitoringService;

    public MonitoringCoordinator(AppUserRepository userRepository, MonitoredApiRepository apiRepository,
                                 MonitoringService monitoringService) {
        this.userRepository = userRepository;
        this.apiRepository = apiRepository;
        this.monitoringService = monitoringService;
    }

    public MonitoringResultResponse checkNow(String email, Long apiId) {
        Long ownerId = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."))
                .getId();
        if (apiRepository.findByIdAndOwnerId(apiId, ownerId).isEmpty()) {
            throw new ResourceNotFoundException("Monitored API not found.");
        }
        return withLock(apiId);
    }

    public boolean tryLock(Long apiId) {
        return apiLocks.computeIfAbsent(apiId, ignored -> new Semaphore(1)).tryAcquire();
    }

    public void release(Long apiId) {
        Semaphore lock = apiLocks.get(apiId);
        if (lock != null) {
            lock.release();
        }
    }

    private MonitoringResultResponse withLock(Long apiId) {
        if (!tryLock(apiId)) {
            throw new ConflictException("A check for this API is already running.");
        }
        try {
            return monitoringService.checkAndRecord(apiId);
        } finally {
            release(apiId);
        }
    }
}
