package com.example.HelpDeskManagementSystem.report.dto;

import java.time.Instant;

import com.example.HelpDeskManagementSystem.approval.entity.ApprovalStatus;

public record ApprovalReportRow(
                Long approvalId,
                String ticketNumber,
                String ticketTitle,
                String ticketStatus,
                String requesterName,
                String supportTeamName,
                ApprovalStatus approvalStatus,
                String decidedByName,
                Instant requestedAt,
                Instant decidedAt,
                String rejectionReason) {
}
