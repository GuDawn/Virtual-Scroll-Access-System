package com.vsas.service;

import com.vsas.constants.UserType;
import com.vsas.entity.User;
import com.vsas.exception.UserAlreadyExistsException;
import com.vsas.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.vsas.exception.ResourceNotFoundException;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User registerUser(User user) {
        if (userRepository.findByUsername(user.getUsername()).isPresent() ||
            userRepository.findByEmail(user.getEmail()).isPresent() ||
            (user.getCustomIdKey() != null && userRepository.existsByCustomIdKey(user.getCustomIdKey()))) {
            throw new UserAlreadyExistsException("Username, Email or Custom ID Key already in use.");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        
        if (user.getUserType() == null) {
            user.setUserType(UserType.GENERAL);
        }

        return userRepository.save(user);
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public User updateUserProfile(Long userId, User updatedInfo) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (updatedInfo.getEmail() != null) {
            user.setEmail(updatedInfo.getEmail());
        }
        
        if (updatedInfo.getFullName() != null) {
            user.setFullName(updatedInfo.getFullName());
        }
        
        if (updatedInfo.getPhone() != null) {
            user.setPhone(updatedInfo.getPhone());
        }
        
        if (updatedInfo.getCustomIdKey() != null) {
            // check if customIdKey is unique when updating
            Optional<User> existingUserWithSameCustomId = userRepository.findByCustomIdKey(updatedInfo.getCustomIdKey());
            if (existingUserWithSameCustomId.isPresent() && !existingUserWithSameCustomId.get().getId().equals(userId)) {
                throw new UserAlreadyExistsException("Custom ID Key already in use by another user.");
            }
            user.setCustomIdKey(updatedInfo.getCustomIdKey());
        }

        return userRepository.save(user);
    }

    public void deleteUser(Long userIdToDelete) {
        if (!userRepository.existsById(userIdToDelete)) {
            throw new ResourceNotFoundException("User not found with id: " + userIdToDelete);
        }
        userRepository.deleteById(userIdToDelete);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getAllNonGuestUsers() {
        return userRepository.findAll().stream()
                .filter(user -> !UserType.GUEST.equals(user.getUserType()))
                .toList();
    }

    public Optional<User> login(String username, String password) {
        Optional<User> userOptional = userRepository.findByUsername(username);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            if (passwordEncoder.matches(password, user.getPassword())) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("Incorrect old password.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public User createGuestUser() {
        User guestUser = new User();
        guestUser.setUsername("guest_" + System.currentTimeMillis());
        guestUser.setPassword(passwordEncoder.encode("guest_password"));
        guestUser.setEmail("guest_" + System.currentTimeMillis() + "@vsas.local");
        guestUser.setFullName("Guest User");
        guestUser.setUserType(UserType.GUEST);
        
        return userRepository.save(guestUser);
    }

    public boolean isGuestUser(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        return user.isPresent() && UserType.GUEST.equals(user.get().getUserType());
    }

    public User updateUserType(Long userId, String newUserType) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        String normalized = (newUserType == null) ? "" : newUserType.trim().toUpperCase();
        if (!UserType.ADMIN.equals(normalized) && !UserType.GENERAL.equals(normalized)) {
            throw new IllegalArgumentException("userType must be ADMIN or GENERAL");
        }

        user.setUserType(normalized);
        return userRepository.save(user);
    }
    
    public User save(User user) {
        return userRepository.save(user);
    }
    
}
