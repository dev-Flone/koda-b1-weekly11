package com.example.HelpDeskManagementSystem.integration.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

public class ExternalEmailClient {

    private static final Logger log = LoggerFactory.getLogger(ExternalEmailClient.class);

    private final RestClient restClient;
    private final ExternalEmailProperties properties;

    public ExternalEmailClient(RestClient restClient, ExternalEmailProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public boolean send(ExternalEmailRequest request) {
        if (properties.baseUrl() == null || properties.baseUrl().isBlank()) {
            log.warn("External email provider is not configured; skipping delivery for idempotencyKey={}",
                    request.idempotencyKey());
            return false;
        }

        int maxAttempts = properties.effectiveMaxAttempts();
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                ExternalEmailResponse response = restClient.post()
                        .uri("/emails")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-API-Key", properties.apiKey() == null ? "" : properties.apiKey())
                        .header("Idempotency-Key", request.idempotencyKey())
                        .body(request)
                        .retrieve()
                        .body(ExternalEmailResponse.class);
                log.info("External email accepted for idempotencyKey={} status={}", request.idempotencyKey(),
                        response != null ? response.status() : "unknown");
                return true;
            } catch (RestClientResponseException ex) {
                HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
                boolean retryable = status == HttpStatus.SERVICE_UNAVAILABLE
                        || status == HttpStatus.BAD_GATEWAY
                        || status == HttpStatus.GATEWAY_TIMEOUT
                        || status == HttpStatus.TOO_MANY_REQUESTS;
                log.warn("External email HTTP error (attempt {}/{}) for idempotencyKey={}: status={}",
                        attempt, maxAttempts, request.idempotencyKey(), ex.getStatusCode().value());
                if (!retryable || !retryWithBackoff(attempt, maxAttempts)) {
                    return false;
                }
            } catch (RestClientException ex) {
                // Transport-level failures such as connect/read timeouts or connection resets.
                log.warn("External email transport failure (attempt {}/{}) for idempotencyKey={}: {}",
                        attempt, maxAttempts, request.idempotencyKey(), ex.getClass().getSimpleName());
                if (!retryWithBackoff(attempt, maxAttempts)) {
                    return false;
                }
            } catch (RuntimeException ex) {
                log.warn("External email unexpected failure for idempotencyKey={}: {}",
                        request.idempotencyKey(), ex.getClass().getSimpleName());
                return false;
            }
        }
        return false;
    }

    private boolean retryWithBackoff(int attempt, int maxAttempts) {
        if (attempt >= maxAttempts) {
            return false;
        }
        long delayMs = properties.effectiveRetryDelayMs() * attempt;
        if (delayMs > 0) {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return true;
    }
}
