package com.example.HelpDeskManagementSystem.ticketcomment.dto;

import java.time.Instant;

public record TicketCommentResponse(

        Long id,
        Long ticketId,
        Long authorId,
        String authorName,
        String content,
        boolean internal,
        Instant createdAt,
        Instant updatedAt) {

}
