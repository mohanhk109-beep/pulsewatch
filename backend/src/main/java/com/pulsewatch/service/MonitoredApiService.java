package com.pulsewatch.service;

import com.pulsewatch.dto.MonitoredApiRequest;
import com.pulsewatch.dto.MonitoredApiResponse;
import com.pulsewatch.entity.AppUser;
import com.pulsewatch.entity.MonitoredApi;
import com.pulsewatch.exception.ResourceNotFoundException;
import com.pulsewatch.repository.AppUserRepository;
import com.pulsewatch.repository.MonitoredApiRepository;
import java.net.URI;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MonitoredApiService {

    private final MonitoredApiRepository apiRepository;
    private final AppUserRepository userRepository;

    public MonitoredApiService(MonitoredApiRepository apiRepository, AppUserRepository userRepository) {
        this.apiRepository = apiRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public MonitoredApiResponse create(String email, MonitoredApiRequest request) {
        AppUser owner = findUser(email);
        validateUrl(request.url());
        validateMethodConfirmation(request);
        MonitoredApi api = new MonitoredApi(
                request.name().trim(), request.url().trim(), request.httpMethod(),
                request.monitoringIntervalSeconds(), request.timeoutMillis(),
                request.expectedStatusCode(), owner);
        api.updateConfiguration(request.name().trim(), request.url().trim(), request.httpMethod(),
                request.monitoringIntervalSeconds(), request.timeoutMillis(), request.expectedStatusCode(),
                request.enabled(), request.requestBody(), request.contentType(),
                request.confirmWriteMethodMonitoring());
        return toResponse(apiRepository.save(api));
    }

    @Transactional(readOnly = true)
    public List<MonitoredApiResponse> list(String email) {
        Long ownerId = findUser(email).getId();
        return apiRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MonitoredApiResponse get(String email, Long apiId) {
        return toResponse(findOwnedApi(email, apiId));
    }

    @Transactional
    public MonitoredApiResponse update(String email, Long apiId, MonitoredApiRequest request) {
        MonitoredApi api = findOwnedApi(email, apiId);
        validateUrl(request.url());
        validateMethodConfirmation(request);
        api.updateConfiguration(request.name().trim(), request.url().trim(), request.httpMethod(),
                request.monitoringIntervalSeconds(), request.timeoutMillis(), request.expectedStatusCode(),
                request.enabled(), request.requestBody(), request.contentType(),
                request.confirmWriteMethodMonitoring());
        return toResponse(api);
    }

    @Transactional
    public void delete(String email, Long apiId) {
        apiRepository.delete(findOwnedApi(email, apiId));
    }

    private AppUser findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }

    private MonitoredApi findOwnedApi(String email, Long apiId) {
        Long ownerId = findUser(email).getId();
        return apiRepository.findByIdAndOwnerId(apiId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Monitored API not found."));
    }

    private void validateUrl(String value) {
        try {
            URI uri = URI.create(value.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (!uri.isAbsolute() || host == null || uri.getUserInfo() != null
                    || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException("URL must be an absolute HTTP or HTTPS URL.");
            }
            String normalizedHost = host.toLowerCase(java.util.Locale.ROOT);
            if (normalizedHost.equals("localhost") || normalizedHost.endsWith(".localhost")
                    || normalizedHost.endsWith(".local") || normalizedHost.endsWith(".internal")) {
                throw new IllegalArgumentException("Local and internal network targets are not allowed.");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Enter a valid absolute HTTP or HTTPS URL.");
        }
    }

    private void validateMethodConfirmation(MonitoredApiRequest request) {
        if (request.httpMethod() != com.pulsewatch.entity.HttpMethod.GET
                && !request.confirmWriteMethodMonitoring()) {
            throw new IllegalArgumentException(
                    "Monitoring POST, PUT, PATCH, or DELETE requires explicit confirmation that this is a safe test endpoint.");
        }
    }

    private MonitoredApiResponse toResponse(MonitoredApi api) {
        return new MonitoredApiResponse(api.getId(), api.getName(), api.getUrl(), api.getHttpMethod(),
                api.getMonitoringIntervalSeconds(), api.getTimeoutMillis(), api.getExpectedStatusCode(),
                api.isEnabled(), api.isWriteMethodMonitoringConfirmed(), api.getRequestBody(),
                api.getContentType(), api.getCreatedAt());
    }
}
