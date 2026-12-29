package com.example.HelpDeskManagementSystem.user.dto;

import java.time.Instant;
import java.util.Set;

public record AdminUserResponse(
        Long id,
        String username,
        String employeeNumber,
        String fullName,
        String email,
        String phone,
        boolean active,
        Set<String> roles,
        Instant createdAt) {
}
