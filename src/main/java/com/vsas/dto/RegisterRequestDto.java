package com.vsas.dto;

import jakarta.validation.constraints.Pattern;

public class RegisterRequestDto {
    private String username;

    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$",
        message = "Password must be at least 8 characters and include at least 1 uppercase letter, 1 lowercase letter, and 1 digit"
    )
    private String password;
    private String email;
    private String customIdKey;
    private String fullName;
    private String phone;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCustomIdKey() { return customIdKey; }
    public void setCustomIdKey(String customIdKey) { this.customIdKey = customIdKey; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
