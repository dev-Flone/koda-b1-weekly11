package com.example.HelpDeskManagementSystem.role.dto;

import java.util.Set;

public record UserRoleResponse(

        Long userId,
        String username,
        String fullName,
        Set<String> roles) {

}
