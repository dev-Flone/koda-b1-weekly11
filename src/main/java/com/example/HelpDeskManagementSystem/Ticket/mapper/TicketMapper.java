package com.example.HelpDeskManagementSystem.ticket.mapper;


import com.example.HelpDeskManagementSystem.ticket.dto.CreateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketResponse;
import com.example.HelpDeskManagementSystem.ticket.dto.UpdateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;

import org.springframework.stereotype.Component;

import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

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
        ticket.setTicketType(request.ticketType());
        ticket.setPriority(request.priority());
        ticket.setStatus(TicketStatus.OPEN);

        return ticket;
    }

    public TicketResponse toResponse(TicketEntity ticket) {
        return toResponse(ticket, null);
    }

    public TicketResponse toResponse(TicketEntity ticket, ApprovalStatus approvalStatus) {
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
                ticket.getTicketType(),
                ticket.getStatus(),
                ticket.getVersion(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getCategory() != null && ticket.getCategory().isRequiresApproval(),
                approvalStatus);
    }

    public void updateEntity(TicketEntity ticket, UpdateTicketRequest request, CategoryEntity category) {
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setCategory(category);
        ticket.setSupportTeam(category.getSupportTeam());
        ticket.setPriority(request.priority());
    }

}
