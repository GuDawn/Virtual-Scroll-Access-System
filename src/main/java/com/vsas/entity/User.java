package com.vsas.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.vsas.constants.UserType;
import jakarta.persistence.*;

@Entity
@Table(name = "users")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(unique = true)
    private String customIdKey;

    @Column(nullable = false)
    private String fullName;

    private String phone;

    @Column(nullable = false)
    private String userType = UserType.GENERAL; // ADMIN, GENERAL, GUEST

    // Path to stored profile photo on server filesystem (uploads/profile_photos/...)
    private String profilePhotoPath;

    public Long getId()                            { return id; }
    public void setId(Long id)                     { this.id = id; }
    public String getUsername()                    { return username; }
    public void setUsername(String username)       { this.username = username; }
    public String getPassword()                    { return password; }
    public void setPassword(String password)       { this.password = password; }
    public String getEmail()                       { return email; }
    public void setEmail(String email)             { this.email = email; }
    public String getCustomIdKey()                 { return customIdKey; }
    public void setCustomIdKey(String customIdKey) { this.customIdKey = customIdKey; }
    public String getFullName()                    { return fullName; }
    public void setFullName(String fullName)       { this.fullName = fullName; }
    public String getPhone()                       { return phone; }
    public void setPhone(String phone)             { this.phone = phone; }
    public String getUserType()                    { return userType; }
    public void setUserType(String userType)       { this.userType = userType; }
    public boolean isAdmin()                       { return UserType.ADMIN.equals(this.userType); }
    public boolean isGeneral()                     { return UserType.GENERAL.equals(this.userType); }
    public boolean isGuest()                       { return UserType.GUEST.equals(this.userType); }

    public String getProfilePhotoPath()            { return profilePhotoPath; }
    public void setProfilePhotoPath(String path)   { this.profilePhotoPath = path; }
}
