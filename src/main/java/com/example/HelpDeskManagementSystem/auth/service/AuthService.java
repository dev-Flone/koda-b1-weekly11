package com.example.HelpDeskManagementSystem.auth.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import com.example.HelpDeskManagementSystem.auth.dto.AuthResponse;
import com.example.HelpDeskManagementSystem.auth.dto.LoginRequest;
import com.example.HelpDeskManagementSystem.auth.dto.RegisterRequest;
import com.example.HelpDeskManagementSystem.auth.dto.UserResponse;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.config.JwtProperties;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.role.repository.RoleRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final static String DEFAULT_ROLE = "REQUESTER";
    @Value("${app.security.registration-enabled:true}")
    private boolean registrationEnabled = true;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final AuditLogService auditLogService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (!registrationEnabled)
            throw new AccessDeniedException("Self-registration is disabled");

        String username = request.username().trim();
        String email = request.email().trim();

        if (userRepository.existsByUsername(username))
            throw new BusinessRuleException("Username is already registered");

        if (userRepository.existsByEmail(email))
            throw new BusinessRuleException("Email is already registered");

        RoleEntity requesterRole = roleRepository.findByCode(DEFAULT_ROLE)
                .orElseThrow(() -> new ResourceNotFoundException("Default role REQUESTER was not found"));

        UserEntity user = new UserEntity();

        user.setUsername(username);
        String employeeNumber = normalize(request.employeeNumber());
        if (employeeNumber != null && userRepository.existsByEmployeeNumber(employeeNumber))
            throw new BusinessRuleException("Employee number is already registered");
        user.setEmployeeNumber(employeeNumber == null ? generateEmployeeNumber() : employeeNumber);
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(normalize(request.phone()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);
        user.getRoles().add(requesterRole);

        UserEntity saved = userRepository.save(user);

        return toUserResponse(saved);
    }

    private String generateEmployeeNumber() {
        String employeeNumber;
        do {
            employeeNumber = "EMP-" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        } while (userRepository.existsByEmployeeNumber(employeeNumber));
        return employeeNumber;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserEntity user;
        try {
            var authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(),
                            request.password()));
            user = userRepository.findByUsername(authentication.getName())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        } catch (AuthenticationException ex) {
            auditLogService.record(null, "LOGIN_FAILED", "USER", null);
            throw ex;
        }

        if (!user.isActive()) {
            auditLogService.record(user.getId(), "LOGIN_FAILED", "USER", String.valueOf(user.getId()));
            throw new BusinessRuleException("Account is inactive");
        }

        auditLogService.record(user.getId(), "LOGIN_SUCCESS", "USER", String.valueOf(user.getId()));
        return generateToken(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String username) {

        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!user.isActive())
            throw new BusinessRuleException("Account is inactive");

        return toUserResponse(user);
    }

    // Helper
    private AuthResponse generateToken(UserEntity user) {

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(jwtProperties.expiration());

        List<String> roles = user.getRoles()
                .stream()
                .map(RoleEntity::getCode)
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.getUsername())
                .audience(List.of(jwtProperties.audience()))
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new AuthResponse(
                token,
                "Bearer",
                jwtProperties.expiration(),
                toUserResponse(user));
    }

    private UserResponse toUserResponse(UserEntity user) {

        Set<String> roles = user.getRoles()
                .stream()
                .map(RoleEntity::getCode)
                .collect(Collectors.toSet());

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmployeeNumber(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                roles);
    }

    private String normalize(String value) {

        if (value == null || value.isBlank())
            return null;

        return value.trim();
    }
}
