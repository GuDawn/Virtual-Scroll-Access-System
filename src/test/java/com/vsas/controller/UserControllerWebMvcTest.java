package com.vsas.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vsas.config.TestSecurityConfig;
import com.vsas.dto.ChangePasswordRequestDto;
import com.vsas.dto.LoginRequestDto;
import com.vsas.dto.RegisterRequestDto;
import com.vsas.dto.UserDto;
import com.vsas.entity.User;
import com.vsas.service.UserService;
import com.vsas.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import com.vsas.config.CustomUserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = UserController.class,
        excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration.class,
                org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class
        })
@Import(TestSecurityConfig.class)
class UserControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @MockBean
    private AuthenticationManager authenticationManager;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    // No extra beans

    private User generalUser;
    private User adminUser;

    @BeforeEach
    void init() {
        generalUser = new User();
        generalUser.setId(1L);
        generalUser.setUsername("user");
        generalUser.setUserType("GENERAL");

        adminUser = new User();
        adminUser.setId(2L);
        adminUser.setUsername("admin");
        adminUser.setUserType("ADMIN");
    }

    @Test
    void registerUser_createsAndReturnsDto() throws Exception {
        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setUsername("new"); dto.setPassword("Password1A"); dto.setEmail("n@a");

        User saved = new User(); saved.setId(10L); saved.setUsername("new"); saved.setEmail("n@a");
        when(userService.registerUser(any(User.class))).thenReturn(saved);

        mockMvc.perform(post("/api/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.username").value("new"))
                .andExpect(jsonPath("$.email").value("n@a"));
    }

    @Test
    void authenticateUser_success_returnsTokenPayload() throws Exception {
        var request = new com.vsas.dto.auth.AuthenticationRequestDto();
        request.setUsername("user"); request.setPassword("p");

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken("user", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        UserDetails details = new org.springframework.security.core.userdetails.User("user", "p", List.of());
        when(userDetailsService.loadUserByUsername("user")).thenReturn(details);
        when(jwtUtil.generateToken(details)).thenReturn("token123");
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));

        mockMvc.perform(post("/api/users/authenticate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token123"))
                .andExpect(jsonPath("$.username").value("user"))
                .andExpect(jsonPath("$.userType").value("GENERAL"));
    }

    @Test
    void authenticateUser_invalid_returns401() throws Exception {
        var request = new com.vsas.dto.auth.AuthenticationRequestDto();
        request.setUsername("user"); request.setPassword("bad");

        when(authenticationManager.authenticate(any(Authentication.class))).thenThrow(new RuntimeException("Bad creds"));

        mockMvc.perform(post("/api/users/authenticate")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginUser_success_returnsToken() throws Exception {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setUsername("user"); dto.setPassword("p");

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken("user", null, List.of()));
        UserDetails details = new org.springframework.security.core.userdetails.User("user", "p", List.of());
        when(userDetailsService.loadUserByUsername("user")).thenReturn(details);
        when(jwtUtil.generateToken(details)).thenReturn("tok");
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));

        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"))
                .andExpect(jsonPath("$.userType").value("GENERAL"));
    }

    @Test
    void loginUser_userNotFound_returns401() throws Exception {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setUsername("user"); dto.setPassword("p");
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken("user", null, List.of()));
        UserDetails details = new org.springframework.security.core.userdetails.User("user", "p", List.of());
        when(userDetailsService.loadUserByUsername("user")).thenReturn(details);
        when(jwtUtil.generateToken(details)).thenReturn("tok");
        when(userService.findByUsername("user")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createGuestUser_success_returnsTokenAndInfo() throws Exception {
        User guest = new User(); guest.setId(9L); guest.setUsername("guest_1"); guest.setUserType("GUEST");
        when(userService.createGuestUser()).thenReturn(guest);
        UserDetails details = new org.springframework.security.core.userdetails.User("guest_1", "p", List.of());
        when(userDetailsService.loadUserByUsername("guest_1")).thenReturn(details);
        when(jwtUtil.generateToken(details)).thenReturn("gTok");

        mockMvc.perform(post("/api/users/guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("gTok"))
                .andExpect(jsonPath("$.username").value("guest_1"))
                .andExpect(jsonPath("$.userType").value("GUEST"));
    }

    @Test
    void createGuestUser_failure_returns500() throws Exception {
        when(userService.createGuestUser()).thenThrow(new RuntimeException("x"));
        mockMvc.perform(post("/api/users/guest")).andExpect(status().isInternalServerError());
    }

    @Test
    @WithMockUser(username = "admin")
    void getAllUsers_asAdmin_returnsList() throws Exception {
        when(userService.findByUsername("admin")).thenReturn(Optional.of(adminUser));
        User u1 = new User(); u1.setId(1L); u1.setUsername("u1");
        when(userService.getAllUsers()).thenReturn(List.of(u1));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("u1"));
    }

    @Test
    @WithMockUser(username = "user")
    void getAllUsers_asNonAdmin_forbidden() throws Exception {
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));
        mockMvc.perform(get("/api/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user")
    void updateUser_self_allowsUpdate() throws Exception {
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));
        User updated = new User(); updated.setId(1L); updated.setEmail("e");
        when(userService.updateUserProfile(eq(1L), any(User.class))).thenReturn(updated);

        UserDto patch = new UserDto(); patch.setEmail("e");
        mockMvc.perform(put("/api/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(patch)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("e"));
    }

    @Test
    @WithMockUser(username = "user")
    void updateUser_otherUser_forbidden() throws Exception {
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));
        UserDto patch = new UserDto(); patch.setEmail("e");
        mockMvc.perform(put("/api/users/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(patch)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin")
    void deleteUser_asAdmin_noContent() throws Exception {
        when(userService.findByUsername("admin")).thenReturn(Optional.of(adminUser));
        mockMvc.perform(delete("/api/users/9")).andExpect(status().isNoContent());
        verify(userService).deleteUser(9L);
    }

    @Test
    @WithMockUser(username = "user")
    void deleteUser_asNonAdmin_forbidden() throws Exception {
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));
        mockMvc.perform(delete("/api/users/9")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user")
    void changePassword_self_ok_andBadOldPassword() throws Exception {
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));
        ChangePasswordRequestDto req = new ChangePasswordRequestDto(); req.setOldPassword("old"); req.setNewPassword("new");

        mockMvc.perform(post("/api/users/1/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
        verify(userService).changePassword(1L, "old", "new");

        doThrow(new IllegalArgumentException("Incorrect old password."))
                .when(userService).changePassword(1L, "old", "new");

        mockMvc.perform(post("/api/users/1/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "user")
    void getProfile_authenticated_returnsCurrentUser() throws Exception {
        generalUser.setEmail("x@y");
        when(userService.findByUsername("user")).thenReturn(Optional.of(generalUser));
        mockMvc.perform(get("/api/users/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user"))
                .andExpect(jsonPath("$.email").value("x@y"));
    }
}
