package com.example.HelpDeskManagementSystem.ticket;

import java.time.Instant;
import java.util.Map;

public record TicketHistoryResponse(

        Long id,
        Long ticketId,
        String ticketNumber,
        Long actorId,
        String actorName,
        Map<String, Object> oldValues,
        Map<String, Object> newValues,
        String description,
        Instant createdAt) {

}
