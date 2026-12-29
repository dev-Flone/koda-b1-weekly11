package com.example.HelpDeskManagementSystem.notification.dto;

import java.time.Instant;

import com.example.HelpDeskManagementSystem.notification.entity.NotificationType;

public record NotificationResponse(
        Long id,
        Long ticketId,
        String ticketNumber,
        NotificationType type,
        String title,
        String message,
        boolean read,
        Instant readAt,
        Instant createdAt
) {}
