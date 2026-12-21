package com.example.HelpDeskManagementSystem.supportteammember.dto;

import java.time.Instant;

public record SupportTeamMemberResponse(

        Long id,
        Long teamId,
        String teamCode,
        String teamName,
        Long userId,
        String username,
        String fullName,
        String memberRole,
        boolean active,
        Instant joinedAt,
        Instant updatedAt

) {

}
