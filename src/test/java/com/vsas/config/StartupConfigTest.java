package com.vsas.config;

import com.vsas.entity.User;
import com.vsas.repository.UserRepository;
import com.vsas.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.event.ApplicationReadyEvent;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StartupConfigTest {

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    private StartupConfig startupConfig;

    @BeforeEach
    void setUp() {
        startupConfig = new StartupConfig();
        startupConfig.setDependencies(userService, userRepository);
    }

    @Test
    void createAdminUserIfNotExists_withNoAdminUsers_shouldCreateAdminUser() {
        // Given
        User regularUser = new User();
        regularUser.setUserType("GENERAL");
        
        when(userRepository.findAll()).thenReturn(Arrays.asList(regularUser));
        
        User createdAdmin = new User();
        createdAdmin.setId(1L);
        createdAdmin.setUsername("admin");
        createdAdmin.setUserType("ADMIN");
        when(userService.registerUser(any(User.class))).thenReturn(createdAdmin);

        // When
        startupConfig.createAdminUserIfNotExists();

        // Then
        verify(userService).registerUser(any(User.class));
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userService).registerUser(userCaptor.capture());
        
        User capturedUser = userCaptor.getValue();
        assertEquals("admin", capturedUser.getUsername());
        assertEquals("admin@vsas.local", capturedUser.getEmail());
        assertEquals("ADMIN", capturedUser.getUserType());
    }

    @Test
    void createAdminUserIfNotExists_withExistingAdminUser_shouldNotCreateAdminUser() {
        // Given
        User adminUser = new User();
        adminUser.setUserType("ADMIN");
        
        when(userRepository.findAll()).thenReturn(Arrays.asList(adminUser));

        // When
        startupConfig.createAdminUserIfNotExists();

        // Then
        verify(userService, never()).registerUser(any(User.class));
    }

    @Test
    void createAdminUserIfNotExists_withMultipleUsersButNoAdmin_shouldCreateAdminUser() {
        // Given
        User user1 = new User();
        user1.setUserType("GENERAL");
        User user2 = new User();
        user2.setUserType("GENERAL");
        
        when(userRepository.findAll()).thenReturn(Arrays.asList(user1, user2));
        
        User createdAdmin = new User();
        createdAdmin.setId(1L);
        createdAdmin.setUsername("admin");
        createdAdmin.setUserType("ADMIN");
        when(userService.registerUser(any(User.class))).thenReturn(createdAdmin);

        // When
        startupConfig.createAdminUserIfNotExists();

        // Then
        verify(userService).registerUser(any(User.class));
    }

    @Test
    void createAdminUserIfNotExists_whenRepositoryFails_logsAndContinues() {
        when(userRepository.findAll()).thenThrow(new RuntimeException("DB down"));

        assertDoesNotThrow(() -> startupConfig.createAdminUserIfNotExists());
        verify(userService, never()).registerUser(any());
    }

    @Test
    void createAdminUserIfNotExists_whenRegisterFails_handlesException() {
        when(userRepository.findAll()).thenReturn(java.util.List.of());
        when(userService.registerUser(any(User.class))).thenThrow(new RuntimeException("failure"));

        assertDoesNotThrow(() -> startupConfig.createAdminUserIfNotExists());
        verify(userService).registerUser(any(User.class));
    }
}
