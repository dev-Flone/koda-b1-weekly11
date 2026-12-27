package com.example.HelpDeskManagementSystem.tickethistory.mapper;


import com.example.HelpDeskManagementSystem.tickethistory.dto.TicketHistoryResponse;
import com.example.HelpDeskManagementSystem.tickethistory.entity.TicketHistoryEntity;

import org.springframework.stereotype.Component;

@Component
public class TicketHistoryMapper {

    public TicketHistoryResponse toResponse(TicketHistoryEntity history) {

        return new TicketHistoryResponse(
                history.getId(),
                history.getTicket().getId(),
                history.getTicket().getTicketNumber(),
                history.getAction(),
                history.getActor() != null ? history.getActor().getId() : null,
                history.getActor() != null ? history.getActor().getFullName() : null,
                history.getOldValues(),
                history.getNewValues(),
                history.getDescription(),
                history.getCreatedAt());
    }
}
