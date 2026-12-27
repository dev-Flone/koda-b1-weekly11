package com.example.HelpDeskManagementSystem.ticket.service;


import com.example.HelpDeskManagementSystem.ticket.dto.CreateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketPageResponse;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketResponse;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketSearchRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusCount;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketStatusSummary;
import com.example.HelpDeskManagementSystem.ticket.dto.UpdateTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketStatus;
import com.example.HelpDeskManagementSystem.ticket.mapper.TicketMapper;
import com.example.HelpDeskManagementSystem.ticket.query.TicketCsvExporter;
import com.example.HelpDeskManagementSystem.ticket.query.TicketSpecification;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.tickethistory.dto.TicketHistoryResponse;
import com.example.HelpDeskManagementSystem.tickethistory.service.TicketHistoryService;

import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.category.entity.CategoryEntity;
import com.example.HelpDeskManagementSystem.category.repository.CategoryRepository;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.supportteammember.entity.SupportTeamMemberEntity;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.ticket.dto.AssignTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.ResolveTicketRequest;
import com.example.HelpDeskManagementSystem.ticket.dto.TicketReasonRequest;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository ticketRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TicketCsvExporter csvExporter;
    private final TicketMapper mapper;
    private final SupportTeamMemberRepository memberRepository;
    private final TicketHistoryService historyService;

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "title", "title",
            "priority", "priority",
            "status", "status",
            "ticketNumber", "ticketNumber",
            "createdAt", "createdAt");

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Ticket request cannot be null");
        }

        UserEntity requester = getCurrentActor();
        requireRole(requester, "REQUESTER");

        if (!requester.isActive()) {
            throw new IllegalStateException("Inactive user cannot create ticket");
        }

        CategoryEntity category = findCategory(request.categoryId());

        if (!category.isActive() || category.getSupportTeam() == null || !category.getSupportTeam().isActive())
            throw new IllegalStateException("Category or its support team is unavailable");

        TicketEntity ticket = mapper.toEntity(request, requester, category);

        ticket.setTicketNumber(generateTicketNumber());

        TicketEntity savedTicket = ticketRepository.saveAndFlush(ticket);
        historyService.record(
                savedTicket,
                requester,
                "CREATE",
                Map.of(),
                Map.of(
                        "ticketNumber", savedTicket.getTicketNumber(),
                        "status", savedTicket.getStatus().name(),
                        "categoryId", category.getId(),
                        "supportTeamId", category.getSupportTeam().getId()),
                "Ticket created");

        return mapper.toResponse(savedTicket);
    }

    public TicketResponse findById(Long id) {

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(id);
        requireTicketAccess(actor, ticket);
        return mapper.toResponse(ticket);
    }

    public TicketResponse findByReportNumber(String ticketNumber) {

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with number: " + ticketNumber));
        requireTicketAccess(actor, ticket);
        return mapper.toResponse(ticket);
    }

    public List<TicketResponse> findAll() {
        return ticketRepository.findAll(buildAccessSpecification())
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public TicketResponse updateTicket(Long id, UpdateTicketRequest request) {

        if (request == null)
            throw new IllegalArgumentException("Ticket update request cannot be null");

        TicketEntity ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with ID: " + id));

        UserEntity actor = getCurrentActor();
        requireTicketAccess(actor, ticket);
        if (!hasRole(actor, "ADMIN")) {
            requireRole(actor, "REQUESTER");
            requireRequester(actor, ticket);
        }
        requireStatus(ticket, TicketStatus.OPEN);
        requireExpectedVersion(ticket, request.version());

        CategoryEntity category = findCategory(request.categoryId());

        if (!category.isActive() || category.getSupportTeam() == null || !category.getSupportTeam().isActive())
            throw new IllegalStateException("Category or its support team is unavailable");

        mapper.updateEntity(ticket, request, category);

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    @Transactional
    public void deleteTicket(Long id) {
        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(id);
        requireTicketAccess(actor, ticket);

        if (!ticket.getComments().isEmpty()
                || !ticket.getAttachments().isEmpty()
                || !ticket.getHistories().isEmpty()) {
            throw new BusinessRuleException("Ticket cannot be deleted because it has comments, attachments, or history");
        }

        ticketRepository.delete(ticket);
    }

    // Database-side searching, filtering and pagination
    public TicketPageResponse searchTickets(TicketSearchRequest request) {

        validateSearchRequest(request);

        Specification<TicketEntity> specification = buildAccessSpecification().and(buildSpecification(request));

        Pageable pageable = buildPageable(request);

        Page<TicketEntity> ticketPage = ticketRepository.findAll(specification, pageable);

        List<TicketResponse> items = ticketPage.getContent()
                .stream()
                .map(mapper::toResponse)
                .toList();

        return new TicketPageResponse(
                items,
                ticketPage.getNumber(),
                ticketPage.getSize(),
                ticketPage.getTotalElements(),
                ticketPage.getTotalPages(),
                ticketPage.hasNext(),
                ticketPage.hasPrevious());
    }

    public TicketStatusSummary summarizeTickets() {
        UserEntity actor = getCurrentActor();
        List<TicketStatusCount> groupedCounts;

        if (hasRole(actor, "ADMIN")) {
            groupedCounts = ticketRepository.summarizeByStatus();
        } else if (hasRole(actor, "SUPERVISOR")) {
            List<Long> teamIds = memberRepository.findByUserIdAndActiveTrue(actor.getId())
                    .stream()
                    .filter(member -> member.getMemberRole().equalsIgnoreCase("SUPERVISOR"))
                    .map(member -> member.getSupportTeam().getId())
                    .toList();
            groupedCounts = teamIds.isEmpty()
                    ? List.of()
                    : ticketRepository.summarizeBySupportTeamIds(teamIds);
        } else if (hasRole(actor, "AGENT")) {
            groupedCounts = ticketRepository.summarizeByAssigneeId(actor.getId());
        } else if (hasRole(actor, "REQUESTER")) {
            groupedCounts = ticketRepository.summarizeByRequesterId(actor.getId());
        } else {
            throw new AccessDeniedException("You are not allowed to access ticket summaries");
        }

        Map<TicketStatus, Long> counts = new EnumMap<>(TicketStatus.class);
        Arrays.stream(TicketStatus.values()).forEach(status -> counts.put(status, 0L));
        groupedCounts.forEach(count -> counts.put(count.status(), count.count()));
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        return new TicketStatusSummary(total, counts);
    }

    // CSV export uses the same filtering and sorting
    public String exportTickets(TicketSearchRequest request) {

        validateSearchRequest(request);

        Specification<TicketEntity> specification = buildAccessSpecification().and(buildSpecification(request));

        Sort sort = buildSort(request);

        List<TicketEntity> tickets = ticketRepository.findAll(specification, sort);

        log.info("Exporting {} tickets to CSV", tickets.size());

        return csvExporter.export(tickets);
    }

    // Assign / Reassign Ticket
    @Transactional
    public TicketResponse assignTicket(Long ticketId, AssignTicketRequest request) {

        if (request == null || request.assigneeId() == null)
            throw new IllegalArgumentException("Assignee ID is required");

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        requireRole(actor, "SUPERVISOR");
        requireSupervisorTeamAccess(actor, ticket);
        requireExpectedVersion(ticket, request.version());

        requireStatus(ticket, TicketStatus.OPEN);
        if (!ticket.getSupportTeam().isActive())
            throw new IllegalStateException("Ticket cannot be assigned to an inactive support team");

        UserEntity assignee = userRepository.findById(request.assigneeId())
                .orElseThrow(
                        () -> new ResourceNotFoundException("Assignee not found with ID: " + request.assigneeId()));

        if (!assignee.isActive())
            throw new IllegalStateException("Inactive user cannot be assigned");

        if (!hasRole(assignee, "AGENT"))
            throw new IllegalStateException("Assignee must have AGENT role");

        SupportTeamMemberEntity membership = memberRepository.findBySupportTeamIdAndUserIdAndActiveTrue(
                ticket.getSupportTeam().getId(),
                assignee.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Assignee must be an active member of the ticket support team"));

        if (!membership.getMemberRole().equalsIgnoreCase("AGENT"))
            throw new IllegalStateException("Support team member must have AGENT role");

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("assigneeId", ticket.getAssignee() != null ? ticket.getAssignee().getId() : null);

        ticket.setAssignee(assignee);
        ticket.setAssignedAt(Instant.now());

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("assigneeId", assignee.getId());

        historyService.record(
                ticket,
                actor,
                "ASSIGN",
                oldValues,
                newValues,
                "Ticket assigned to " + assignee.getFullName());

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    // Start Working
    @Transactional
    public TicketResponse startWorking(Long ticketId) {

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        System.out.println("=== START DEBUG ===");
        System.out.println("Authenticated username: " + actor.getUsername());
        System.out.println("Actor ID: " + actor.getId());
        System.out.println("Actor roles: " +
                actor.getRoles().stream()
                        .map(RoleEntity::getCode)
                        .toList());
        System.out.println("Ticket ID: " + ticket.getId());
        System.out.println("Requester ID: " + ticket.getRequester().getId());
        System.out.println("Ticket status: " + ticket.getStatus());

        requireRole(actor, "AGENT");
        requireAssignedAgent(actor, ticket);
        requireStatus(ticket, TicketStatus.OPEN);

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("status", ticket.getStatus().name());

        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setStartedAt(Instant.now());

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("status", ticket.getStatus().name());

        historyService.record(
                ticket,
                actor,
                "START_WORKING",
                oldValues,
                newValues,
                "Agent started working on the ticket");

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    // Hold
    @Transactional
    public TicketResponse holdTicket(Long ticketId, TicketReasonRequest request) {

        validateReason(request);

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        requireRole(actor, "AGENT");
        requireAssignedAgent(actor, ticket);
        requireStatus(ticket, TicketStatus.IN_PROGRESS);

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("status", ticket.getStatus().name());
        oldValues.put("pendingReason", ticket.getPendingReason());

        ticket.setStatus(TicketStatus.PENDING);
        ticket.setPendingReason(request.reason().trim());

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("status", ticket.getStatus().name());
        newValues.put("pendingReason", ticket.getPendingReason());

        historyService.record(
                ticket, actor, "HOLD", oldValues, newValues,
                "Ticket placed on hold");

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    // Continue
    @Transactional
    public TicketResponse continueWorking(Long ticketId) {

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        requireRole(actor, "AGENT");
        requireAssignedAgent(actor, ticket);
        requireStatus(ticket, TicketStatus.PENDING);

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("status", ticket.getStatus().name());
        oldValues.put("pendingReason", ticket.getPendingReason());

        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setPendingReason(null);

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("status", ticket.getStatus().name());
        newValues.put("pendingReason", ticket.getPendingReason());

        historyService.record(
                ticket, actor, "CONTINUE_WORKING", oldValues, newValues,
                "Agent resumed working on the ticket");

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    // Resolve
    @Transactional
    public TicketResponse resolveTicket(Long ticketId, ResolveTicketRequest request) {

        if (request == null || request.resolutionSummary() == null || request.resolutionSummary().isBlank())
            throw new IllegalArgumentException("Resolution summary is required");

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        requireRole(actor, "AGENT");
        requireAssignedAgent(actor, ticket);
        requireStatus(ticket, TicketStatus.IN_PROGRESS);

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("status", ticket.getStatus().name());
        oldValues.put("resolutionSummary", ticket.getResolutionSummary());

        ticket.setStatus(TicketStatus.RESOLVED);
        ticket.setResolutionSummary(request.resolutionSummary().trim());
        ticket.setResolvedAt(Instant.now());

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("status", ticket.getStatus().name());
        newValues.put("resolutionSummary", ticket.getResolutionSummary());
        newValues.put("resolvedAt", ticket.getResolvedAt().toString());

        historyService.record(
                ticket, actor, "RESOLVE", oldValues, newValues,
                "Ticket resolved by assigned agent");

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    // Reopen
    @Transactional
    public TicketResponse reopenTicket(Long ticketId) {

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        System.out.println("=== REOPEN DEBUG ===");
        System.out.println("Authenticated username: " + actor.getUsername());
        System.out.println("Actor ID: " + actor.getId());
        System.out.println("Actor roles: " +
                actor.getRoles().stream()
                        .map(RoleEntity::getCode)
                        .toList());
        System.out.println("Ticket ID: " + ticket.getId());
        System.out.println("Requester ID: " + ticket.getRequester().getId());
        System.out.println("Ticket status: " + ticket.getStatus());

        requireRole(actor, "REQUESTER");
        requireRequester(actor, ticket);
        requireStatus(ticket, TicketStatus.RESOLVED);

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("status", ticket.getStatus().name());
        oldValues.put("resolvedAt", ticket.getResolvedAt() != null ? ticket.getResolvedAt().toString() : null);

        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setResolvedAt(null);

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("status", ticket.getStatus().name());
        newValues.put("resolvedAt", null);

        historyService.record(
                ticket, actor, "REOPEN", oldValues, newValues,
                "Requester reopened the ticket");

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    // Confirm Resolution
    @Transactional
    public TicketResponse confirmResolution(Long ticketId) {

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        System.out.println("=== CONFIRM DEBUG ===");
        System.out.println("Authenticated username: " + actor.getUsername());
        System.out.println("Actor ID: " + actor.getId());
        System.out.println("Actor roles: " +
                actor.getRoles().stream()
                        .map(RoleEntity::getCode)
                        .toList());
        System.out.println("Ticket ID: " + ticket.getId());
        System.out.println("Requester ID: " + ticket.getRequester().getId());
        System.out.println("Ticket status: " + ticket.getStatus());

        requireRole(actor, "REQUESTER");
        requireRequester(actor, ticket);
        requireStatus(ticket, TicketStatus.RESOLVED);

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("status", ticket.getStatus().name());

        ticket.setStatus(TicketStatus.CLOSED);
        ticket.setClosedAt(Instant.now());

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("status", ticket.getStatus().name());
        newValues.put("closedAt", ticket.getClosedAt().toString());

        historyService.record(
                ticket, actor, "CONFIRM_RESOLUTION", oldValues, newValues,
                "Requester confirmed ticket resolution");

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    // Cancel
    @Transactional
    public TicketResponse cancelTicket(Long ticketId, TicketReasonRequest request) {

        validateReason(request);

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        boolean requester = hasRole(actor, "REQUESTER") && ticket.getRequester().getId().equals(actor.getId());

        boolean supervisor = hasRole(actor, "SUPERVISOR", "ADMIN");

        if (!requester && !supervisor)
            throw new AccessDeniedException("You are not allowed to cancel this ticket");

        if (ticket.getStatus() == TicketStatus.OPEN) {
            if (!requester && supervisor) {
                requireSupervisorTeamAccess(actor, ticket);
            }
        } else if (ticket.getStatus() == TicketStatus.IN_PROGRESS) {
            if (requester || !supervisor)
                throw new AccessDeniedException("Only a supervisor and admin can cancel an in-progress ticket");

            requireSupervisorTeamAccess(actor, ticket);
        } else
            throw new IllegalStateException("Ticket can only be cancelled from OPEN or IN_PROGRESS status");

        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("status", ticket.getStatus().name());
        oldValues.put("cancellationReason", ticket.getCancellationReason());

        ticket.setStatus(TicketStatus.CANCELLED);
        ticket.setCancellationReason(request.reason().trim());
        ticket.setCancelledAt(Instant.now());

        Map<String, Object> newValues = new HashMap<>();
        newValues.put("status", ticket.getStatus().name());
        newValues.put("cancellationReason", ticket.getCancellationReason());
        newValues.put("cancelledAt", ticket.getCancelledAt().toString());

        historyService.record(
                ticket, actor, "CANCEL", oldValues, newValues,
                "Ticket cancelled");

        return mapper.toResponse(ticketRepository.saveAndFlush(ticket));
    }

    public List<TicketHistoryResponse> getTicketHistories(Long ticketId) {

        UserEntity actor = getCurrentActor();
        TicketEntity ticket = findTicket(ticketId);

        if (hasRole(actor, "ADMIN"))
            return historyService.findByTicketId(ticketId);

        if (hasRole(actor, "REQUESTER")) {
            requireRequester(actor, ticket);
            return historyService.findByTicketId(ticketId);
        }

        if (hasRole(actor, "SUPERVISOR")) {
            requireSupervisorTeamAccess(actor, ticket);
            return historyService.findByTicketId(ticketId);
        }

        if (hasRole(actor, "AGENT")) {
            requireAssignedAgent(actor, ticket);
            return historyService.findByTicketId(ticketId);
        }

        throw new AccessDeniedException("You are not allowed to view this ticket history");
    }

    // Helper
    private Specification<TicketEntity> buildSpecification(TicketSearchRequest request) {

        return Specification.allOf(
                TicketSpecification.search(request.search()),
                TicketSpecification.hasCategory(request.categoryId()),
                TicketSpecification.hasType(request.ticketType()),
                TicketSpecification.hasPriority(request.priority()),
                TicketSpecification.hasStatus(request.status()),
                TicketSpecification.hasSupportTeam(request.supportTeamId()),
                TicketSpecification.hasAssignee(request.assigneeId()),
                TicketSpecification.createFrom(request.createdFrom()),
                TicketSpecification.createTo(request.createdTo()));
    }

    private Specification<TicketEntity> buildAccessSpecification() {
        UserEntity actor = getCurrentActor();

        if (hasRole(actor, "ADMIN"))
            return Specification.unrestricted();

        if (hasRole(actor, "SUPERVISOR")) {
            List<Long> teamIds = memberRepository.findByUserIdAndActiveTrue(actor.getId())
                    .stream()
                    .filter(member -> member.getMemberRole().equalsIgnoreCase("SUPERVISOR"))
                    .map(member -> member.getSupportTeam().getId())
                    .toList();
            return TicketSpecification.hasSupportTeams(teamIds);
        }

        if (hasRole(actor, "AGENT"))
            return TicketSpecification.assignedTo(actor.getId());

        if (hasRole(actor, "REQUESTER"))
            return TicketSpecification.requestedBy(actor.getId());

        throw new AccessDeniedException("You are not allowed to access tickets");
    }

    private Pageable buildPageable(TicketSearchRequest request) {

        return PageRequest.of(
                request.page() == null ? 0 : request.page(),
                request.size() == null ? 10 : request.size(),
                buildSort(request));
    }

    private Sort buildSort(TicketSearchRequest request) {

        String requestedField = request.sortBy() == null ? "createdAt" : request.sortBy();

        String entityField = SORT_FIELDS.get(requestedField);

        if (entityField == null)
            throw new IllegalArgumentException("Unsupported sort field: " + requestedField);

        String direction = request.direction() == null ? "DESC" : request.direction().toUpperCase(Locale.ROOT);

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException("Direction must be ASC or DESC");
        }

        return Sort.by(sortDirection, entityField).and(Sort.by(Sort.Direction.ASC, "id"));
    }

    private void validateSearchRequest(TicketSearchRequest request) {

        if (request == null)
            throw new IllegalArgumentException("Ticket search request cannot be null");

        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? 10 : request.size();

        if (page < 0)
            throw new IllegalArgumentException("Page cannot be negative");

        if (size < 1 || size > 100)
            throw new IllegalArgumentException("Size must be between 1 and 100");

        if (request.createdFrom() != null && request.createdTo() != null
                && request.createdFrom().isAfter(request.createdTo()))
            throw new IllegalArgumentException("createdFrom cannot be after createdTo");

        // Validate sort field and direction
        buildSort(request);
    }

    private String generateTicketNumber() {

        String ticketNumber;

        do {
            ticketNumber = "TKT-" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase(Locale.ROOT);
        } while (ticketRepository.existsByTicketNumber(ticketNumber));

        return ticketNumber;
    }

    private CategoryEntity findCategory(Long categoryId) {

        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + categoryId));
    }

    public UserEntity getCurrentActor() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null
                || authentication.getName().equals("anonymousUser"))
            throw new AccessDeniedException("Authentication is required");

        UserEntity actor = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated User not found"));
        if (!actor.isActive())
            throw new AccessDeniedException("Inactive users cannot access the application");
        return actor;
    }

    public TicketEntity findTicket(Long ticketId) {

        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with ID: " + ticketId));
    }

    private boolean hasRole(UserEntity user, String... roleCodes) {

        return user.getRoles().stream()
                .anyMatch(role -> Arrays.stream(roleCodes)
                        .anyMatch(code -> code.equalsIgnoreCase(role.getCode())));

    }

    private void requireRole(UserEntity user, String... roleCodes) {

        if (!hasRole(user, roleCodes))
            throw new AccessDeniedException("You do not have permission to perform this action");
    }

    private void requireStatus(TicketEntity ticket, TicketStatus expectedStatus) {

        if (ticket.getStatus() != expectedStatus)
            throw new IllegalStateException("Invalid ticket status. Expected: " + expectedStatus);
    }

    private void requireExpectedVersion(TicketEntity ticket, Long expectedVersion) {
        if (expectedVersion == null || !ticket.getVersion().equals(expectedVersion))
            throw new BusinessRuleException("Ticket was modified by another user; reload it and retry");
    }

    private void requireRequester(UserEntity actor, TicketEntity ticket) {

        if (!ticket.getRequester().getId().equals(actor.getId()))
            throw new AccessDeniedException("You can only perform this action on your own tickets");
    }

    private void requireAssignedAgent(UserEntity actor, TicketEntity ticket) {

        if (ticket.getAssignee() == null || !ticket.getAssignee().getId().equals(actor.getId()))
            throw new AccessDeniedException("Only the assigned agent can perform this action");

        SupportTeamMemberEntity membership = memberRepository
                .findBySupportTeamIdAndUserIdAndActiveTrue(ticket.getSupportTeam().getId(), actor.getId())
                .orElseThrow(
                        () -> new AccessDeniedException("Agent is no longer an active member of this support team"));

        if (!membership.getMemberRole().equalsIgnoreCase("AGENT"))
            throw new AccessDeniedException("Only an actibe AGENT member can perform this action");
    }

    private void requireSupervisorTeamAccess(UserEntity actor, TicketEntity ticket) {

        if (hasRole(actor, "ADMIN"))
            return;

        SupportTeamMemberEntity membership = memberRepository.findBySupportTeamIdAndUserIdAndActiveTrue(
                ticket.getSupportTeam().getId(),
                actor.getId()).orElseThrow(
                        () -> new AccessDeniedException("Supervisor is not an active member of this support team"));

        if (!"SUPERVISOR".equalsIgnoreCase(membership.getMemberRole()))
            throw new AccessDeniedException("Only a supervisor of this support team can perform this action");
    }

    private void validateReason(TicketReasonRequest request) {

        if (request == null || request.reason() == null || request.reason().isBlank())
            throw new IllegalArgumentException("Reason is required");
    }

    public void requireTicketAccess(UserEntity actor, TicketEntity ticket) {

        if (hasRole(actor, "ADMIN"))
            return;

        if (hasRole(actor, "SUPERVISOR")) {
            requireSupervisorTeamAccess(actor, ticket);
            return;
        }

        if (hasRole(actor, "AGENT")) {
            requireAssignedAgent(actor, ticket);
            return;
        }

        if (hasRole(actor, "REQUESTER")) {
            requireRequester(actor, ticket);
            return;
        }

        throw new AccessDeniedException("You are not allowed to access this ticket");
    }
}
