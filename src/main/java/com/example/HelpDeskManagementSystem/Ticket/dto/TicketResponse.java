package com.example.HelpDeskManagementSystem.ticket.dto;


import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;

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
                TicketType ticketType,
                TicketStatus status,
                Long version,
                Instant createdAt,
                Instant updatedAt

) {

}
