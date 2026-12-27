
package com.example.HelpDeskManagementSystem.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.HelpDeskManagementSystem.auth.dto.AuthResponse;
import com.example.HelpDeskManagementSystem.auth.dto.LoginRequest;
import com.example.HelpDeskManagementSystem.auth.dto.RegisterRequest;
import com.example.HelpDeskManagementSystem.auth.dto.UserResponse;
import com.example.HelpDeskManagementSystem.auth.controller.AuthController;
import com.example.HelpDeskManagementSystem.auth.service.AuthService;
import com.example.HelpDeskManagementSystem.config.CorsProperties;
import com.example.HelpDeskManagementSystem.config.JwtConfiguration;
import com.example.HelpDeskManagementSystem.config.JwtProperties;
import com.example.HelpDeskManagementSystem.config.SecurityConfig;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AuthController.class)
@ActiveProfiles("test")
@Import({
                AuthControllerTest.TestConfig.class,
                SecurityConfig.class,
                JwtConfiguration.class
})
class AuthControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockitoBean
        private AuthService authService;

        @TestConfiguration
        @EnableConfigurationProperties({ CorsProperties.class, JwtProperties.class })
        static class TestConfig {

        }

        @Test
        void register_ShouldReturnCreated_WhenRequestIsValid()
                        throws Exception {

                RegisterRequest request = new RegisterRequest(
                                "johndoe",
                                "EMP001",
                                "John Doe",
                                "john@example.com",
                                "08123456789",
                                "password123");

                UserResponse response = new UserResponse(
                                1L,
                                "johndoe",
                                "EMP001",
                                "John Doe",
                                "john@example.com",
                                "08123456789",
                                Set.of("REQUESTER"));

                when(authService.register(any(RegisterRequest.class)))
                                .thenReturn(response);

                mockMvc.perform(post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.username").value("johndoe"))
                                .andExpect(jsonPath("$.email").value("john@example.com"))
                                .andExpect(jsonPath("$.roles[0]").value("REQUESTER"));
        }

        @Test
        void register_ShouldReturnBadRequest_WhenRequestIsInvalid()
                        throws Exception {

                String invalidRequest = """
                                {
                                    "username": "",
                                    "fullName": "",
                                    "email": "invalid-email",
                                    "password": "123"
                                }
                                """;

                mockMvc.perform(post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidRequest))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void login_ShouldReturnOk_WhenCredentialsAreValid()
                        throws Exception {

                LoginRequest request = new LoginRequest(
                                "johndoe",
                                "password123");

                UserResponse user = new UserResponse(
                                1L,
                                "johndoe",
                                "EMP001",
                                "John Doe",
                                "john@example.com",
                                "08123456789",
                                Set.of("REQUESTER"));

                AuthResponse response = new AuthResponse(
                                "sample-access-token",
                                "Bearer",
                                3600,
                                user);

                when(authService.login(any(LoginRequest.class)))
                                .thenReturn(response);

                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.accessToken")
                                                .value("sample-access-token"))
                                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                                .andExpect(jsonPath("$.expiresIn").value(3600))
                                .andExpect(jsonPath("$.user.username").value("johndoe"));
        }

        @Test
        void login_ShouldReturnBadRequest_WhenRequestIsInvalid()
                        throws Exception {

                String invalidRequest = """
                                {
                                    "username": "",
                                    "password": ""
                                }
                                """;

                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidRequest))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void currentUser_ShouldReturnOk_WhenAuthenticated()
                        throws Exception {

                UserResponse response = new UserResponse(
                                1L,
                                "johndoe",
                                "EMP001",
                                "John Doe",
                                "john@example.com",
                                "08123456789",
                                Set.of("REQUESTER"));

                when(authService.getCurrentUser("johndoe"))
                                .thenReturn(response);

                mockMvc.perform(get("/api/auth/me")
                                .with(jwt().jwt(token -> token.subject("johndoe"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.username").value("johndoe"))
                                .andExpect(jsonPath("$.fullName").value("John Doe"));
        }

        @Test
        void currentUser_ShouldReturnUnauthorized_WhenNotAuthenticated() throws Exception {

                mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        }

        @Test
        void currentUser_ShouldReturnUnauthorized_WhenTokenIsInvalid() throws Exception {

                mockMvc.perform(get("/api/auth/me")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                                .andExpect(status().isUnauthorized());
        }
}
