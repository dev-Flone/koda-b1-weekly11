package com.example.HelpDeskManagementSystem.approval.event;

public record ApprovalRequestedEvent(
        Long approvalId,
        Long ticketId,
        String ticketNumber,
        Long supportTeamId,
        Long requesterId
) {}
