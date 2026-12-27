package com.example.HelpDeskManagementSystem.role.controller;


import com.example.HelpDeskManagementSystem.role.service.UserRoleService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.HelpDeskManagementSystem.role.dto.UpdateUserRolesRequest;
import com.example.HelpDeskManagementSystem.role.dto.UserRoleResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserRoleController {

    private final UserRoleService userRoleService;

    @GetMapping("/{userId}/roles")
    public ResponseEntity<UserRoleResponse> findUserRoles(@PathVariable Long userId) {

        return ResponseEntity.ok(userRoleService.findUserRoles(userId));
    }

    @PutMapping("/{userId}/roles")
    public ResponseEntity<UserRoleResponse> updateUserRoles(@PathVariable Long userId,
            @Valid @RequestBody UpdateUserRolesRequest request) {

        return ResponseEntity.ok(userRoleService.updateUserRoles(userId, request));
    }
}
