package com.example.HelpDeskManagementSystem.ticket;

import java.time.Instant;

public record TicketSearchRequest(

        String search,
        Long categoryId,
        TicketType ticketType,
        Priority priority,
        TicketStatus status,
        Long supportTeamId,
        Long assigneeId,
        Instant createdFrom,
        Instant createdTo,
        String sortBy,
        String direction,
        Integer page,
        Integer size

) {

}
