package com.example.HelpDeskManagementSystem.ticketcomment.service;


import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.ticketcomment.entity.TicketCommentEntity;
import com.example.HelpDeskManagementSystem.ticketcomment.mapper.TicketCommentMapper;
import com.example.HelpDeskManagementSystem.ticketcomment.repository.TicketCommentRepository;

import java.util.Arrays;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.notification.entity.NotificationType;
import com.example.HelpDeskManagementSystem.notification.event.TicketNotificationEvent;
import com.example.HelpDeskManagementSystem.ticketcomment.dto.CreateTicketCommentRequest;
import com.example.HelpDeskManagementSystem.ticketcomment.dto.TicketCommentResponse;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketCommentService {

    private final TicketCommentRepository commentRepository;
    private final TicketService ticketService;
    private final TicketCommentMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    // Create
    @Transactional
    public TicketCommentResponse createComment(Long ticketId, CreateTicketCommentRequest request) {

        if (request == null)
            throw new IllegalArgumentException("Comment request cannot be null");

        UserEntity actor = ticketService.getCurrentActor();
        TicketEntity ticket = ticketService.findTicket(ticketId);

        // Validate ticket access
        ticketService.requireTicketAccess(actor, ticket);

        // Internal note is only available to internal staff
        if (request.internal() && !hasRole(actor, "AGENT", "SUPERVISOR", "ADMIN"))
            throw new AccessDeniedException("Requester cannot create internal notes");

        TicketCommentEntity comment = new TicketCommentEntity();

        comment.setTicket(ticket);
        comment.setAuthor(actor);
        comment.setContent(request.content().trim());
        comment.setInternal(request.internal());

        TicketCommentEntity saved = commentRepository.save(comment);

        if (!saved.isInternal()) {
            eventPublisher.publishEvent(new TicketNotificationEvent(
                    NotificationType.NEW_PUBLIC_REPLY,
                    ticket.getId(),
                    ticket.getTicketNumber(),
                    ticket.getTitle(),
                    actor.getId(),
                    ticket.getRequester() != null ? ticket.getRequester().getId() : null,
                    ticket.getAssignee() != null ? ticket.getAssignee().getId() : null,
                    ticket.getSupportTeam() != null ? ticket.getSupportTeam().getId() : null));
        }

        return mapper.toResponse(saved);
    }

    // Find CommentS
    public List<TicketCommentResponse> findComments(Long ticketId) {

        UserEntity actor = ticketService.getCurrentActor();
        TicketEntity ticket = ticketService.findTicket(ticketId);

        ticketService.requireTicketAccess(actor, ticket);

        List<TicketCommentEntity> comments;

        if (hasRole(actor, "REQUESTER") && !hasRole(actor, "AGENT", "SUPERVISOR", "ADMIN")) {
            comments = commentRepository.findByTicketIdAndInternalFalseOrderByCreatedAtAsc(ticketId);
        } else {

            comments = commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
        }

        return comments.stream()
                .map(mapper::toResponse)
                .toList();
    }

    // Helper
    private boolean hasRole(UserEntity user, String... roleCodes) {

        return user.getRoles().stream()
                .anyMatch(role -> Arrays.stream(roleCodes)
                        .anyMatch(code -> code.equalsIgnoreCase(role.getCode())));

    }
}
