package com.example.HelpDeskManagementSystem.ticket.dto;

import java.util.Map;

import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

public record TicketStatusSummary(long total, Map<TicketStatus, Long> counts) {
}
