package com.pulsewatch.monitoring;

import com.pulsewatch.dto.MonitoringResultResponse;
import com.pulsewatch.entity.CheckStatus;
import com.pulsewatch.entity.MonitoredApi;
import com.pulsewatch.repository.MonitoredApiRepository;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MonitoringService {

    private final MonitoredApiRepository apiRepository;
    private final MonitoringPersistenceService persistenceService;
    private final TargetUrlValidator targetUrlValidator;
    private final long slowThresholdMillis;

    public MonitoringService(MonitoredApiRepository apiRepository,
                             MonitoringPersistenceService persistenceService,
                             TargetUrlValidator targetUrlValidator,
                             @Value("${pulsewatch.monitoring.slow-threshold-millis:2000}") long slowThresholdMillis) {
        this.apiRepository = apiRepository;
        this.persistenceService = persistenceService;
        this.targetUrlValidator = targetUrlValidator;
        this.slowThresholdMillis = slowThresholdMillis;
    }

    public MonitoringResultResponse checkAndRecord(Long apiId) {
        MonitoredApi api = apiRepository.findById(apiId)
                .orElseThrow(() -> new IllegalArgumentException("Monitored API not found."));
        long startedNanos = System.nanoTime();
        Integer statusCode = null;
        String errorMessage = null;
        CheckStatus status;

        try {
            URI target = targetUrlValidator.validateAndResolve(api.getUrl());
            Duration timeout = Duration.ofMillis(api.getTimeoutMillis());
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(timeout)
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(target).timeout(timeout);
            String body = api.getRequestBody();
            if (body != null && !body.isBlank() && api.getHttpMethod() == com.pulsewatch.entity.HttpMethod.GET) {
                throw new IllegalArgumentException("GET checks cannot include a request body.");
            }
            if (api.getContentType() != null && !api.getContentType().isBlank()) {
                requestBuilder.header("Content-Type", api.getContentType());
            }
            HttpRequest.BodyPublisher publisher = body == null || body.isBlank()
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body);
            HttpRequest request = requestBuilder.method(api.getHttpMethod().name(), publisher).build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            statusCode = response.statusCode();
            long responseTimeMillis = Duration.ofNanos(System.nanoTime() - startedNanos).toMillis();
            if (statusCode != api.getExpectedStatusCode()) {
                status = CheckStatus.FAILED;
                errorMessage = "Expected HTTP " + api.getExpectedStatusCode() + " but received HTTP " + statusCode + ".";
            } else if (responseTimeMillis > slowThresholdMillis) {
                status = CheckStatus.SLOW;
            } else {
                status = CheckStatus.HEALTHY;
            }
            return persist(apiId, status, statusCode, responseTimeMillis, errorMessage, Instant.now());
        } catch (HttpTimeoutException exception) {
            errorMessage = "Request timed out after " + api.getTimeoutMillis() + " ms.";
        } catch (IOException exception) {
            errorMessage = safeMessage(exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            errorMessage = "Monitoring request was interrupted.";
        } catch (RuntimeException exception) {
            errorMessage = safeMessage(exception);
        }

        long responseTimeMillis = Duration.ofNanos(System.nanoTime() - startedNanos).toMillis();
        return persist(apiId, CheckStatus.FAILED, statusCode, responseTimeMillis, errorMessage, Instant.now());
    }

    private MonitoringResultResponse persist(Long apiId, CheckStatus status, Integer statusCode,
                                             long responseTimeMillis, String errorMessage, Instant checkedAt) {
        return persistenceService.record(apiId, status, statusCode, responseTimeMillis, errorMessage, checkedAt);
    }

    private String safeMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }
        return message.length() > 1000 ? message.substring(0, 1000) : message;
    }
}
