package com.example.HelpDeskManagementSystem.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.HelpDeskManagementSystem.notification.entity.NotificationType;
import com.example.HelpDeskManagementSystem.notification.event.TicketNotificationEvent;
import com.example.HelpDeskManagementSystem.notification.service.NotificationService;

@SpringBootTest(properties = {
        "spring.profiles.active=test",
        "spring.datasource.url=jdbc:h2:mem:notification_tx;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.external-email.base-url="
})
class NotificationTransactionIntegrationTest {

    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @MockitoBean
    private NotificationService notificationService;

    @Test
    void notificationShouldBeProcessedAfterTransactionCommit() {
        transactionTemplate.executeWithoutResult(status ->
                eventPublisher.publishEvent(new TicketNotificationEvent(
                        NotificationType.TICKET_CREATED, 501L, "TKT-0501", "Printer issue",
                        101L, 101L, null, 3L)));

        verify(notificationService, timeout(3000)).create(
                101L, 501L, NotificationType.TICKET_CREATED,
                "Ticket Created", "TKT-0501 berhasil dibuat.");
    }

    @Test
    void notificationShouldNotBeCreatedWhenTransactionRollsBack() throws InterruptedException {
        transactionTemplate.executeWithoutResult(status -> {
            eventPublisher.publishEvent(new TicketNotificationEvent(
                    NotificationType.TICKET_CREATED, 502L, "TKT-0502", "VPN access",
                    101L, 101L, null, 3L));
            status.setRollbackOnly();
        });

        Thread.sleep(300);
        verify(notificationService, never()).create(any(), any(), any(), any(), any());
    }
}
