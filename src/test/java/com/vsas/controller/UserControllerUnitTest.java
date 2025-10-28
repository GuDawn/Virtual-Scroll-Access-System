package com.vsas.controller;

import com.vsas.config.CustomUserDetailsService;
import com.vsas.dto.ChangePasswordRequestDto;
import com.vsas.dto.RegisterRequestDto;
import com.vsas.dto.UserDto;
import com.vsas.entity.User;
import com.vsas.exception.ResourceNotFoundException;
import com.vsas.exception.UserAlreadyExistsException;
import com.vsas.service.UserService;
import com.vsas.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserControllerUnitTest {

    private UserService userService;
    private AuthenticationManager authenticationManager;
    private JwtUtil jwtUtil;
    private CustomUserDetailsService userDetailsService;
    private UserController controller;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        authenticationManager = mock(AuthenticationManager.class);
        jwtUtil = mock(JwtUtil.class);
        userDetailsService = mock(CustomUserDetailsService.class);
        controller = new UserController(userService, authenticationManager, jwtUtil, userDetailsService);
    }

    @Test
    void authenticateUser_unauthorizedOnBadCredentials() {
        var req = new com.vsas.dto.auth.AuthenticationRequestDto();
        req.setUsername("u"); req.setPassword("p");
        when(userService.findByUsername("u")).thenReturn(Optional.of(new User()));
        doThrow(new RuntimeException("bad")).when(authenticationManager).authenticate(any());
        assertEquals(401, controller.authenticateUser(req).getStatusCode().value());
    }

    @Test
    void authenticateUser_userNotFound_returns401() {
        var req = new com.vsas.dto.auth.AuthenticationRequestDto();
        req.setUsername("u"); req.setPassword("p");
        when(userService.findByUsername("u")).thenReturn(Optional.empty());
        assertEquals(401, controller.authenticateUser(req).getStatusCode().value());
    }

    @Test
    void updateUser_authChecks_andSuccess() {
        UserDto patch = new UserDto(); patch.setEmail("e");
        // unauthenticated
        assertEquals(401, controller.updateUser(1L, patch, null).getStatusCode().value());

        // user not found
        assertEquals(401, controller.updateUser(1L, patch, new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());

        // forbidden when other user
        User u = new User(); u.setId(2L); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.updateUser(1L, patch, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());

        // admin can update
        u.setUserType("ADMIN");
        User updated = new User(); updated.setId(1L); updated.setEmail("e");
        when(userService.updateUserProfile(eq(1L), any(User.class))).thenReturn(updated);
        ResponseEntity<UserDto> ok = controller.updateUser(1L, patch, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(200, ok.getStatusCode().value());
        assertEquals("e", ok.getBody().getEmail());
    }

    @Test
    void getAllUsers_requiresAdmin() {
        // unauthenticated
        assertEquals(401, controller.getAllUsers(null).getStatusCode().value());
        // user not found
        assertEquals(401, controller.getAllUsers(new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());
        // general forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.getAllUsers(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        // admin ok
        u.setUserType("ADMIN");
        when(userService.getAllUsers()).thenReturn(List.of(new User()));
        assertEquals(200, controller.getAllUsers(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
    }

    @Test
    void deleteUser_requiresAdmin() {
        // unauthenticated
        assertEquals(401, controller.deleteUser(1L, null).getStatusCode().value());
        // user not found
        assertEquals(401, controller.deleteUser(1L, new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());
        // general forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.deleteUser(1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        // admin ok
        u.setUserType("ADMIN");
        assertEquals(204, controller.deleteUser(1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        verify(userService).deleteUser(1L);
    }

    @Test
    void changePassword_authChecks_andBadRequest() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto(); dto.setOldPassword("o"); dto.setNewPassword("n");
        // unauthenticated
        assertEquals(401, controller.changePassword(1L, dto, null).getStatusCode().value());
        // current user not found
        assertEquals(401, controller.changePassword(1L, dto, new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());
        // forbidden when other user
        User u = new User(); u.setId(2L); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.changePassword(1L, dto, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        // admin ok, but bad request on illegal arg
        u.setUserType("ADMIN");
        doThrow(new IllegalArgumentException("Incorrect old password.")).when(userService).changePassword(1L, "o", "n");
        assertEquals(400, controller.changePassword(1L, dto, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
    }

    @Test
    void adminCreateUser_variousBranches() {
        RegisterRequestDto rq = new RegisterRequestDto(); rq.setUsername("x"); rq.setPassword("p"); rq.setEmail("e");
        // unauthenticated
        assertEquals(401, controller.adminCreateUser(null, rq, "GENERAL").getStatusCode().value());
        // current user not found
        assertEquals(401, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p"), rq, "GENERAL").getStatusCode().value());
        // forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), rq, "GENERAL").getStatusCode().value());
        // invalid desired type
        u.setUserType("ADMIN");
        assertEquals(400, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), rq, "INVALID").getStatusCode().value());
        // conflict on duplicate
        doThrow(new UserAlreadyExistsException("dup")).when(userService).registerUser(any(User.class));
        assertEquals(409, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), rq, "GENERAL").getStatusCode().value());
    }

    @Test
    void updateUserType_branches() {
        // unauthorized
        assertEquals(401, controller.updateUserType(null, 1L, "ADMIN").getStatusCode().value());
        // user not found
        assertEquals(401, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p"), 1L, "ADMIN").getStatusCode().value());
        // forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), 1L, "ADMIN").getStatusCode().value());
        // invalid desired type
        u.setUserType("ADMIN");
        assertEquals(400, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), 1L, "INVALID").getStatusCode().value());
        // not found handled
        doThrow(new ResourceNotFoundException("not found")).when(userService).updateUserType(99L, "ADMIN");
        assertEquals(404, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), 99L, "ADMIN").getStatusCode().value());
    }
}
