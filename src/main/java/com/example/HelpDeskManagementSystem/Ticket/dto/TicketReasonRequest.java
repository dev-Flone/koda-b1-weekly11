package com.example.HelpDeskManagementSystem.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TicketReasonRequest(

                @NotBlank @Size(max = 2000) String reason) {

}
