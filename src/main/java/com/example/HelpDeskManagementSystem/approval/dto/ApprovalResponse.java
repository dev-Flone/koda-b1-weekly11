package com.example.HelpDeskManagementSystem.approval.dto;

import java.time.Instant;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;

public record ApprovalResponse(
        Long id,
        Long ticketId,
        String ticketNumber,
        String ticketTitle,
        Long requestedById,
        String requestedByName,
        Long decidedById,
        String decidedByName,
        ApprovalStatus status,
        String rejectionReason,
        Instant requestedAt,
        Instant decidedAt,
        Long version
) {}
