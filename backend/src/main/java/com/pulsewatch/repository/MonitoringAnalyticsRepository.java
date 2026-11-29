package com.pulsewatch.repository;

import com.pulsewatch.entity.AppUser;
import com.pulsewatch.entity.CheckStatus;
import com.pulsewatch.entity.MonitoredApi;
import com.pulsewatch.entity.MonitoringResult;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class MonitoringAnalyticsRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public MonitoringAnalyticsSummary summarize(Long apiId, Long ownerId, Instant from, Instant to) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Tuple> query = builder.createTupleQuery();
        Root<MonitoringResult> result = query.from(MonitoringResult.class);
        Join<MonitoringResult, MonitoredApi> api = result.join("monitoredApi");
        Join<MonitoredApi, AppUser> owner = api.join("owner");

        List<Predicate> filters = new ArrayList<>();
        filters.add(builder.equal(api.get("id"), apiId));
        filters.add(builder.equal(owner.get("id"), ownerId));
        if (from != null) {
            filters.add(builder.greaterThanOrEqualTo(result.get("checkedAt"), from));
        }
        if (to != null) {
            filters.add(builder.lessThanOrEqualTo(result.get("checkedAt"), to));
        }

        Expression<Long> successful = builder.<Long>selectCase()
                .when(builder.or(builder.equal(result.get("status"), CheckStatus.HEALTHY),
                        builder.equal(result.get("status"), CheckStatus.SLOW)), 1L)
                .otherwise(0L);
        Expression<Long> failed = builder.<Long>selectCase()
                .when(builder.equal(result.get("status"), CheckStatus.FAILED), 1L)
                .otherwise(0L);

        query.multiselect(
                builder.count(result).alias("totalChecks"),
                builder.coalesce(builder.sum(successful), 0L).alias("successfulChecks"),
                builder.coalesce(builder.sum(failed), 0L).alias("failedChecks"),
                builder.avg(result.<Long>get("responseTimeMs")).alias("averageResponseTimeMs"))
                .where(filters.toArray(Predicate[]::new));

        Tuple summary = entityManager.createQuery(query).getSingleResult();
        return new MonitoringAnalyticsSummary(summary.get("totalChecks", Long.class),
                summary.get("successfulChecks", Long.class), summary.get("failedChecks", Long.class),
                summary.get("averageResponseTimeMs", Double.class));
    }
}
/*
SELECT
    COUNT(*) AS total_checks,
    SUM(successful_expression) AS successful_checks,
    SUM(failed_expression) AS failed_checks,
    AVG(response_time_ms) AS average_response_time
FROM monitoring_results
JOIN monitored_apis ...
JOIN app_users ...
WHERE monitored_api_id = 5
AND owner_id = 10
AND checked_at >= :from
AND checked_at <= :to;
*/
