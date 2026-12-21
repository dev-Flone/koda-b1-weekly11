package com.example.HelpDeskManagementSystem.auth.dto;

import java.util.Set;

public record UserResponse(

                Long id,
                String username,
                String employeeNumber,
                String fullName,
                String email,
                String phone,
                Set<String> roles) {

}
