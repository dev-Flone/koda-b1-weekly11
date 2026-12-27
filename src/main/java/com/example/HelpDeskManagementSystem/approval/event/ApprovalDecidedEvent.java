package com.example.HelpDeskManagementSystem.approval.event;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;

public record ApprovalDecidedEvent(
        Long approvalId,
        Long ticketId,
        String ticketNumber,
        Long requesterId,
        Long actorId,
        ApprovalStatus status
) {}
