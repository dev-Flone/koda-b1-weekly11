package com.example.HelpDeskManagementSystem.ticket.dto;

import jakarta.validation.constraints.NotNull;

public record AssignTicketRequest(
        @NotNull Long assigneeId,
        @NotNull @jakarta.validation.constraints.PositiveOrZero Long version) {

}
