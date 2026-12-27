package com.example.HelpDeskManagementSystem.ticket.dto;

import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;

public record TicketStatusCount(TicketStatus status, Long count) {
}
