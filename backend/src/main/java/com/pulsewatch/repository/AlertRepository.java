package com.pulsewatch.repository;

import com.pulsewatch.entity.Alert;
import jakarta.transaction.Transactional;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    Page<Alert> findAllByMonitoredApiOwnerIdOrderByCreatedAtDesc(Long ownerId, Pageable pageable);
    Page<Alert> findAllByMonitoredApiOwnerIdAndReadFalseOrderByCreatedAtDesc(Long ownerId, Pageable pageable);
    Optional<Alert> findByIdAndMonitoredApiOwnerId(Long id, Long ownerId);
    long countByMonitoredApiOwnerIdAndReadFalse(Long ownerId);

    @Modifying
    @Transactional
    @Query("update Alert alert set alert.read = true where alert.monitoredApi.owner.id = :ownerId and alert.read = false")
    int markAllRead(@Param("ownerId") Long ownerId);
}
