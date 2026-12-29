package com.example.HelpDeskManagementSystem.Ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;
import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.ticket.dto.CreateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.mapper.TicketMapper;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;
import com.example.HelpDeskManagementSystem.ticket.dto.UpdateTicketRequest;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

class TicketMapperTest {

    private final TicketMapper mapper = new TicketMapper();

    @Test
    void toEntityShouldSetRequesterCategoryAndInitialStatus() {
        CreateTicketRequest request = new CreateTicketRequest(
                "Internet down", "No connection", 1L, TicketType.INCIDENT, Priority.HIGH);
        UserEntity requester = new UserEntity();
        requester.setId(3L);
        CategoryEntity category = new CategoryEntity();
        category.setId(1L);
        SupportTeamEntity team = new SupportTeamEntity();
        team.setId(2L);
        category.setSupportTeam(team);

        TicketEntity result = mapper.toEntity(request, requester, category);

        assertEquals(requester, result.getRequester());
        assertEquals(category, result.getCategory());
        assertEquals(team, result.getSupportTeam());
        assertEquals(TicketStatus.OPEN, result.getStatus());
        assertEquals(TicketType.INCIDENT, result.getTicketType());
    }

    @Test
    void updateEntityShouldUpdateEditableFields() {
        TicketEntity ticket = new TicketEntity();
        CategoryEntity category = new CategoryEntity();
        SupportTeamEntity team = new SupportTeamEntity();
        category.setSupportTeam(team);
        ticket.setStatus(TicketStatus.OPEN);
        UpdateTicketRequest request = new UpdateTicketRequest(
                "Updated", "Updated description", 2L, Priority.CRITICAL, 0L);

        mapper.updateEntity(ticket, request, category);

        assertEquals("Updated", ticket.getTitle());
        assertEquals(category, ticket.getCategory());
        assertEquals(team, ticket.getSupportTeam());
        assertEquals(Priority.CRITICAL, ticket.getPriority());
        assertEquals(TicketStatus.OPEN, ticket.getStatus());
    }

    @Test
    void toResponseShouldIncludeApprovalRequirementAndCurrentStatus() {
        TicketEntity ticket = new TicketEntity();
        CategoryEntity category = new CategoryEntity();
        category.setRequiresApproval(true);
        ticket.setCategory(category);

        var response = mapper.toResponse(ticket, ApprovalStatus.PENDING);

        assertEquals(true, response.requiresApproval());
        assertEquals(ApprovalStatus.PENDING, response.approvalStatus());
    }
}
