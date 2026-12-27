package com.example.HelpDeskManagementSystem.ticketcomment.mapper;


import com.example.HelpDeskManagementSystem.ticketcomment.entity.TicketCommentEntity;

import org.springframework.stereotype.Component;

import com.example.HelpDeskManagementSystem.ticketcomment.dto.TicketCommentResponse;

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
