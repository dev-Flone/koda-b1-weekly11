package com.example.HelpDeskManagementSystem.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(

        @NotBlank(message = "Code is required") @Size(max = 50) String code,

        @NotBlank(message = "Name is required") @Size(max = 150) String name,

        @Size(max = 255) String description,

        @NotNull(message = "Support team ID is required") @Positive Long supportTeamId,

        Boolean requiresApproval
) {

    public CreateCategoryRequest(String code, String name, String description, Long supportTeamId) {
        this(code, name, description, supportTeamId, false);
    }
}
