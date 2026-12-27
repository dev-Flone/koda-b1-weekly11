package com.example.HelpDeskManagementSystem.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public void activate(Long userId) {
        findUser(userId).setActive(true);
    }

    @Transactional
    public void deactivate(Long userId) {
        UserEntity user = findUser(userId);
        boolean administrator = user.getRoles().stream()
                .anyMatch(role -> "ADMIN".equalsIgnoreCase(role.getCode()));
        if (administrator && user.isActive() && userRepository.countActiveUserWithRole("ADMIN") <= 1) {
            throw new BusinessRuleException("The last active administrator cannot be deactivated");
        }
        user.setActive(false);
    }

    private UserEntity findUser(Long userId) {
        return userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
    }
}
