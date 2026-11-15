package com.pulsewatch.repository;

import com.pulsewatch.entity.MonitoredApi;
import java.util.List;
import java.util.Optional;
import java.time.Instant;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitoredApiRepository extends JpaRepository<MonitoredApi, Long> {
    List<MonitoredApi> findAllByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    Optional<MonitoredApi> findByIdAndOwnerId(Long id, Long ownerId);
    @Query("select api from MonitoredApi api where api.enabled = true "
            + "and (api.nextCheckAt is null or api.nextCheckAt <= :now) "
            + "order by api.nextCheckAt asc")
    List<MonitoredApi> findDueApis(@Param("now") Instant now);
}
