package com.example.HelpDeskManagementSystem.Ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.example.HelpDeskManagementSystem.category.CategoryEntity;
import com.example.HelpDeskManagementSystem.category.CategoryRepository;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.supportteam.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.ticket.CreateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.Priority;
import com.example.HelpDeskManagementSystem.ticket.TicketCsvExporter;
import com.example.HelpDeskManagementSystem.ticket.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.TicketMapper;
import com.example.HelpDeskManagementSystem.ticket.TicketPageResponse;
import com.example.HelpDeskManagementSystem.ticket.TicketRepository;
import com.example.HelpDeskManagementSystem.ticket.TicketResponse;
import com.example.HelpDeskManagementSystem.ticket.TicketSearchRequest;
import com.example.HelpDeskManagementSystem.ticket.TicketService;
import com.example.HelpDeskManagementSystem.ticket.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.UpdateTicketRequest;
import com.example.HelpDeskManagementSystem.user.UserEntity;
import com.example.HelpDeskManagementSystem.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TicketCsvExporter csvExporter;
    @Mock
    private TicketMapper mapper;
    @InjectMocks
    private TicketService ticketService;

    private UserEntity requester;
    private SupportTeamEntity supportTeam;
    private CategoryEntity category;
    private TicketEntity ticket;
    private TicketResponse response;

    @BeforeEach
    void setUp() {
        requester = new UserEntity();
        requester.setId(5L);
        requester.setFullName("Alex");
        requester.setEmail("alex@example.com");
        requester.setActive(true);

        supportTeam = new SupportTeamEntity();
        supportTeam.setId(4L);
        supportTeam.setName("IT Support");
        supportTeam.setActive(true);

        category = new CategoryEntity();
        category.setId(1L);
        category.setCode("NETWORK");
        category.setName("Network");
        category.setActive(true);
        category.setSupportTeam(supportTeam);

        ticket = new TicketEntity();
        ticket.setId(10L);
        ticket.setTicketNumber("TKT-12345678");
        ticket.setTitle("Internet down");
        ticket.setDescription("No connection");
        ticket.setRequester(requester);
        ticket.setCategory(category);
        ticket.setSupportTeam(supportTeam);
        ticket.setPriority(Priority.HIGH);
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));

        response = new TicketResponse(10L, "TKT-12345678", "Internet down", "No connection",
                "Alex", "Network", "IT Support", null, Priority.HIGH, TicketStatus.OPEN,
                ticket.getCreatedAt(), null);
    }

    @Test
    void createShouldSaveTicketWithGeneratedNumber() {
        CreateTicketRequest request = new CreateTicketRequest(
                "Internet down", "No connection", 1L, 5L, Priority.HIGH);
        when(userRepository.findById(5L)).thenReturn(Optional.of(requester));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(mapper.toEntity(request, requester, category)).thenReturn(ticket);
        when(ticketRepository.existsByTicketNumber(anyString())).thenReturn(false);
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        when(mapper.toResponse(ticket)).thenReturn(response);

        assertEquals(response, ticketService.createTicket(request));
        assertTrue(ticket.getTicketNumber().matches("TKT-[A-F0-9]{8}"));
        verify(ticketRepository).save(ticket);
    }

    @Test
    void createShouldRejectMissingRequester() {
        CreateTicketRequest request = new CreateTicketRequest(
                "Internet down", "No connection", 1L, 404L, Priority.HIGH);
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> ticketService.createTicket(request));
        verify(ticketRepository, never()).save(ticket);
    }

    @Test
    void findByIdShouldReturnMappedTicket() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(mapper.toResponse(ticket)).thenReturn(response);
        assertEquals(response, ticketService.findById(10L));
    }

    @Test
    void findByIdShouldThrowWhenMissing() {
        when(ticketRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> ticketService.findById(404L));
    }

    @Test
    void updateShouldUpdateAndSaveTicket() {
        UpdateTicketRequest request = new UpdateTicketRequest(
                "Updated", "Updated description", 1L, Priority.CRITICAL, TicketStatus.IN_PROGRESS);
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        when(mapper.toResponse(ticket)).thenReturn(response);

        assertEquals(response, ticketService.updateTicket(10L, request));
        verify(mapper).updateEntity(ticket, request, category);
        verify(ticketRepository).save(ticket);
    }

    @Test
    void searchShouldFilterSortAndPaginate() {
        TicketEntity second = new TicketEntity();
        second.setId(11L);
        second.setTicketNumber("TKT-22222222");
        second.setTitle("Printer issue");
        second.setDescription("Printer offline");
        second.setRequester(requester);
        second.setCategory(category);
        second.setSupportTeam(supportTeam);
        second.setPriority(Priority.LOW);
        second.setStatus(TicketStatus.OPEN);
        second.setCreatedAt(Instant.parse("2026-01-02T00:00:00Z"));

        List<TicketEntity> tickets = List.of(ticket, second);

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.asc("id")));

        when(ticketRepository.findAll(
                any(Specification.class),
                any(Pageable.class))).thenReturn(new PageImpl<>(tickets, pageable, tickets.size()));

        when(mapper.toResponse(any(TicketEntity.class)))
                .thenReturn(response);

        TicketPageResponse result = ticketService.searchTickets(
                new TicketSearchRequest(
                        null, null, null, null, null,
                        null, null, null, null,
                        "createdAt", "DESC", 0, 10));

        assertEquals(2, result.totalElements());
        assertEquals(1, result.totalPages());
        assertEquals(2, result.items().size());
        assertFalse(result.hasNext());
    }

    @Test
    void searchShouldRejectInvalidPaginationAndSortFields() {
        assertThrows(IllegalArgumentException.class, () -> ticketService.searchTickets(
                new TicketSearchRequest(null, null, null, null, null, null, null, null, null, null, null, -1, 10)));
        assertThrows(IllegalArgumentException.class, () -> ticketService.searchTickets(
                new TicketSearchRequest(null, null, null, null, null, null, null, null, null, "unknown", "ASC", 0,
                        10)));
    }

    @Test
    void exportShouldUseFilteredTicketEntities() {
        when(ticketRepository.findAll(
                any(Specification.class),
                any(Sort.class))).thenReturn(List.of(ticket));

        when(csvExporter.export(List.of(ticket)))
                .thenReturn("ID,Ticket Number\n10,TKT-12345678\n");

        String result = ticketService.exportTickets(
                new TicketSearchRequest(
                        null, null, null, null, null,
                        null, null, null, null,
                        null, null, 0, 10));

        assertTrue(result.contains("TKT-12345678"));

        verify(ticketRepository).findAll(
                any(Specification.class),
                any(Sort.class));

        verify(csvExporter).export(List.of(ticket));
    }
}
