package com.example.HelpDeskManagementSystem.user.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public UserEntity getCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {
            throw new AccessDeniedException("Authentication is required");
        }
        UserEntity actor = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated User not found"));
        if (!actor.isActive()) {
            throw new AccessDeniedException("Inactive users cannot access the application");
        }
        return actor;
    }

    public Long getCurrentActorIdOrNull() {
        try {
            return getCurrentActor().getId();
        } catch (AccessDeniedException | ResourceNotFoundException ex) {
            return null;
        }
    }
}
