package com.example.HelpDeskManagementSystem.notification.service;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.notification.dto.NotificationResponse;
import com.example.HelpDeskManagementSystem.notification.dto.UnreadCountResponse;
import com.example.HelpDeskManagementSystem.notification.entity.NotificationEntity;
import com.example.HelpDeskManagementSystem.notification.entity.NotificationType;
import com.example.HelpDeskManagementSystem.notification.repository.NotificationRepository;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.repository.TicketRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final SupportTeamMemberRepository memberRepository;

    @Transactional
    public void create(Long userId, Long ticketId, NotificationType type, String title, String message) {
        if (userId == null) {
            return;
        }
        UserEntity user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        NotificationEntity notification = new NotificationEntity();
        notification.setUser(user);
        if (ticketId != null) {
            TicketEntity ticket = ticketRepository.findById(ticketId).orElse(null);
            notification.setTicket(ticket);
        }
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Transactional
    public void createForSupervisors(Long supportTeamId, Long ticketId, NotificationType type, String title,
            String message) {
        if (supportTeamId == null) {
            return;
        }
        List<Long> supervisorIds = memberRepository.findBySupportTeamIdAndActiveTrue(supportTeamId)
                .stream()
                .filter(member -> "SUPERVISOR".equalsIgnoreCase(member.getMemberRole()))
                .map(member -> member.getUser().getId())
                .distinct()
                .toList();
        for (Long supervisorId : supervisorIds) {
            create(supervisorId, ticketId, type, title, message);
        }
    }

    public Page<NotificationResponse> getMyNotifications(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        return notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable)
                .map(this::toResponse);
    }

    public UnreadCountResponse getUnreadCount(Long userId) {
        return new UnreadCountResponse(notificationRepository.countByUserIdAndReadFalse(userId));
    }

    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        NotificationEntity notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
        return toResponse(notification);
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllRead(userId, Instant.now());
    }

    private NotificationResponse toResponse(NotificationEntity entity) {
        return new NotificationResponse(
                entity.getId(),
                entity.getTicket() != null ? entity.getTicket().getId() : null,
                entity.getTicket() != null ? entity.getTicket().getTicketNumber() : null,
                entity.getType(),
                entity.getTitle(),
                entity.getMessage(),
                entity.isRead(),
                entity.getReadAt(),
                entity.getCreatedAt());
    }
}
