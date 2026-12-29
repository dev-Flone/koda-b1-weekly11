package com.example.HelpDeskManagementSystem.notification;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.HelpDeskManagementSystem.notification.controller.NotificationController;
import com.example.HelpDeskManagementSystem.notification.dto.UnreadCountResponse;
import com.example.HelpDeskManagementSystem.notification.service.NotificationService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;
    @Mock
    private CurrentUserService currentUserService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        UserEntity actor = new UserEntity();
        actor.setId(101L);
        when(currentUserService.getCurrentActor()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new NotificationController(notificationService, currentUserService))
                .build();
    }

    @Test
    void getMyNotificationsShouldUseAuthenticatedActorId() throws Exception {
        when(notificationService.getMyNotifications(101L, 0, 20)).thenReturn(new PageImpl<>(java.util.List.of()));

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk());
        verify(notificationService).getMyNotifications(101L, 0, 20);
    }

    @Test
    void markAsReadShouldBeScopedToAuthenticatedUser() throws Exception {
        when(notificationService.markAsRead(101L, 6L))
                .thenReturn(new com.example.HelpDeskManagementSystem.notification.dto.NotificationResponse(
                        6L, 502L, "TKT-0502", com.example.HelpDeskManagementSystem.notification.entity.NotificationType.TICKET_RESOLVED,
                        "Ticket Resolved", "TKT-0502 selesai", true, java.time.Instant.now(), java.time.Instant.now()));

        mockMvc.perform(patch("/api/notifications/6/read"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketNumber").value("TKT-0502"));
        verify(notificationService).markAsRead(101L, 6L);
    }

    @Test
    void readAllAndUnreadCountShouldUseAuthenticatedUser() throws Exception {
        when(notificationService.getUnreadCount(101L)).thenReturn(new UnreadCountResponse(0));

        mockMvc.perform(post("/api/notifications/read-all"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications/unread-count"))
                .andExpect(status().isOk());

        verify(notificationService).markAllAsRead(101L);
        verify(notificationService, org.mockito.Mockito.times(2)).getUnreadCount(101L);
    }
}
