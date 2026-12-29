package com.example.HelpDeskManagementSystem.ticket.dto;


import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;
import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;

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
                Instant updatedAt,
                boolean requiresApproval,
                ApprovalStatus approvalStatus

) {

        public TicketResponse(Long id, String ticketNumber, String title, String description,
                        String requesterName, String categoryName, String supportTeamName, String assigneeName,
                        Priority priority, TicketType ticketType, TicketStatus status, Long version,
                        Instant createdAt, Instant updatedAt) {
                this(id, ticketNumber, title, description, requesterName, categoryName, supportTeamName,
                                assigneeName, priority, ticketType, status, version, createdAt, updatedAt,
                                false, null);
        }

}
