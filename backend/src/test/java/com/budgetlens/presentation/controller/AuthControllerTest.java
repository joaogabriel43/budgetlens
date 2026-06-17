package com.budgetlens.presentation.controller;

import com.budgetlens.application.dto.AuthResponse;
import com.budgetlens.application.dto.LoginRequest;
import com.budgetlens.application.dto.RegisterRequest;
import com.budgetlens.application.exception.BudgetLensException;
import com.budgetlens.application.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;

@DisplayName("AuthController")
@WebMvcTest(controllers = AuthController.class, excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class})
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean  private AuthService authService;
    @MockBean  private com.budgetlens.infrastructure.security.JwtUtil jwtUtil;

    private static final String JWT = "eyJhbGciOiJIUzI1NiJ9.test.token";
    private static final UUID   USER_ID = UUID.randomUUID();

    @Test
    @DisplayName("POST /api/auth/register — 201 Created com token JWT")
    void register_validRequest_returns201WithToken() throws Exception {
        RegisterRequest request = new RegisterRequest("joao@example.com", "senha123");
        AuthResponse response = new AuthResponse(JWT, USER_ID, "joao@example.com");

        when(authService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value(JWT))
                .andExpect(jsonPath("$.email").value("joao@example.com"));
    }

    @Test
    @DisplayName("POST /api/auth/register — 422 quando email já existe")
    void register_emailAlreadyExists_returns400() throws Exception {
        RegisterRequest request = new RegisterRequest("existente@example.com", "senha123");
        when(authService.register(any())).thenThrow(new BudgetLensException("Email já cadastrado"));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("POST /api/auth/register — 400 quando request body inválido (email vazio)")
    void register_invalidEmail_returns400() throws Exception {
        RegisterRequest request = new RegisterRequest("nao-e-email", "senha123");

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/auth/login — 200 OK com token JWT")
    void login_validCredentials_returns200WithToken() throws Exception {
        LoginRequest request = new LoginRequest("joao@example.com", "senha123");
        AuthResponse response = new AuthResponse(JWT, USER_ID, "joao@example.com");

        when(authService.login(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(JWT))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()));
    }

    @Test
    @DisplayName("POST /api/auth/login — 4xx quando credenciais inválidas")
    void login_wrongPassword_returns4xx() throws Exception {
        LoginRequest request = new LoginRequest("joao@example.com", "senha-errada");
        when(authService.login(any())).thenThrow(new BudgetLensException("Credenciais inválidas"));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is4xxClientError());
    }
}
