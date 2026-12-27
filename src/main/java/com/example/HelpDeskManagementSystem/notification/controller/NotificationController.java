package com.example.HelpDeskManagementSystem.notification.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.HelpDeskManagementSystem.notification.dto.NotificationResponse;
import com.example.HelpDeskManagementSystem.notification.dto.NotificationPageResponse;
import com.example.HelpDeskManagementSystem.notification.dto.UnreadCountResponse;
import com.example.HelpDeskManagementSystem.notification.service.NotificationService;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<NotificationPageResponse> getMyNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = currentUserService.getCurrentActor().getId();
        return ResponseEntity.ok(NotificationPageResponse.from(
                notificationService.getMyNotifications(userId, page, size)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> getUnreadCount() {
        Long userId = currentUserService.getCurrentActor().getId();
        return ResponseEntity.ok(notificationService.getUnreadCount(userId));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id) {
        Long userId = currentUserService.getCurrentActor().getId();
        return ResponseEntity.ok(notificationService.markAsRead(userId, id));
    }

    @PostMapping("/read-all")
    public ResponseEntity<UnreadCountResponse> markAllAsRead() {
        Long userId = currentUserService.getCurrentActor().getId();
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(notificationService.getUnreadCount(userId));
    }
}
