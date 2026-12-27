package com.example.HelpDeskManagementSystem.notification.event;

import com.example.HelpDeskManagementSystem.notification.entity.NotificationType;

public record TicketNotificationEvent(
        NotificationType type,
        Long ticketId,
        String ticketNumber,
        String ticketTitle,
        Long actorId,
        Long requesterId,
        Long assigneeId,
        Long supportTeamId
) {}
