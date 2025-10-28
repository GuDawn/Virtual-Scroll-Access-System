package com.vsas.config;

import com.vsas.entity.User;
import com.vsas.repository.UserRepository;
import com.vsas.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class StartupConfig {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @EventListener(ApplicationReadyEvent.class)
    public void createAdminUserIfNotExists() {
        try {
            boolean adminExists = userRepository.findAll().stream()
                    .anyMatch(user -> "ADMIN".equals(user.getUserType()));
            
            if (!adminExists) {
                System.out.println("No admin user found. Creating default admin user...");
                
                User adminUser = new User();
                adminUser.setUsername("admin");
                adminUser.setPassword("admin123");
                adminUser.setEmail("admin@vsas.local");
                adminUser.setFullName("Admin User");
                adminUser.setUserType("ADMIN");
                
                try {
                    User savedAdmin = userService.registerUser(adminUser);
                    System.out.println("Default admin user created with ID: " + savedAdmin.getId());
                } catch (Exception e) {
                    System.err.println("Failed to create admin user: " + e.getMessage());
                }
            } else {
                System.out.println("Admin user already exists. Skipping creation.");
            }
        } catch (Exception e) {
            // in case database schema dismatch
            System.err.println("Database schema not ready, skipping admin user creation: " + e.getMessage());
        }
    }
    
    // package level method for testing
    void setDependencies(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }
}
