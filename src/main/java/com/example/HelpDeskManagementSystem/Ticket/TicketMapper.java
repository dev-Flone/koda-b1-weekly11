package com.example.HelpDeskManagementSystem.ticket;

import org.springframework.stereotype.Component;

import com.example.HelpDeskManagementSystem.category.CategoryEntity;
import com.example.HelpDeskManagementSystem.user.UserEntity;

@Component
public class TicketMapper {

    public TicketEntity toEntity(
            CreateTicketRequest request,
            UserEntity requester,
            CategoryEntity category) {
        TicketEntity ticket = new TicketEntity();

        ticket.setRequester(requester);
        ticket.setCategory(category);
        ticket.setSupportTeam(category.getSupportTeam());
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setPriority(request.priority());
        ticket.setStatus(TicketStatus.OPEN);

        return ticket;
    }

    public TicketResponse toResponse(TicketEntity ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTicketNumber(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getRequester() == null ? null : ticket.getRequester().getFullName(),
                ticket.getCategory() == null ? null : ticket.getCategory().getName(),
                ticket.getSupportTeam() == null ? null : ticket.getSupportTeam().getName(),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getFullName(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }

    public void updateEntity(TicketEntity ticket, UpdateTicketRequest request, CategoryEntity category) {
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setCategory(category);
        ticket.setSupportTeam(category.getSupportTeam());
        ticket.setPriority(request.priority());
        ticket.setStatus(request.status());
    }

}
