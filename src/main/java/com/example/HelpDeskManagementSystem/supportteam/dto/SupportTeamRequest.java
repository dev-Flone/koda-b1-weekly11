package com.example.HelpDeskManagementSystem.supportteam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportTeamRequest(

        @NotBlank(message = "Support team code is required") @Size(max = 50, message = "Code must not exceed 50 characters") String code,

        @NotBlank(message = "Support team name is required") @Size(max = 150, message = "Name must not exceed 150 characters") String name,

        @Size(max = 255, message = "Description must not exceed 255 characters") String description) {

}
