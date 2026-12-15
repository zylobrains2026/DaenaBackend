package com.daena.backend.controller;

import com.daena.backend.dto.LoginRequest;
import com.daena.backend.dto.LoginResponse;
import com.daena.backend.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController — Standalone MockMvc Tests")
class AuthControllerTest {

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    AuthService authService;

    @InjectMocks
    AuthController authController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
    }

    @Test
    @DisplayName("POST /api/auth/login — valid credentials returns 200 with token")
    void login_validCredentials_returns200() throws Exception {
        LoginRequest req = new LoginRequest("admin@ecommerce.com", "admin123");

        LoginResponse resp = new LoginResponse();
        resp.setToken("mock.jwt.token");
        resp.setEmail("admin@ecommerce.com");

        when(authService.login(any(LoginRequest.class))).thenReturn(resp);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("mock.jwt.token"))
            .andExpect(jsonPath("$.email").value("admin@ecommerce.com"));
    }

    @Test
    @DisplayName("POST /api/auth/login — wrong credentials returns 400")
    void login_wrongCredentials_returns400() throws Exception {
        LoginRequest req = new LoginRequest("user@example.com", "wrongpassword");

        when(authService.login(any(LoginRequest.class)))
            .thenThrow(new RuntimeException("Invalid email or password"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/auth/login — service returns null body is still 200")
    void login_serviceReturnsNull_stillOk() throws Exception {
        LoginRequest req = new LoginRequest("a@b.com", "pass");

        when(authService.login(any(LoginRequest.class))).thenReturn(new LoginResponse());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());
    }
}
