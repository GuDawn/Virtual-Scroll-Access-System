package com.vsas.controller;

import com.vsas.config.CustomUserDetailsService;
import com.vsas.dto.RegisterRequestDto;
import com.vsas.dto.UserDto;
import com.vsas.entity.User;
import com.vsas.exception.UserAlreadyExistsException;
import com.vsas.service.UserService;
import com.vsas.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserControllerExtraBranchesTest {

    private UserService userService;
    private AuthenticationManager authenticationManager;
    private JwtUtil jwt;
    private CustomUserDetailsService uds;
    private UserController controller;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        authenticationManager = mock(AuthenticationManager.class);
        jwt = mock(JwtUtil.class);
        uds = mock(CustomUserDetailsService.class);
        controller = new UserController(userService, authenticationManager, jwt, uds);
    }

    @Test
    void updateUser_whenDuplicateCustomId_conflict409() {
        User current = new User(); current.setId(1L); current.setUsername("u"); current.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(current));

        doThrow(new UserAlreadyExistsException("dup")).when(userService).updateUserProfile(eq(1L), any(User.class));
        UserDto patch = new UserDto(); patch.setCustomIdKey("X");
        ResponseEntity<UserDto> resp = controller.updateUser(1L, patch, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(409, resp.getStatusCode().value());
    }

    @Test
    void getCurrentUserPhoto_contentTypeNull_defaultsToOctetStream() throws Exception {
        User u = new User(); u.setId(1L); u.setUsername("u"); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        java.nio.file.Path blob = java.nio.file.Files.createTempFile("cur", ".blob");
        u.setProfilePhotoPath(blob.toString());

        ResponseEntity<?> resp = controller.getCurrentUserPhoto(new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        assertTrue(resp.getHeaders().getFirst("Content-Type").contains("application/octet-stream"));
        try { java.nio.file.Files.deleteIfExists(blob); } catch (Exception ignored) {}
    }
}

