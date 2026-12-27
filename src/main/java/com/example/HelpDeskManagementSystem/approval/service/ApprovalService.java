package com.example.HelpDeskManagementSystem.approval.service;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.approval.dto.ApprovalDecisionRequest;
import com.example.HelpDeskManagementSystem.approval.dto.ApprovalResponse;
import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;
import com.example.HelpDeskManagementSystem.approval.entity.TicketApprovalEntity;
import com.example.HelpDeskManagementSystem.approval.event.ApprovalDecidedEvent;
import com.example.HelpDeskManagementSystem.approval.repository.TicketApprovalRepository;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.supportteammember.entity.SupportTeamMemberEntity;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.tickethistory.service.TicketHistoryService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ApprovalService {

    private final TicketApprovalRepository approvalRepository;
    private final TicketRepository ticketRepository;
    private final SupportTeamMemberRepository memberRepository;
    private final TicketService ticketService;
    private final TicketHistoryService historyService;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    public ApprovalResponse findById(Long id) {
        UserEntity actor = ticketService.getCurrentActor();
        TicketApprovalEntity approval = approvalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval not found with ID: " + id));
        requireApprovalScope(actor, approval);
        return toResponse(approval);
    }

    public ApprovalResponse findByTicketId(Long ticketId) {
        UserEntity actor = ticketService.getCurrentActor();
        TicketApprovalEntity approval = approvalRepository.findByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval not found for ticket ID: " + ticketId));
        requireApprovalScope(actor, approval);
        return toResponse(approval);
    }

    public Page<ApprovalResponse> search(ApprovalStatus status, int page, int size) {
        UserEntity actor = ticketService.getCurrentActor();
        if (hasRole(actor, "ADMIN")) {
            Pageable pageable = buildPageable(page, size);
            return status == null
                    ? approvalRepository.findAll(pageable).map(this::toResponse)
                    : approvalRepository.findByStatus(status, pageable).map(this::toResponse);
        }
        requireRole(actor, "SUPERVISOR");
        List<Long> teamIds = supervisorTeamIds(actor);
        Pageable pageable = buildPageable(page, size);
        return status == null
                ? approvalRepository.findByTicketSupportTeamIdIn(teamIds, pageable).map(this::toResponse)
                : approvalRepository.findByTicketSupportTeamIdInAndStatus(teamIds, status, pageable).map(this::toResponse);
    }

    @Transactional
    public ApprovalResponse approve(Long id, ApprovalDecisionRequest request) {
        return decide(id, ApprovalStatus.APPROVED, request, null);
    }

    @Transactional
    public ApprovalResponse reject(Long id, ApprovalDecisionRequest request) {
        if (request == null || request.rejectionReason() == null || request.rejectionReason().isBlank()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }
        return decide(id, ApprovalStatus.REJECTED, request, request.rejectionReason().trim());
    }

    private ApprovalResponse decide(Long id, ApprovalStatus decision, ApprovalDecisionRequest request, String rejectionReason) {
        if (request == null || request.version() == null) {
            throw new IllegalArgumentException("Version is required");
        }
        UserEntity actor = ticketService.getCurrentActor();
        requireRole(actor, "SUPERVISOR");

        TicketApprovalEntity approval = approvalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval not found with ID: " + id));

        requireApprovalScope(actor, approval);
        if (!approval.getStatus().equals(ApprovalStatus.PENDING)) {
            throw new BusinessRuleException("Approval has already been decided");
        }
        // Lock the ticket row so an approval decision cannot race with ticket cancellation.
        TicketEntity lockedTicket = ticketRepository.findByIdForUpdate(approval.getTicket().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        if (lockedTicket.getStatus() != TicketStatus.OPEN) {
            throw new BusinessRuleException("Approval can only be decided while the ticket is OPEN");
        }
        if (approval.getRequestedBy().getId().equals(actor.getId()) && decision == ApprovalStatus.APPROVED) {
            throw new AccessDeniedException("Supervisor cannot approve their own request");
        }
        if (!approval.getVersion().equals(request.version())) {
            throw new BusinessRuleException("Approval was modified by another user; reload it and retry");
        }

        approval.setStatus(decision);
        approval.setDecidedBy(actor);
        approval.setDecidedAt(Instant.now());
        approval.setRejectionReason(rejectionReason);

        TicketApprovalEntity saved = approvalRepository.saveAndFlush(approval);

        String action = decision == ApprovalStatus.APPROVED ? "APPROVAL_APPROVED" : "APPROVAL_REJECTED";
        historyService.record(
                saved.getTicket(), actor, action,
                Map.of("approvalStatus", ApprovalStatus.PENDING.name()),
                Map.of("approvalStatus", decision.name(), "rejectionReason", rejectionReason == null ? "" : rejectionReason),
                decision == ApprovalStatus.APPROVED ? "Approval approved" : "Approval rejected: " + rejectionReason);

        auditLogService.recordInTransaction(actor, action, "TICKET_APPROVAL", String.valueOf(saved.getId()));

        eventPublisher.publishEvent(new ApprovalDecidedEvent(
                saved.getId(),
                saved.getTicket().getId(),
                saved.getTicket().getTicketNumber(),
                saved.getRequestedBy().getId(),
                actor.getId(),
                decision));

        return toResponse(saved);
    }

    private void requireApprovalScope(UserEntity actor, TicketApprovalEntity approval) {
        if (hasRole(actor, "ADMIN")) {
            return;
        }
        if (!hasRole(actor, "SUPERVISOR")) {
            throw new AccessDeniedException("Only supervisors and admins can access approval requests");
        }
        requireSupervisorTeam(actor, approval.getTicket().getSupportTeam().getId());
    }

    private void requireSupervisorTeam(UserEntity actor, Long teamId) {
        SupportTeamMemberEntity membership = memberRepository.findBySupportTeamIdAndUserIdAndActiveTrue(teamId, actor.getId())
                .orElseThrow(() -> new AccessDeniedException("Supervisor is not an active member of this support team"));
        if (!"SUPERVISOR".equalsIgnoreCase(membership.getMemberRole())) {
            throw new AccessDeniedException("Only a supervisor of this support team can decide this approval");
        }
    }

    private List<Long> supervisorTeamIds(UserEntity actor) {
        return memberRepository.findByUserIdAndActiveTrue(actor.getId())
                .stream()
                .filter(member -> "SUPERVISOR".equalsIgnoreCase(member.getMemberRole()))
                .map(member -> member.getSupportTeam().getId())
                .toList();
    }

    private boolean hasRole(UserEntity user, String... codes) {
        return user.getRoles().stream().anyMatch(role -> Arrays.stream(codes)
                .anyMatch(code -> code.equalsIgnoreCase(role.getCode())));
    }

    private void requireRole(UserEntity user, String... codes) {
        if (!hasRole(user, codes)) {
            throw new AccessDeniedException("You do not have permission to perform this action");
        }
    }

    private Pageable buildPageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "requestedAt").and(Sort.by(Sort.Direction.DESC, "id")));
    }

    private ApprovalResponse toResponse(TicketApprovalEntity approval) {
        return new ApprovalResponse(
                approval.getId(),
                approval.getTicket().getId(),
                approval.getTicket().getTicketNumber(),
                approval.getTicket().getTitle(),
                approval.getRequestedBy().getId(),
                approval.getRequestedBy().getFullName(),
                approval.getDecidedBy() != null ? approval.getDecidedBy().getId() : null,
                approval.getDecidedBy() != null ? approval.getDecidedBy().getFullName() : null,
                approval.getStatus(),
                approval.getRejectionReason(),
                approval.getRequestedAt(),
                approval.getDecidedAt(),
                approval.getVersion());
    }
}
