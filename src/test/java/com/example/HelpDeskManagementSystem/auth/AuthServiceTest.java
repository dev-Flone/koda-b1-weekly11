package com.example.HelpDeskManagementSystem.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import com.example.HelpDeskManagementSystem.auth.dto.AuthResponse;
import com.example.HelpDeskManagementSystem.auth.dto.LoginRequest;
import com.example.HelpDeskManagementSystem.auth.dto.RegisterRequest;
import com.example.HelpDeskManagementSystem.auth.dto.UserResponse;
import com.example.HelpDeskManagementSystem.auth.service.AuthService;
import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.config.JwtProperties;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.role.repository.RoleRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private AuditLogService auditLogService;

    private AuthService authService;

    private JwtProperties jwtProperties;

    private RoleEntity requesterRole;

    private UserEntity user;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties(
                "helpdesk-management-system",
                "helpdesk-api",
                "test-secret-key-for-hs256-minimun-32-bytes",
                3600);

        authService = new AuthService(
                userRepository,
                roleRepository,
                passwordEncoder,
                authenticationManager,
                jwtEncoder,
                jwtProperties,
                auditLogService);

        requesterRole = new RoleEntity();
        requesterRole.setCode("REQUESTER");

        user = new UserEntity();
        user.setUsername("johndoe");
        user.setEmployeeNumber("EMP-001");
        user.setFullName("John Doe");
        user.setEmail("john@example.com");
        user.setPhone("08123456789");
        user.setPasswordHash("encoded-password");
        user.setActive(true);
        user.setRoles(new HashSet<>(Set.of(requesterRole)));
    }

    @Test
    void register_ShouldCreateRequester_WhenRequestIsValid() {
        RegisterRequest request = new RegisterRequest(
                "johndoe",
                "John Doe",
                null,
                "john@example.com",
                "08123456789",
                "password123");

        when(userRepository.existsByUsername("johndoe")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(userRepository.existsByEmployeeNumber(any(String.class))).thenReturn(false);

        when(roleRepository.findByCode("REQUESTER")).thenReturn(Optional.of(requesterRole));
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");

        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = authService.register(request);

        assertEquals("johndoe", response.username());
        assertEquals("John Doe", response.fullName());
        assertEquals("john@example.com", response.email());
        assertTrue(response.employeeNumber().matches("EMP-[A-F0-9]{32}"));
        assertTrue(response.roles().contains("REQUESTER"));

        verify(passwordEncoder).encode("password123");
        verify(userRepository).existsByEmployeeNumber(any(String.class));
        verify(userRepository).save(any(UserEntity.class));
    }

    @Test
    void register_ShouldThrowException_WhenUsernameAlreadyExists() {

        RegisterRequest request = new RegisterRequest(
                "johndoe",
                "John Doe",
                null,
                "john@example.com",
                null,
                "password123");

        when(userRepository.existsByUsername("johndoe")).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(UserEntity.class));
    }

    @Test
    void login_ShouldReturnAuthResponse_WhenCredentialsAreValid() {

        LoginRequest request = new LoginRequest(
                "johndoe",
                "password123");

        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated("johndoe", null, List.of());

        Instant now = Instant.now();

        Jwt jwt = Jwt.withTokenValue("generated-jwt-token")
                .header("alg", "HS256")
                .subject("johndoe")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .build();

        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);

        when(userRepository.findByUsername("johndoe")).thenReturn(Optional.of(user));

        when(jwtEncoder.encode(any())).thenReturn(jwt);

        AuthResponse response = authService.login(request);

        assertEquals("generated-jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600, response.expiresIn());
        assertEquals("johndoe", response.user().username());

        verify(authenticationManager).authenticate(any(Authentication.class));
    }

    @Test
    void getCurrentUser_ShouldReturnUser_WhenUserExists() {

        when(userRepository.findByUsername("johndoe")).thenReturn(Optional.of(user));

        UserResponse response = authService.getCurrentUser("johndoe");

        assertEquals("johndoe", response.username());
        assertEquals("John Doe", response.fullName());
        assertTrue(response.roles().contains("REQUESTER"));
    }

    @Test
    void getCurrentUser_ShouldThrowException_WhenUserDoesNotExists() {

        when(userRepository.findByUsername("unkonwn")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.getCurrentUser("unknown"));
    }
}
