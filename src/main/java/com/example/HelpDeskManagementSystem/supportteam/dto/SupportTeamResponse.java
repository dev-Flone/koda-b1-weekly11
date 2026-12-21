package com.example.HelpDeskManagementSystem.supportteam.dto;

import java.time.Instant;

public record SupportTeamResponse(

        Long id,
        String code,
        String name,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

}
