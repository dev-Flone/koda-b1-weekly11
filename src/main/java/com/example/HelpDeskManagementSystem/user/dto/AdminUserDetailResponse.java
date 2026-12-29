package com.example.HelpDeskManagementSystem.user.dto;

import java.time.Instant;
import java.util.Set;

public record AdminUserDetailResponse(
        Long id,
        String username,
        String employeeNumber,
        String fullName,
        String email,
        String phone,
        boolean active,
        Set<String> roles,
        Instant createdAt,
        String supportTeamName) {
}
