package com.example.HelpDeskManagementSystem.ticket.dto;


import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;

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
