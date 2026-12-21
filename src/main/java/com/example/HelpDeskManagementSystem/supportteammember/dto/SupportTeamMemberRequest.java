package com.example.HelpDeskManagementSystem.supportteammember.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SupportTeamMemberRequest(

        @NotNull(message = "User ID is required") Long userId,

        @NotBlank(message = "Member role is required") @Size(max = 30, message = "Member role must not exceed 30 characters") String memberRole) {

}
