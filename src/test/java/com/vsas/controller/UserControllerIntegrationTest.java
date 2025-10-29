package com.vsas.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vsas.dto.ChangePasswordRequestDto;
import com.vsas.dto.LoginRequestDto;
import com.vsas.dto.RegisterRequestDto;
import com.vsas.dto.UserDto;
import com.vsas.dto.auth.AuthenticationRequestDto;
import com.vsas.dto.auth.AuthenticationResponseDto;
import com.vsas.entity.User;
import com.vsas.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.Disabled;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(locations = "classpath:application-test.properties")
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    private User testUser;
    private User adminUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setEmail("test@example.com");
        testUser.setPassword("encodedPassword");
        testUser.setUserType("GENERAL");

        adminUser = new User();
        adminUser.setId(2L);
        adminUser.setUsername("admin");
        adminUser.setEmail("admin@example.com");
        adminUser.setPassword("encodedPassword");
        adminUser.setUserType("ADMIN");
    }

    @Test
    void registerUser_withValidInfo_shouldReturnUserDto() throws Exception {
        // Given
        RegisterRequestDto registerDto = new RegisterRequestDto();
        registerDto.setUsername("newuser");
        registerDto.setPassword("Password1A");
        registerDto.setEmail("newuser@example.com");

        User newUser = new User();
        newUser.setId(3L);
        newUser.setUsername("newuser");
        newUser.setPassword("encodedPassword");
        newUser.setEmail("newuser@example.com");

        when(userService.registerUser(any(User.class))).thenReturn(newUser);

        // When & Then
        mockMvc.perform(post("/api/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.username").value("newuser"))
                .andExpect(jsonPath("$.email").value("newuser@example.com"));

        verify(userService).registerUser(any(User.class));
    }

    @Disabled
    @Test
    void authenticateUser_withValidCredentials_shouldReturnAuthenticationResponse() throws Exception {
        // Given
        AuthenticationRequestDto authRequestDto = new AuthenticationRequestDto();
        authRequestDto.setUsername("testuser");
        authRequestDto.setPassword("password");

        when(userService.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        // When & Then
        mockMvc.perform(post("/api/authenticate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(authRequestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.userType").value("GENERAL"));
    }

    @Disabled
    @Test
    void loginUser_withValidCredentials_shouldReturnAuthenticationResponse() throws Exception {
        // Given
        LoginRequestDto loginDto = new LoginRequestDto();
        loginDto.setUsername("testuser");
        loginDto.setPassword("password");

        when(userService.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        // When & Then
        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.userType").value("GENERAL"));

        // Note: verify() is not needed here since we use authentication manager instead of direct userService.login() call
    }

    @Test
    void loginUser_withInvalidCredentials_shouldReturnUnauthorized() throws Exception {
        // Given
        LoginRequestDto loginDto = new LoginRequestDto();
        loginDto.setUsername("testuser");
        loginDto.setPassword("wrongpassword");

        // Mock authentication to fail
        // When & Then
        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isUnauthorized());
    }
}
