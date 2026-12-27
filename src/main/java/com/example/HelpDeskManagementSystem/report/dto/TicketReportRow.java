package com.example.HelpDeskManagementSystem.report.dto;

import java.time.Instant;

import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

public record TicketReportRow(
        Long id,
        String ticketNumber,
        String title,
        String description,
        String requesterName,
        String categoryName,
        String supportTeamName,
        String assigneeName,
        Priority priority,
        TicketStatus status,
        Instant createdAt
) {
}
