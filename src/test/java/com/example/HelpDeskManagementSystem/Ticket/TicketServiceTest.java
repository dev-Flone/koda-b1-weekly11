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
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.lenient;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.HelpDeskManagementSystem.approval.repository.TicketApprovalRepository;
import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;
import com.example.HelpDeskManagementSystem.approval.event.ApprovalRequestedEvent;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;
import com.example.HelpDeskManagementSystem.category.repository.CategoryRepository;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.ticket.dto.CreateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.entity.Priority;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.mapper.TicketMapper;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketPageResponse;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketResponse;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusCount;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusSummary;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketType;
import com.example.HelpDeskManagementSystem.ticket.dto.UpdateTicketRequest;
import com.example.HelpDeskManagementSystem.tickethistory.service.TicketHistoryService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SupportTeamMemberRepository memberRepository;
    @Mock
    private TicketHistoryService historyService;
    @Mock
    private TicketMapper mapper;
    @Mock
    private TicketApprovalRepository approvalRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private CurrentUserService currentUserService;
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
        RoleEntity requesterRole = new RoleEntity();
        requesterRole.setCode("REQUESTER");
        requester.setRoles(new HashSet<>(Set.of(requesterRole)));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("requester", null, List.of()));
        lenient().when(userRepository.findByUsername("requester")).thenReturn(Optional.of(requester));
        lenient().when(currentUserService.getCurrentActor()).thenReturn(requester);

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
        ticket.setTicketType(TicketType.INCIDENT);
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setVersion(0L);
        ticket.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));

        response = new TicketResponse(10L, "TKT-12345678", "Internet down", "No connection",
                "Alex", "Network", "IT Support", null, Priority.HIGH, TicketType.INCIDENT, TicketStatus.OPEN,
                0L, ticket.getCreatedAt(), null);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createShouldSaveTicketWithGeneratedNumber() {
        CreateTicketRequest request = new CreateTicketRequest(
                "Internet down", "No connection", 1L, TicketType.INCIDENT, Priority.HIGH);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(mapper.toEntity(request, requester, category)).thenReturn(ticket);
        when(ticketRepository.existsByTicketNumber(anyString())).thenReturn(false);
        when(ticketRepository.saveAndFlush(ticket)).thenReturn(ticket);
        when(mapper.toResponse(ticket)).thenReturn(response);

        assertEquals(response, ticketService.createTicket(request));
        assertTrue(ticket.getTicketNumber().matches("TKT-[A-F0-9]{8}"));
        verify(ticketRepository).saveAndFlush(ticket);
        verify(historyService).record(any(), any(), anyString(), any(), any(), anyString());
    }

    @Test
    void createShouldReturnPendingApprovalStatusWhenCategoryRequiresApproval() {
        category.setRequiresApproval(true);
        CreateTicketRequest request = new CreateTicketRequest(
                "Internet down", "No connection", 1L, TicketType.INCIDENT, Priority.HIGH);
        TicketApprovalEntity approval = new TicketApprovalEntity();
        approval.setId(22L);
        approval.setTicket(ticket);
        approval.setRequestedBy(requester);
        approval.setStatus(ApprovalStatus.PENDING);

        TicketResponse approvalResponse = new TicketResponse(
                response.id(), response.ticketNumber(), response.title(), response.description(),
                response.requesterName(), response.categoryName(), response.supportTeamName(), response.assigneeName(),
                response.priority(), response.ticketType(), response.status(), response.version(),
                response.createdAt(), response.updatedAt(), true, ApprovalStatus.PENDING);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(mapper.toEntity(request, requester, category)).thenReturn(ticket);
        when(ticketRepository.existsByTicketNumber(anyString())).thenReturn(false);
        when(ticketRepository.saveAndFlush(ticket)).thenReturn(ticket);
        when(approvalRepository.saveAndFlush(any(TicketApprovalEntity.class))).thenReturn(approval);
        when(approvalRepository.findByTicketIdIn(List.of(ticket.getId()))).thenReturn(List.of(approval));
        when(mapper.toResponse(ticket, ApprovalStatus.PENDING)).thenReturn(approvalResponse);

        TicketResponse created = ticketService.createTicket(request);

        assertEquals(true, created.requiresApproval());
        assertEquals(ApprovalStatus.PENDING, created.approvalStatus());
        verify(eventPublisher).publishEvent(any(ApprovalRequestedEvent.class));
    }

    @Test
    void createUsesAuthenticatedRequesterInsteadOfClientIdentity() {
        CreateTicketRequest request = new CreateTicketRequest(
                "Internet down", "No connection", 1L, TicketType.INCIDENT, Priority.HIGH);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(ticketRepository.existsByTicketNumber(anyString())).thenReturn(false);
        when(ticketRepository.saveAndFlush(any(TicketEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toEntity(request, requester, category)).thenReturn(ticket);
        when(mapper.toResponse(ticket)).thenReturn(response);

        ticketService.createTicket(request);

        assertEquals(requester, ticket.getRequester());
        verify(userRepository, never()).findById(any());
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
    void findByIdShouldRejectAnotherRequestersTicket() {
        UserEntity otherRequester = new UserEntity();
        otherRequester.setId(6L);
        ticket.setRequester(otherRequester);
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));

        assertThrows(AccessDeniedException.class, () -> ticketService.findById(10L));
        verify(mapper, never()).toResponse(any(TicketEntity.class));
    }

    @Test
    void updateShouldUpdateAndSaveTicket() {
        UpdateTicketRequest request = new UpdateTicketRequest(
                "Updated", "Updated description", 1L, Priority.CRITICAL, 0L);
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(ticketRepository.saveAndFlush(ticket)).thenReturn(ticket);
        when(mapper.toResponse(ticket)).thenReturn(response);

        assertEquals(response, ticketService.updateTicket(10L, request));
        verify(mapper).updateEntity(ticket, request, category);
        verify(ticketRepository).saveAndFlush(ticket);
    }

    @Test
    void updateShouldRejectStaleVersionBeforeLoadingCategory() {
        UpdateTicketRequest request = new UpdateTicketRequest(
                "Updated", "Updated description", 1L, Priority.CRITICAL, 1L);
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));

        assertThrows(BusinessRuleException.class, () -> ticketService.updateTicket(10L, request));

        verify(categoryRepository, never()).findById(any());
        verify(ticketRepository, never()).saveAndFlush(any(TicketEntity.class));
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
    void summarizeTicketsShouldReturnAllStatusesWithinRequesterScope() {
        when(ticketRepository.summarizeByRequesterId(requester.getId()))
                .thenReturn(List.of(new TicketStatusCount(TicketStatus.OPEN, 2L)));
        when(approvalRepository.countByTicket_Requester_IdAndStatus(requester.getId(),
                com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus.PENDING)).thenReturn(1L);

        TicketStatusSummary summary = ticketService.summarizeTickets();

        assertEquals(2L, summary.total());
        assertEquals(2L, summary.counts().get(TicketStatus.OPEN));
        assertEquals(0L, summary.counts().get(TicketStatus.CLOSED));
        assertEquals(1L, summary.awaitingApproval());
        verify(ticketRepository).summarizeByRequesterId(requester.getId());
        verify(ticketRepository, never()).summarizeByStatus();
    }

}
