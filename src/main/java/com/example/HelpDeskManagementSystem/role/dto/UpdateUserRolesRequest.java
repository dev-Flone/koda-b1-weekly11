package com.example.HelpDeskManagementSystem.role.dto;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record UpdateUserRolesRequest(

        @NotEmpty(message = "At least one role is required") Set<@NotBlank(message = "Role code cannot be blank") String> roles) {

}
