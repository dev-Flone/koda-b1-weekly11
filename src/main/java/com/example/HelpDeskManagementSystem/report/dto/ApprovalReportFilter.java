package com.example.HelpDeskManagementSystem.report.dto;

import java.time.Instant;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

public record ApprovalReportFilter(
        ApprovalStatus status,
        Long supportTeamId,
        Long categoryId,
        Priority priority,
        TicketStatus ticketStatus,
        Instant requestedFrom,
        Instant requestedTo,
        String search
) {
}
