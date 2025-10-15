package com.vsas.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vsas.dto.UserDto;
import com.vsas.entity.User;
import com.vsas.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class GuestUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    void createGuestUser_shouldReturnUserDto() throws Exception {
        // Given
        User guestUser = new User();
        guestUser.setId(999L);
        guestUser.setUsername("guest_1234567890");
        guestUser.setEmail("guest_1234567890@vsas.local");
        guestUser.setFullName("Guest User");
        guestUser.setUserType("GUEST");

        when(userService.createGuestUser()).thenReturn(guestUser);

        // When & Then
        mockMvc.perform(post("/api/users/guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(999))
                .andExpect(jsonPath("$.username").value(guestUser.getUsername()))
                .andExpect(jsonPath("$.email").value(guestUser.getEmail()))
                .andExpect(jsonPath("$.fullName").value(guestUser.getFullName()))
                .andExpect(jsonPath("$.userType").value("GUEST"));
    }

    @Test
    void createGuestUser_failure_shouldReturnInternalServerError() throws Exception {
        // Given
        when(userService.createGuestUser()).thenThrow(new RuntimeException("Failed to create guest user"));

        // When & Then
        mockMvc.perform(post("/api/users/guest"))
                .andExpect(status().isInternalServerError());
    }
}