package com.example.HelpDeskManagementSystem.role.service;


import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.role.repository.RoleRepository;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.role.dto.UpdateUserRolesRequest;
import com.example.HelpDeskManagementSystem.role.dto.UserRoleResponse;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserRoleService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogService auditLogService;
    private final CurrentUserService currentUserService;

    @Transactional
    public UserRoleResponse updateUserRoles(Long userId, UpdateUserRolesRequest request) {

        UserEntity user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        Set<String> roleCodes = request.roles().stream()
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());

        if (roleCodes.contains(""))
            throw new BusinessRuleException("Role code cannot be blank");

        Set<RoleEntity> roles = new HashSet<>(roleRepository.findByCodeIn(roleCodes));

        if (roles.size() != roleCodes.size()) {

            Set<String> existingCodes = roles.stream()
                    .map(RoleEntity::getCode)
                    .collect(Collectors.toSet());

            Set<String> unknownCodes = new HashSet<>();
            unknownCodes.addAll(roleCodes);
            unknownCodes.removeAll(existingCodes);

            throw new BusinessRuleException("Unknown role codes: " + unknownCodes);
        }

        boolean currentlyAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getCode().equals("ADMIN"));

        boolean willRemainAdmin = roles.stream()
                .anyMatch(role -> role.getCode().equals("ADMIN"));

        if (currentlyAdmin && !willRemainAdmin && user.isActive()) {

            long activeAdmins = userRepository.countActiveUserWithRole("ADMIN");

            if (activeAdmins <= 1)
                throw new BusinessRuleException("Cannot remove the last active ADMIN role");
        }

        user.setRoles(roles);

        UserEntity saved = userRepository.saveAndFlush(user);
        auditLogService.recordInTransaction(
                currentUserService.getCurrentActor(), "USER_ROLE_CHANGED", "USER", String.valueOf(saved.getId()));

        return toResponse(saved);
    }

    public UserRoleResponse findUserRoles(Long userId) {

        UserEntity user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        return toResponse(user);
    }

    // Helper
    private UserRoleResponse toResponse(UserEntity user) {

        Set<String> roleCodes = user.getRoles().stream()
                .map(RoleEntity::getCode)
                .collect(Collectors.toCollection(TreeSet::new));

        return new UserRoleResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                roleCodes);
    }
}
