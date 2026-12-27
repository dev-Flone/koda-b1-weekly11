package com.example.HelpDeskManagementSystem.notification.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.HelpDeskManagementSystem.approval.event.ApprovalDecidedEvent;
import com.example.HelpDeskManagementSystem.approval.event.ApprovalRequestedEvent;
import com.example.HelpDeskManagementSystem.integration.notification.ExternalEmailClient;
import com.example.HelpDeskManagementSystem.integration.notification.ExternalEmailRequest;
import com.example.HelpDeskManagementSystem.notification.entity.NotificationType;
import com.example.HelpDeskManagementSystem.notification.event.TicketNotificationEvent;
import com.example.HelpDeskManagementSystem.notification.service.NotificationService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationService notificationService;
    private final ExternalEmailClient externalEmailClient;
    private final UserRepository userRepository;

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketEvent(TicketNotificationEvent event) {
        try {
            dispatchTicketNotification(event);
        } catch (RuntimeException ex) {
            log.error("Failed to process ticket notification for ticketId={} type={}: {}",
                    event.ticketId(), event.type(), ex.getClass().getSimpleName());
        }
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApprovalRequested(ApprovalRequestedEvent event) {
        try {
            notificationService.createForSupervisors(
                    event.supportTeamId(),
                    event.ticketId(),
                    NotificationType.APPROVAL_REQUESTED,
                    "Approval Requested",
                    event.ticketNumber() + " membutuhkan persetujuan.");
        } catch (RuntimeException ex) {
            log.error("Failed to create approval requested notification for approvalId={}: {}",
                    event.approvalId(), ex.getClass().getSimpleName());
        }
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApprovalDecided(ApprovalDecidedEvent event) {
        try {
            NotificationType type = event.status().name().equals("APPROVED")
                    ? NotificationType.APPROVAL_APPROVED
                    : NotificationType.APPROVAL_REJECTED;
            String title = type.name().replace('_', ' ');
            String message = event.ticketNumber() + " telah " +
                    (type == NotificationType.APPROVAL_APPROVED ? "disetujui." : "ditolak.");
            notificationService.create(event.requesterId(), event.ticketId(), type, title, message);
        } catch (RuntimeException ex) {
            log.error("Failed to create approval decision notification for approvalId={}: {}",
                    event.approvalId(), ex.getClass().getSimpleName());
        }
    }

    private void dispatchTicketNotification(TicketNotificationEvent event) {
        String number = event.ticketNumber();
        switch (event.type()) {
            case TICKET_CREATED -> notificationService.create(
                    event.requesterId(), event.ticketId(), event.type(),
                    "Ticket Created", number + " berhasil dibuat.");
            case TICKET_ASSIGNED, TICKET_REASSIGNED -> {
                notificationService.create(
                        event.assigneeId(), event.ticketId(), event.type(),
                        event.type() == NotificationType.TICKET_ASSIGNED ? "Ticket Assigned" : "Ticket Reassigned",
                        "Anda ditugaskan menangani " + number + ".");
                sendEmail(event.assigneeId(), event.ticketId(),
                        event.type().name() + "-" + event.ticketId() + "-" + event.type().name(),
                        "KodaDesk: " + event.type().name().replace('_', ' '),
                        "Anda ditugaskan menangani ticket " + number + " (" + event.ticketTitle() + ").");
            }
            case TICKET_STATUS_CHANGED -> notificationService.create(
                    event.requesterId(), event.ticketId(), event.type(),
                    "Ticket Status Changed", "Status ticket " + number + " berubah.");
            case NEW_PUBLIC_REPLY -> {
                Long recipient = event.actorId() != null && event.actorId().equals(event.requesterId())
                        ? event.assigneeId() : event.requesterId();
                notificationService.create(recipient, event.ticketId(), event.type(),
                        "New Public Reply", "Ada balasan baru pada ticket " + number + ".");
            }
            case TICKET_RESOLVED -> {
                notificationService.create(
                        event.requesterId(), event.ticketId(), event.type(),
                        "Ticket Resolved", number + " telah diselesaikan.");
                sendEmail(event.requesterId(), event.ticketId(),
                        "TICKET_RESOLVED-" + event.ticketId(),
                        "KodaDesk: Ticket Resolved",
                        "Ticket " + number + " (" + event.ticketTitle() + ") telah diselesaikan.");
            }
            case TICKET_REOPENED -> notificationService.create(
                    event.assigneeId(), event.ticketId(), event.type(),
                    "Ticket Reopened", "Requester membuka kembali ticket " + number + ".");
            default -> log.debug("No notification mapping for type={}", event.type());
        }
    }

    private void sendEmail(Long userId, Long ticketId, String idempotencyKey, String subject, String body) {
        if (userId == null) {
            return;
        }
        UserEntity recipient = userRepository.findById(userId).orElse(null);
        if (recipient == null || recipient.getEmail() == null || recipient.getEmail().isBlank()) {
            return;
        }
        try {
            externalEmailClient.send(new ExternalEmailRequest(
                    idempotencyKey, recipient.getEmail(), subject, body));
        } catch (RuntimeException ex) {
            log.warn("External email delivery failed for ticketId={}: {}", ticketId, ex.getClass().getSimpleName());
        }
    }
}
