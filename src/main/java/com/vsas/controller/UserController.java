package com.vsas.controller;

import com.vsas.config.CustomUserDetailsService;
import com.vsas.dto.ChangePasswordRequestDto;
import com.vsas.dto.LoginRequestDto;
import com.vsas.dto.RegisterRequestDto;
import com.vsas.dto.UserDto;
import com.vsas.dto.auth.AuthenticationRequestDto;
import com.vsas.dto.auth.AuthenticationResponseDto;
import com.vsas.entity.User;
import com.vsas.service.UserService;
import com.vsas.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final java.nio.file.Path profilePhotoRoot = java.nio.file.Paths.get("uploads/profile_photos");

    @Autowired
    public UserController(UserService userService, AuthenticationManager authenticationManager, JwtUtil jwtUtil, CustomUserDetailsService userDetailsService) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserDto> registerUser(@jakarta.validation.Valid @RequestBody RegisterRequestDto registerDto) {
        User newUser = new User();
        newUser.setUsername(registerDto.getUsername());
        newUser.setPassword(registerDto.getPassword());
        newUser.setEmail(registerDto.getEmail());
        newUser.setFullName(registerDto.getFullName());
        newUser.setPhone(registerDto.getPhone());
        newUser.setCustomIdKey(registerDto.getCustomIdKey()); // optional

        User registeredUser = userService.registerUser(newUser);
        return new ResponseEntity<>(convertToDto(registeredUser), HttpStatus.CREATED);
    }

    @PostMapping("/authenticate")
    public ResponseEntity<AuthenticationResponseDto> authenticateUser(@RequestBody AuthenticationRequestDto authenticationRequest) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(authenticationRequest.getUsername(), authenticationRequest.getPassword())
            );
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        final UserDetails userDetails = userDetailsService.loadUserByUsername(authenticationRequest.getUsername());
        final String jwt = jwtUtil.generateToken(userDetails);

        User user = userService.findByUsername(authenticationRequest.getUsername()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        AuthenticationResponseDto response = new AuthenticationResponseDto(jwt, user.getUsername(), user.getUserType().toString());
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponseDto> loginUser(@RequestBody LoginRequestDto loginDto) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginDto.getUsername(), loginDto.getPassword())
            );
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        final UserDetails userDetails = userDetailsService.loadUserByUsername(loginDto.getUsername());
        final String jwt = jwtUtil.generateToken(userDetails);

        User user = userService.findByUsername(loginDto.getUsername()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        AuthenticationResponseDto response = new AuthenticationResponseDto(jwt, user.getUsername(), user.getUserType().toString());
        return ResponseEntity.ok(response);
    }
    
    // endpoint for creating a guest user session
    @PostMapping("/guest")
    public ResponseEntity<AuthenticationResponseDto> createGuestUser() {
        try {
            User guestUser = userService.createGuestUser();
            // jwt for guest
            final UserDetails userDetails = userDetailsService.loadUserByUsername(guestUser.getUsername());
            final String jwt = jwtUtil.generateToken(userDetails);
            
            AuthenticationResponseDto response = new AuthenticationResponseDto(jwt, guestUser.getUsername(), guestUser.getUserType().toString());
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping
    public ResponseEntity<List<UserDto>> getAllUsers(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        if (!"ADMIN".equals(currentUser.getUserType())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        List<UserDto> users = userService.getAllUsers().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserDto> updateUser(@PathVariable Long id, @RequestBody UserDto userDto, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        if (!currentUser.getId().equals(id) && !"ADMIN".equals(currentUser.getUserType())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        User userUpdateInfo = new User();
        userUpdateInfo.setEmail(userDto.getEmail());
        userUpdateInfo.setFullName(userDto.getFullName());
        userUpdateInfo.setPhone(userDto.getPhone());
        userUpdateInfo.setCustomIdKey(userDto.getCustomIdKey());
        
        try {
            User updatedUser = userService.updateUserProfile(id, userUpdateInfo);
            return ResponseEntity.ok(convertToDto(updatedUser));
        } catch (com.vsas.exception.UserAlreadyExistsException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        if (!"ADMIN".equals(currentUser.getUserType())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(@PathVariable Long id, @RequestBody ChangePasswordRequestDto changePasswordDto, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        // extract current user info
        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        if (!currentUser.getId().equals(id) && !"ADMIN".equals(currentUser.getUserType())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        try {
            userService.changePassword(id, changePasswordDto.getOldPassword(), changePasswordDto.getNewPassword());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @GetMapping("/profile")
    public ResponseEntity<UserDto> getCurrentUserProfile(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        return ResponseEntity.ok(convertToDto(currentUser));
    }

    private UserDto convertToDto(User user) {
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setCustomIdKey(user.getCustomIdKey());
        dto.setFullName(user.getFullName());
        dto.setPhone(user.getPhone());
        dto.setUserType(user.getUserType());
        dto.setHasProfilePhoto(user.getProfilePhotoPath() != null && !user.getProfilePhotoPath().isBlank());
        return dto;
    }

    @PostMapping("/admin/create")
    public ResponseEntity<UserDto> adminCreateUser(
            Authentication authentication,
            @RequestBody RegisterRequestDto dto,
            @RequestParam(value = "userType", required = false) String userTypeParam) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!"ADMIN".equals(currentUser.getUserType())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        // only allow admin to create admin or general users
        String desiredType = (userTypeParam == null || userTypeParam.isBlank())
                ? "GENERAL"
                : userTypeParam.trim().toUpperCase();
        if (!"ADMIN".equals(desiredType) && !"GENERAL".equals(desiredType)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        User newUser = new User();
        newUser.setUsername(dto.getUsername());
        newUser.setPassword(dto.getPassword());
        newUser.setEmail(dto.getEmail());
        newUser.setFullName(dto.getFullName());
        newUser.setPhone(dto.getPhone());
        newUser.setCustomIdKey(dto.getCustomIdKey());
        newUser.setUserType(desiredType);

        try {
            User saved = userService.registerUser(newUser);

            if (!desiredType.equals(saved.getUserType())) {
                saved = userService.updateUserType(saved.getId(), desiredType);
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(convertToDto(saved));
        } catch (com.vsas.exception.UserAlreadyExistsException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    @PostMapping("/{id}/photo")
    public ResponseEntity<?> uploadProfilePhoto(@PathVariable Long id,
                                                @RequestParam("file") MultipartFile file,
                                                Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean isAdmin = "ADMIN".equals(currentUser.getUserType());
        if (!isAdmin && !currentUser.getId().equals(id)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body("No file provided");
        }

        String contentType = file.getContentType();
        if (contentType == null || !(contentType.equalsIgnoreCase("image/jpeg") || contentType.equalsIgnoreCase("image/png"))) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Only JPEG/PNG allowed");
        }

        // Limit size to 2MB
        if (file.getSize() > 2 * 1024 * 1024) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body("File too large (max 2MB)");
        }

        try {
            java.nio.file.Files.createDirectories(profilePhotoRoot);
            String ext = contentType.equalsIgnoreCase("image/png") ? ".png" : ".jpg";
            String filename = java.util.UUID.randomUUID().toString().replace("-", "") + ext;
            java.nio.file.Path dest = profilePhotoRoot.resolve(filename).normalize().toAbsolutePath();
            java.nio.file.Files.copy(file.getInputStream(), dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            // update user with path
            currentUser = isAdmin ? userService.findById(id).orElseThrow() : currentUser;
            currentUser.setProfilePhotoPath(dest.toString());
            userService.save(currentUser);

            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Upload failed");
        }
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<Resource> getUserPhoto(@PathVariable Long id, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User target = userService.findById(id).orElse(null);
        if (target == null || target.getProfilePhotoPath() == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            java.nio.file.Path file = java.nio.file.Paths.get(target.getProfilePhotoPath());
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }
            String contentType = java.nio.file.Files.probeContentType(file);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                    .header(HttpHeaders.CACHE_CONTROL, "max-age=3600")
                    .header(HttpHeaders.PRAGMA, "public")
                    .header("X-Content-Type-Options", "nosniff")
                    .contentType(org.springframework.http.MediaType.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/profile/photo")
    public ResponseEntity<Resource> getCurrentUserPhoto(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        if (currentUser == null || currentUser.getProfilePhotoPath() == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            java.nio.file.Path file = java.nio.file.Paths.get(currentUser.getProfilePhotoPath());
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }
            String contentType = java.nio.file.Files.probeContentType(file);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                    .header(HttpHeaders.CACHE_CONTROL, "max-age=3600")
                    .header(HttpHeaders.PRAGMA, "public")
                    .header("X-Content-Type-Options", "nosniff")
                    .contentType(org.springframework.http.MediaType.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PatchMapping("/{id}/type")
    public ResponseEntity<UserDto> updateUserType(
            Authentication authentication,
            @PathVariable("id") Long targetUserId,
            @RequestParam("userType") String userTypeParam) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String currentUsername = authentication.getName();
        User currentUser = userService.findByUsername(currentUsername).orElse(null);
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!"ADMIN".equals(currentUser.getUserType())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        String desiredType = (userTypeParam == null) ? "" : userTypeParam.trim().toUpperCase();
        if (!"ADMIN".equals(desiredType) && !"GENERAL".equals(desiredType)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        try {
            User updated = userService.updateUserType(targetUserId, desiredType);
            return ResponseEntity.ok(convertToDto(updated));
        } catch (com.vsas.exception.ResourceNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

}
