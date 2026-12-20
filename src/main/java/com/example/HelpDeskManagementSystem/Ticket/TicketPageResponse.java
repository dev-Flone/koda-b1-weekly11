package com.example.HelpDeskManagementSystem.ticket;

import java.util.List;

public record TicketPageResponse(

                List<TicketResponse> items,
                int page,
                int size,
                long totalElements,
                int totalPages,
                boolean hasNext,
                boolean hasPrevious) {

}
