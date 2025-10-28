package com.vsas.dto;

public class UserDto {
    private Long id;
    private String username;
    private String email;
    private String customIdKey;
    private String fullName;
    private String phone;
    private String userType;
    private boolean hasProfilePhoto;

    public Long getId()                            { return id; }
    public void setId(Long id)                     { this.id = id; }
    public String getUsername()                    { return username; }
    public void setUsername(String username)       { this.username = username; }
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
    public boolean isHasProfilePhoto()             { return hasProfilePhoto; }
    public void setHasProfilePhoto(boolean v)      { this.hasProfilePhoto = v; }
}
