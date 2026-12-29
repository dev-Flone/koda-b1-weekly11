package com.example.HelpDeskManagementSystem.ticket.dto;

import java.util.Map;

import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

public record TicketStatusSummary(
        long total,
        Map<TicketStatus, Long> counts,
        long awaitingApproval,
        long pendingApprovals,
        long unassigned) {

    public TicketStatusSummary(long total, Map<TicketStatus, Long> counts) {
        this(total, counts, 0, 0, 0);
    }
}
