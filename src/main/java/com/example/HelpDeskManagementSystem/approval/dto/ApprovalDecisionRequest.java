package com.example.HelpDeskManagementSystem.approval.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApprovalDecisionRequest(
        @NotNull(message = "Version is required")
        Long version,

        @Size(max = 2000, message = "Rejection reason is too long")
        String rejectionReason
) {}
