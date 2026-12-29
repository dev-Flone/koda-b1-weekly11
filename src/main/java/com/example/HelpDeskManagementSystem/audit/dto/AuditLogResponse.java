package com.example.HelpDeskManagementSystem.audit.dto;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long actorId,
        String actorUsername,
        String actorName,
        String action,
        String entityType,
        String entityId,
        String correlationId,
        Instant createdAt
) {}
