package com.example.HelpDeskManagementSystem.ticketcomment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTicketCommentRequest(

        @NotBlank(message = "Comment content is require") @Size(max = 10000, message = "Comment cannot exceed 1000 characters") String content,

        boolean internal) {

}
