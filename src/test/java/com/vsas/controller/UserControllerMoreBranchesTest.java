package com.vsas.controller;

import com.vsas.dto.RegisterRequestDto;
import com.vsas.dto.UserDto;
import com.vsas.entity.User;
import com.vsas.service.UserService;
import com.vsas.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserControllerMoreBranchesTest {

    private UserService userService;
    private AuthenticationManager authenticationManager;
    private JwtUtil jwt;
    private com.vsas.config.CustomUserDetailsService uds;
    private UserController controller;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        authenticationManager = mock(AuthenticationManager.class);
        jwt = mock(JwtUtil.class);
        uds = mock(com.vsas.config.CustomUserDetailsService.class);
        controller = new UserController(userService, authenticationManager, jwt, uds);
    }

    @Test
    void uploadProfilePhoto_nullContentType_returns400() {
        User u = new User(); u.setId(7L); u.setUserType("GENERAL"); u.setUsername("u");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        MockMultipartFile mf = new MockMultipartFile("file", "photo", null, new byte[]{1,2});
        ResponseEntity<?> resp = controller.uploadProfilePhoto(7L, mf, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(400, resp.getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_internalError_returns500() throws Exception {
        User u = new User(); u.setId(7L); u.setUserType("GENERAL"); u.setUsername("u");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));

        // MultipartFile that throws IOException on getInputStream
        org.springframework.web.multipart.MultipartFile faulty = new org.springframework.web.multipart.MultipartFile() {
            public String getName() { return "file"; }
            public String getOriginalFilename() { return "x.png"; }
            public String getContentType() { return "image/png"; }
            public boolean isEmpty() { return false; }
            public long getSize() { return 10; }
            public byte[] getBytes() { return new byte[0]; }
            public java.io.InputStream getInputStream() throws java.io.IOException { throw new java.io.IOException("boom"); }
            public void transferTo(java.io.File dest) { }
        };
        ResponseEntity<?> resp = controller.uploadProfilePhoto(7L, faulty, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(500, resp.getStatusCode().value());
    }

    @Test
    void getUserPhoto_contentTypeNull_defaultsToOctetStream() throws Exception {
        User target = new User(); target.setId(3L); target.setUsername("t");
        java.nio.file.Path f = java.nio.file.Files.createTempFile("unknown", ".blob");
        target.setProfilePhotoPath(f.toString());
        when(userService.findById(3L)).thenReturn(Optional.of(target));

        ResponseEntity<?> resp = controller.getUserPhoto(3L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        assertTrue(resp.getHeaders().getFirst("Content-Type").contains("application/octet-stream"));
        try { java.nio.file.Files.deleteIfExists(f); } catch (Exception ignored) {}
    }
}
