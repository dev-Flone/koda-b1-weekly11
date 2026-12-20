package com.example.HelpDeskManagementSystem.Ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.example.HelpDeskManagementSystem.category.CategoryEntity;
import com.example.HelpDeskManagementSystem.supportteam.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.ticket.CreateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.Priority;
import com.example.HelpDeskManagementSystem.ticket.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.TicketMapper;
import com.example.HelpDeskManagementSystem.ticket.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.UpdateTicketRequest;
import com.example.HelpDeskManagementSystem.user.UserEntity;

class TicketMapperTest {

    private final TicketMapper mapper = new TicketMapper();

    @Test
    void toEntityShouldSetRequesterCategoryAndInitialStatus() {
        CreateTicketRequest request = new CreateTicketRequest("Internet down", "No connection", 1L, 3L, Priority.HIGH);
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
    }

    @Test
    void updateEntityShouldUpdateEditableFields() {
        TicketEntity ticket = new TicketEntity();
        CategoryEntity category = new CategoryEntity();
        SupportTeamEntity team = new SupportTeamEntity();
        category.setSupportTeam(team);
        UpdateTicketRequest request = new UpdateTicketRequest(
                "Updated", "Updated description", 2L, Priority.CRITICAL, TicketStatus.IN_PROGRESS);

        mapper.updateEntity(ticket, request, category);

        assertEquals("Updated", ticket.getTitle());
        assertEquals(category, ticket.getCategory());
        assertEquals(team, ticket.getSupportTeam());
        assertEquals(Priority.CRITICAL, ticket.getPriority());
        assertEquals(TicketStatus.IN_PROGRESS, ticket.getStatus());
    }
}
