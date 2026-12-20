package com.example.HelpDeskManagementSystem.ticket;

import java.time.Instant;

public record TicketResponse(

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
                Instant createdAt,
                Instant updatedAt

) {

}
