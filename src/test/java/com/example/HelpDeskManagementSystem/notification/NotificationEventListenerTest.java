package com.example.HelpDeskManagementSystem.notification;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.HelpDeskManagementSystem.integration.notification.ExternalEmailClient;
import com.example.HelpDeskManagementSystem.integration.notification.ExternalEmailRequest;
import com.example.HelpDeskManagementSystem.notification.entity.NotificationType;
import com.example.HelpDeskManagementSystem.notification.event.TicketNotificationEvent;
import com.example.HelpDeskManagementSystem.notification.listener.NotificationEventListener;
import com.example.HelpDeskManagementSystem.notification.service.NotificationService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    @Mock
    private NotificationService notificationService;
    @Mock
    private ExternalEmailClient externalEmailClient;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private NotificationEventListener listener;

    @Test
    void ticketAssignedShouldCreateNotificationAndSendEmailAfterCommit() throws Exception {
        when(userRepository.findById(20L)).thenReturn(Optional.of(user(20L, "agent@company.test")));

        listener.onTicketEvent(event(NotificationType.TICKET_ASSIGNED, 10L, 11L, 20L));

        verify(notificationService).create(20L, 500L, NotificationType.TICKET_ASSIGNED,
                "Ticket Assigned", "Anda ditugaskan menangani TKT-0001.");
        ArgumentCaptor<ExternalEmailRequest> captor = ArgumentCaptor.forClass(ExternalEmailRequest.class);
        verify(externalEmailClient).send(captor.capture());
        assertEquals("agent@company.test", captor.getValue().to());
        assertEquals("TICKET_ASSIGNED-500-TICKET_ASSIGNED", captor.getValue().idempotencyKey());

        assertAfterCommitAsync("onTicketEvent", TicketNotificationEvent.class);
    }

    @Test
    void ticketResolvedShouldSendEmailToRequester() {
        when(userRepository.findById(11L)).thenReturn(Optional.of(user(11L, "requester@company.test")));

        listener.onTicketEvent(event(NotificationType.TICKET_RESOLVED, 11L, 10L, 20L));

        verify(notificationService).create(11L, 500L, NotificationType.TICKET_RESOLVED,
                "Ticket Resolved", "TKT-0001 telah diselesaikan.");
        ArgumentCaptor<ExternalEmailRequest> captor = ArgumentCaptor.forClass(ExternalEmailRequest.class);
        verify(externalEmailClient).send(captor.capture());
        assertEquals("requester@company.test", captor.getValue().to());
        assertEquals("TICKET_RESOLVED-500", captor.getValue().idempotencyKey());
    }

    @Test
    void ticketCreatedShouldNotSendExternalEmail() {
        listener.onTicketEvent(event(NotificationType.TICKET_CREATED, 11L, 10L, null));

        verify(notificationService).create(11L, 500L, NotificationType.TICKET_CREATED,
                "Ticket Created", "TKT-0001 berhasil dibuat.");
        verify(externalEmailClient, never()).send(any());
    }

    @Test
    void externalEmailFailureShouldNotFailNotificationOrBusinessTransaction() {
        when(userRepository.findById(11L)).thenReturn(Optional.of(user(11L, "requester@company.test")));
        doThrow(new IllegalStateException("provider down")).when(externalEmailClient).send(any());

        assertDoesNotThrow(() -> listener.onTicketEvent(
                event(NotificationType.TICKET_RESOLVED, 11L, 10L, 20L)));

        verify(notificationService).create(11L, 500L, NotificationType.TICKET_RESOLVED,
                "Ticket Resolved", "TKT-0001 telah diselesaikan.");
        verify(externalEmailClient).send(any());
    }

    @Test
    void listenerMethodsShouldUseAfterCommitAndAsyncExecutor() throws Exception {
        assertAfterCommitAsync("onTicketEvent", TicketNotificationEvent.class);
        assertAfterCommitAsync("onApprovalRequested",
                com.example.HelpDeskManagementSystem.approval.event.ApprovalRequestedEvent.class);
        assertAfterCommitAsync("onApprovalDecided",
                com.example.HelpDeskManagementSystem.approval.event.ApprovalDecidedEvent.class);
    }

    private void assertAfterCommitAsync(String methodName, Class<?> parameterType) throws NoSuchMethodException {
        Method method = NotificationEventListener.class.getMethod(methodName, parameterType);
        TransactionalEventListener transactional = method.getAnnotation(TransactionalEventListener.class);
        Async async = method.getAnnotation(Async.class);
        assertNotNull(transactional);
        assertEquals(TransactionPhase.AFTER_COMMIT, transactional.phase());
        assertNotNull(async);
        assertEquals("notificationTaskExecutor", async.value());
    }

    private TicketNotificationEvent event(NotificationType type, Long requesterId, Long actorId, Long assigneeId) {
        return new TicketNotificationEvent(type, 500L, "TKT-0001", "Printer offline",
                actorId, requesterId, assigneeId, 3L);
    }

    private UserEntity user(Long id, String email) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setEmail(email);
        return user;
    }
}
