package com.example.HelpDeskManagementSystem.approval;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import com.example.HelpDeskManagementSystem.approval.dto.ApprovalDecisionRequest;
import com.example.HelpDeskManagementSystem.approval.dto.ApprovalResponse;
import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;
import com.example.HelpDeskManagementSystem.approval.event.ApprovalDecidedEvent;
import com.example.HelpDeskManagementSystem.approval.repository.TicketApprovalRepository;
import com.example.HelpDeskManagementSystem.approval.service.ApprovalService;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteammember.entity.SupportTeamMemberEntity;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.tickethistory.service.TicketHistoryService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceTest {

    @Mock
    private TicketApprovalRepository approvalRepository;
    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private SupportTeamMemberRepository memberRepository;
    @Mock
    private TicketService ticketService;
    @Mock
    private TicketHistoryService historyService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private ApprovalService approvalService;

    private UserEntity requester;
    private UserEntity supervisor;
    private SupportTeamEntity team;
    private TicketEntity ticket;
    private TicketApprovalEntity approval;

    @BeforeEach
    void setUp() {
        requester = user(101L, "REQUESTER");
        supervisor = user(102L, "SUPERVISOR");
        team = new SupportTeamEntity();
        team.setId(3L);
        team.setName("IT Support");

        ticket = new TicketEntity();
        ticket.setId(500L);
        ticket.setTicketNumber("TKT-0500");
        ticket.setTitle("VPN access");
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setSupportTeam(team);
        ticket.setRequester(requester);

        approval = new TicketApprovalEntity();
        approval.setId(1L);
        approval.setTicket(ticket);
        approval.setRequestedBy(requester);
        approval.setStatus(ApprovalStatus.PENDING);
        approval.setRequestedAt(Instant.now().minusSeconds(60));
        approval.setVersion(0L);

        lenient().when(ticketService.getCurrentActor()).thenReturn(supervisor);
        lenient().when(approvalRepository.findById(1L)).thenReturn(Optional.of(approval));
        lenient().when(approvalRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(ticketRepository.findByIdForUpdate(500L)).thenReturn(Optional.of(ticket));
        lenient().when(memberRepository.findBySupportTeamIdAndUserIdAndActiveTrue(3L, 102L))
                .thenReturn(Optional.of(membership(supervisor, "SUPERVISOR")));
    }

    @Test
    void approveShouldUpdateStatusHistoryAuditAndPublishEvent() {
        ApprovalResponse response = approvalService.approve(1L, new ApprovalDecisionRequest(0L, null));

        assertEquals(ApprovalStatus.APPROVED, response.status());
        assertEquals(supervisor.getId(), response.decidedById());
        assertEquals(ApprovalStatus.APPROVED, approval.getStatus());
        assertEquals(supervisor.getId(), approval.getDecidedBy().getId());
        assertEquals(TicketStatus.OPEN, ticket.getStatus());

        verify(historyService).record(eq(ticket), eq(supervisor), eq("APPROVAL_APPROVED"), any(), any(), any());
        verify(auditLogService).recordInTransaction(supervisor, "APPROVAL_APPROVED", "TICKET_APPROVAL", "1");
        verify(eventPublisher).publishEvent(any(ApprovalDecidedEvent.class));
    }

    @Test
    void rejectShouldRequireReasonAndPersistIt() {
        assertThrows(IllegalArgumentException.class,
                () -> approvalService.reject(1L, new ApprovalDecisionRequest(0L, "   ")));
        verify(approvalRepository, never()).saveAndFlush(any());

        ApprovalResponse response = approvalService.reject(1L, new ApprovalDecisionRequest(0L, "Not needed"));

        assertEquals(ApprovalStatus.REJECTED, response.status());
        assertEquals("Not needed", response.rejectionReason());
        assertEquals(TicketStatus.OPEN, ticket.getStatus());
        verify(historyService).record(eq(ticket), eq(supervisor), eq("APPROVAL_REJECTED"), any(), any(), any());
        verify(auditLogService).recordInTransaction(supervisor, "APPROVAL_REJECTED", "TICKET_APPROVAL", "1");
        verify(eventPublisher).publishEvent(any(ApprovalDecidedEvent.class));
    }

    @Test
    void duplicateApprovalShouldBeRejected() {
        approval.setStatus(ApprovalStatus.APPROVED);

        assertThrows(BusinessRuleException.class,
                () -> approvalService.approve(1L, new ApprovalDecisionRequest(0L, null)));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void invalidVersionShouldBeRejectedAsConflictCause() {
        assertThrows(BusinessRuleException.class,
                () -> approvalService.approve(1L, new ApprovalDecisionRequest(5L, null)));
        verify(approvalRepository, never()).saveAndFlush(any());
    }

    @Test
    void approvalShouldBeRejectedWhenTicketIsNotOpen() {
        ticket.setStatus(TicketStatus.CANCELLED);

        assertThrows(BusinessRuleException.class,
                () -> approvalService.approve(1L, new ApprovalDecisionRequest(0L, null)));
        verify(approvalRepository, never()).saveAndFlush(any());
    }

    @Test
    void supervisorOutsideTeamShouldBeDenied() {
        when(memberRepository.findBySupportTeamIdAndUserIdAndActiveTrue(3L, 102L))
                .thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class,
                () -> approvalService.approve(1L, new ApprovalDecisionRequest(0L, null)));
    }

    @Test
    void supervisorCannotApproveOwnRequest() {
        approval.setRequestedBy(supervisor);

        assertThrows(AccessDeniedException.class,
                () -> approvalService.approve(1L, new ApprovalDecisionRequest(0L, null)));
        verify(approvalRepository, never()).saveAndFlush(any());
    }

    @Test
    void adminCannotDecideApproval() {
        when(ticketService.getCurrentActor()).thenReturn(user(104L, "ADMIN"));

        assertThrows(AccessDeniedException.class,
                () -> approvalService.approve(1L, new ApprovalDecisionRequest(0L, null)));
    }

    @Test
    void approvalDecisionEventShouldCarryRequesterAndStatus() {
        approvalService.reject(1L, new ApprovalDecisionRequest(0L, "Budget denied"));

        ArgumentCaptor<ApprovalDecidedEvent> captor = ArgumentCaptor.forClass(ApprovalDecidedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(101L, captor.getValue().requesterId());
        assertEquals(ApprovalStatus.REJECTED, captor.getValue().status());
        assertEquals("TKT-0500", captor.getValue().ticketNumber());
    }

    private UserEntity user(Long id, String roleCode) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setUsername("user" + id);
        user.setFullName("User " + id);
        RoleEntity role = new RoleEntity();
        role.setCode(roleCode);
        user.setRoles(new HashSet<>(Set.of(role)));
        return user;
    }

    private SupportTeamMemberEntity membership(UserEntity user, String memberRole) {
        SupportTeamMemberEntity member = new SupportTeamMemberEntity();
        member.setUser(user);
        member.setSupportTeam(team);
        member.setMemberRole(memberRole);
        member.setActive(true);
        return member;
    }
}
