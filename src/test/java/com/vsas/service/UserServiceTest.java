package com.vsas.service;

import com.vsas.entity.User;
import com.vsas.exception.ResourceNotFoundException;
import com.vsas.exception.UserAlreadyExistsException;
import com.vsas.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Test
    void registerUser_withValidUserInfo_shouldCreateUser() {
        // Given
        User user = new User();
        user.setUsername("testuser");
        user.setPassword("password");
        user.setEmail("test@example.com");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        User result = userService.registerUser(user);

        // Then
        assertEquals("testuser", result.getUsername());
        assertEquals("encodedPassword", result.getPassword());
        assertEquals("test@example.com", result.getEmail());
        assertEquals("GENERAL", result.getUserType());

        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("password");
    }

    @Test
    void registerUser_withExistingUsername_shouldThrowException() {
        // Given
        User user = new User();
        user.setUsername("existingUser");
        user.setPassword("password");
        user.setEmail("new@example.com");

        when(userRepository.findByUsername("existingUser")).thenReturn(Optional.of(new User()));

        // When & Then
        assertThrows(UserAlreadyExistsException.class, () -> {
            userService.registerUser(user);
        });

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUser_withExistingEmail_shouldThrowException() {
        // Given
        User user = new User();
        user.setUsername("newUser");
        user.setPassword("password");
        user.setEmail("existing@example.com");

        when(userRepository.findByUsername("newUser")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("existing@example.com")).thenReturn(Optional.of(new User()));

        // When & Then
        assertThrows(UserAlreadyExistsException.class, () -> {
            userService.registerUser(user);
        });

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_withValidCredentials_shouldReturnUser() {
        // Given
        User user = new User();
        user.setUsername("testuser");
        user.setPassword("encodedPassword");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encodedPassword")).thenReturn(true);

        // When
        Optional<User> result = userService.login("testuser", "password");

        // Then
        assertTrue(result.isPresent());
        assertEquals("testuser", result.get().getUsername());
    }

    @Test
    void login_withInvalidCredentials_shouldReturnEmpty() {
        // Given
        User user = new User();
        user.setUsername("testuser");
        user.setPassword("encodedPassword");

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPassword", "encodedPassword")).thenReturn(false);

        // When
        Optional<User> result = userService.login("testuser", "wrongPassword");

        // Then
        assertTrue(result.isEmpty());
    }

    @Test
    void changePassword_withValidOldPassword_shouldUpdatePassword() {
        // Given
        User user = new User();
        user.setId(1L);
        user.setPassword("currentEncodedPassword");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPassword", "currentEncodedPassword")).thenReturn(true);
        when(passwordEncoder.encode("newPassword")).thenReturn("newEncodedPassword");

        // When
        userService.changePassword(1L, "oldPassword", "newPassword");

        // Then
        verify(userRepository).save(user);
        assertEquals("newEncodedPassword", user.getPassword());
    }

    @Test
    void changePassword_withInvalidOldPassword_shouldThrowException() {
        // Given
        User user = new User();
        user.setId(1L);
        user.setPassword("currentEncodedPassword");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongOldPassword", "currentEncodedPassword")).thenReturn(false);

        // When & Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            userService.changePassword(1L, "wrongOldPassword", "newPassword");
        });

        assertEquals("Incorrect old password.", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void changePassword_withNonExistentUser_shouldThrowException() {
        // Given
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> {
            userService.changePassword(999L, "oldPassword", "newPassword");
        });

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUser_withExistingCustomIdKey_shouldThrowException() {
        User user = new User();
        user.setUsername("new");
        user.setPassword("p");
        user.setEmail("e@a");
        user.setCustomIdKey("CID");

        when(userRepository.findByUsername("new")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("e@a")).thenReturn(Optional.empty());
        when(userRepository.existsByCustomIdKey("CID")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class, () -> userService.registerUser(user));
        verify(userRepository, never()).save(any());
    }

    @Test
    void findByUsername_andGetAllUsers_delegateToRepository() {
        when(userRepository.findByUsername("u")).thenReturn(Optional.of(new User()));
        assertTrue(userService.findByUsername("u").isPresent());

        when(userRepository.findAll()).thenReturn(java.util.List.of(new User(), new User()));
        assertEquals(2, userService.getAllUsers().size());
    }

    @Test
    void updateUserProfile_updatesSelectableFields_andChecksCustomIdUniqueness() {
        User existing = new User();
        existing.setId(1L);
        existing.setEmail("old@a");
        existing.setFullName("Old");
        existing.setPhone("111");
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByCustomIdKey("CID")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User patch = new User();
        patch.setEmail("new@a");
        patch.setFullName("New");
        patch.setPhone("222");
        patch.setCustomIdKey("CID");

        User updated = userService.updateUserProfile(1L, patch);
        assertEquals("new@a", updated.getEmail());
        assertEquals("New", updated.getFullName());
        assertEquals("222", updated.getPhone());
        assertEquals("CID", updated.getCustomIdKey());
    }

    @Test
    void updateUserProfile_whenCustomIdTakenByOther_throws() {
        User existing = new User(); existing.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        User other = new User(); other.setId(2L);
        when(userRepository.findByCustomIdKey("CID")).thenReturn(Optional.of(other));

        User patch = new User(); patch.setCustomIdKey("CID");
        assertThrows(UserAlreadyExistsException.class, () -> userService.updateUserProfile(1L, patch));
    }

    @Test
    void deleteUser_whenAbsent_throwsNotFound() {
        when(userRepository.existsById(9L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> userService.deleteUser(9L));
    }

    @Test
    void deleteUser_whenPresent_deletes() {
        when(userRepository.existsById(3L)).thenReturn(true);
        userService.deleteUser(3L);
        verify(userRepository).deleteById(3L);
    }

    @Test
    void getAllNonGuestUsers_filtersGuests() {
        User g = new User(); g.setUserType("GUEST");
        User a = new User(); a.setUserType("ADMIN");
        User u = new User(); u.setUserType("GENERAL");
        when(userRepository.findAll()).thenReturn(java.util.List.of(g, a, u));

        java.util.List<User> res = userService.getAllNonGuestUsers();
        assertEquals(2, res.size());
        assertTrue(res.stream().allMatch(x -> !"GUEST".equals(x.getUserType())));
    }

    @Test
    void createGuestUser_setsGuestDefaults_andSaves() {
        when(passwordEncoder.encode(anyString())).thenReturn("enc");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        User guest = userService.createGuestUser();
        assertEquals("GUEST", guest.getUserType());
        assertEquals("enc", guest.getPassword());
        assertTrue(guest.getUsername().startsWith("guest_"));
    }

    @Test
    void isGuestUser_checksUserType() {
        User guest = new User(); guest.setId(1L); guest.setUserType("GUEST");
        when(userRepository.findById(1L)).thenReturn(Optional.of(guest));
        assertTrue(userService.isGuestUser(1L));
    }

    @Test
    void updateUserType_validates_andUpdates() {
        User u = new User(); u.setId(1L); u.setUserType("GENERAL");
        when(userRepository.findById(1L)).thenReturn(Optional.of(u));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User updated = userService.updateUserType(1L, "admin");
        assertEquals("ADMIN", updated.getUserType());

        assertThrows(IllegalArgumentException.class, () -> userService.updateUserType(1L, "invalid"));
    }

    @Test
    void registerUser_whenUserTypePreSet_keepsProvidedType() {
        User user = new User();
        user.setUsername("preset");
        user.setPassword("p");
        user.setEmail("preset@vsas");
        user.setUserType("ADMIN");

        when(userRepository.findByUsername("preset")).thenReturn(java.util.Optional.empty());
        when(userRepository.findByEmail("preset@vsas")).thenReturn(java.util.Optional.empty());
        when(passwordEncoder.encode("p")).thenReturn("enc");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User saved = userService.registerUser(user);
        org.junit.jupiter.api.Assertions.assertEquals("ADMIN", saved.getUserType());
    }

    @Test
    void findById_delegatesToRepository() {
        when(userRepository.findById(42L)).thenReturn(java.util.Optional.of(new User()));
        org.junit.jupiter.api.Assertions.assertTrue(userService.findById(42L).isPresent());
    }

    @Test
    void updateUserProfile_whenUserMissing_throwsNotFound() {
        when(userRepository.findById(10L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.updateUserProfile(10L, new User()));
    }

    @Test
    void login_whenUserNotFound_returnsEmpty() {
        when(userRepository.findByUsername("nouser")).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertTrue(userService.login("nouser","pw").isEmpty());
    }

    @Test
    void isGuestUser_falseCases() {
        when(userRepository.findById(1L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertFalse(userService.isGuestUser(1L));
        User u = new User(); u.setUserType("GENERAL");
        when(userRepository.findById(2L)).thenReturn(java.util.Optional.of(u));
        org.junit.jupiter.api.Assertions.assertFalse(userService.isGuestUser(2L));
    }

    @Test
    void updateUserType_whenUserMissing_throws() {
        when(userRepository.findById(9L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> userService.updateUserType(9L, "ADMIN"));
    }

    @Test
    void updateUserType_withNullType_throws() {
        User u = new User(); u.setId(3L); u.setUserType("GENERAL");
        when(userRepository.findById(3L)).thenReturn(java.util.Optional.of(u));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> userService.updateUserType(3L, null));
    }

    @Test
    void save_delegatesToRepository() {
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        User out = userService.save(new User());
        org.junit.jupiter.api.Assertions.assertNotNull(out);
    }

    @Test
    void registerUser_withCustomIdKeyUnique_shouldCreateUser() {
        User user = new User(); user.setUsername("cid"); user.setPassword("p"); user.setEmail("cid@vsas"); user.setCustomIdKey("C1");
        when(userRepository.findByUsername("cid")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("cid@vsas")).thenReturn(Optional.empty());
        when(userRepository.existsByCustomIdKey("C1")).thenReturn(false);
        when(passwordEncoder.encode("p")).thenReturn("enc");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        User saved = userService.registerUser(user);
        assertEquals("C1", saved.getCustomIdKey());
    }

    @Test
    void updateUserProfile_withoutCustomIdKey_skipsUniquenessCheck() {
        User existing = new User(); existing.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        User patch = new User(); patch.setEmail("e@a");
        User saved = userService.updateUserProfile(1L, patch);
        assertEquals("e@a", saved.getEmail());
        verify(userRepository, never()).findByCustomIdKey(anyString());
    }

    @Test
    void updateUserProfile_whenCustomIdTakenBySameUser_allows() {
        User existing = new User(); existing.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByCustomIdKey("ME")).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        User patch = new User(); patch.setCustomIdKey("ME");
        User saved = userService.updateUserProfile(1L, patch);
        assertEquals("ME", saved.getCustomIdKey());
    }
}

