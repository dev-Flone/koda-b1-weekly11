package com.example.HelpDeskManagementSystem.ticket;

import org.springframework.stereotype.Component;

import com.example.HelpDeskManagementSystem.ticket.dto.TicketCommentResponse;

@Component
public class TicketCommentMapper {

    public TicketCommentResponse toResponse(TicketCommentEntity comment) {

        return new TicketCommentResponse(
                comment.getId(),
                comment.getTicket().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getFullName(),
                comment.getContent(),
                comment.isInternal(),
                comment.getCreatedAt(),
                comment.getUpdatedAt());
    }
}
