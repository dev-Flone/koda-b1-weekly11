package com.example.HelpDeskManagementSystem.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Username is required") @Size(max = 100) String username,

        @Size(max = 100) String employeeNumber,

        @NotBlank(message = "Fullname is required") @Size(max = 150) String fullName,

        @NotBlank(message = "Email is required") @Email(message = "Email must be valid") @Size(max = 150) String email,

        @Size(max = 15) String phone,

        @NotBlank(message = "Password is required") @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters") String password) {

}
