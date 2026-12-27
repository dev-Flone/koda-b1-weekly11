package com.example.HelpDeskManagementSystem.integration.notification;

public record ExternalEmailRequest(
        String idempotencyKey,
        String to,
        String subject,
        String body
) {}
