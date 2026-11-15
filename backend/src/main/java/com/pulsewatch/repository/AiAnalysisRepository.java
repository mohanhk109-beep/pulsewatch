package com.pulsewatch.repository;

import com.pulsewatch.entity.AiAnalysis;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiAnalysisRepository extends JpaRepository<AiAnalysis, Long> {
    Optional<AiAnalysis> findByMonitoringResultId(Long monitoringResultId);
}
