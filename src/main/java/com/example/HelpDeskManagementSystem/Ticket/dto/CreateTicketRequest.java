package com.example.HelpDeskManagementSystem.ticket.dto;


import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(

                @NotBlank(message = "Title is required") @Size(max = 120, message = "Maximum characters is 120") String title,

                @NotBlank(message = "Description is required") @Size(max = 2000) String description,

                @NotNull(message = "Category Id is required") @Positive(message = "Category ID must be positive") Long categoryId,

                @NotNull(message = "Ticket type is required") TicketType ticketType,

                @NotNull(message = "Priority is required") Priority priority

) {
}
