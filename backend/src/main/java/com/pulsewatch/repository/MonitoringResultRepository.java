package com.pulsewatch.repository;

import com.pulsewatch.entity.MonitoringResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MonitoringResultRepository extends JpaRepository<MonitoringResult, Long>,
        JpaSpecificationExecutor<MonitoringResult> {
    java.util.Optional<MonitoringResult> findFirstByMonitoredApiIdOrderByCheckedAtDesc(Long monitoredApiId);
    java.util.Optional<MonitoringResult> findByIdAndMonitoredApiIdAndMonitoredApiOwnerId(
            Long id, Long monitoredApiId, Long ownerId);
}
