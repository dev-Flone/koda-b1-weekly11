package com.example.HelpDeskManagementSystem.integration.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.external-email")
public record ExternalEmailProperties(
        String baseUrl,
        String apiKey,
        int connectTimeoutMs,
        int readTimeoutMs,
        int maxAttempts,
        long retryDelayMs
) {
    public int effectiveConnectTimeoutMs() {
        return connectTimeoutMs > 0 ? connectTimeoutMs : 2000;
    }

    public int effectiveReadTimeoutMs() {
        return readTimeoutMs > 0 ? readTimeoutMs : 3000;
    }

    public int effectiveMaxAttempts() {
        return maxAttempts > 0 ? maxAttempts : 3;
    }

    public long effectiveRetryDelayMs() {
        return Math.max(retryDelayMs, 0);
    }
}
