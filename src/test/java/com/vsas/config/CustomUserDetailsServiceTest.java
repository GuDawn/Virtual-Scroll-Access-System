package com.vsas.config;

import com.vsas.entity.User;
import com.vsas.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {

    private CustomUserDetailsService service;
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        service = new CustomUserDetailsService();
        userRepository = mock(UserRepository.class);
        ReflectionTestUtils.setField(service, "userRepository", userRepository);
    }

    @Test
    void loadUserByUsername_returnsSpringUser() {
        User u = new User(); u.setUsername("u"); u.setPassword("p");
        when(userRepository.findByUsername("u")).thenReturn(Optional.of(u));
        var details = service.loadUserByUsername("u");
        assertEquals("u", details.getUsername());
        assertEquals("p", details.getPassword());
    }

    @Test
    void loadUserByUsername_notFound_throws() {
        when(userRepository.findByUsername("x")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("x"));
    }
}

