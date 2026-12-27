package com.example.HelpDeskManagementSystem.role.service;


import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.role.repository.RoleRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoleService {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;

    public RoleEntity findById(Long id) {
        return roleRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Role not found"));
    }

    public RoleEntity findByCode(String code) {
        return roleRepository.findByCode(code).orElseThrow(() -> new EntityNotFoundException("Role not found"));
    }

    @Transactional
    public void assignRole(Long userId, String roleCode) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (!user.isActive())
            throw new IllegalStateException("Cannot assign role to inactive user");

        RoleEntity role = findByCode(roleCode);

        user.getRoles().add(role);
        userRepository.save(user);
    }

    @Transactional
    public void removeRole(Long userId, String roleCode) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        RoleEntity role = findByCode(roleCode);

        if (!user.getRoles().contains(role))
            throw new IllegalStateException("User does not have role " + role);

        if ("REQUESTER".equals(roleCode) && user.getRoles().size() == 1)
            throw new IllegalStateException("Cannot remove the only role assigned to user");

        user.getRoles().remove(role);
        userRepository.save(user);
    }

}
