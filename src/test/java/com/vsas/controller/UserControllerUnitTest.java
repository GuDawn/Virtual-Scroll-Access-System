package com.vsas.controller;

import com.vsas.config.CustomUserDetailsService;
import com.vsas.dto.ChangePasswordRequestDto;
import com.vsas.dto.LoginRequestDto;
import com.vsas.dto.RegisterRequestDto;
import com.vsas.dto.UserDto;
import com.vsas.entity.User;
import com.vsas.exception.ResourceNotFoundException;
import com.vsas.exception.UserAlreadyExistsException;
import com.vsas.service.UserService;
import com.vsas.util.JwtUtil;
import com.vsas.dto.auth.AuthenticationRequestDto;
import com.vsas.dto.auth.AuthenticationResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserControllerUnitTest {

    private UserService userService;
    private AuthenticationManager authenticationManager;
    private JwtUtil jwtUtil;
    private CustomUserDetailsService userDetailsService;
    private UserController controller;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        authenticationManager = mock(AuthenticationManager.class);
        jwtUtil = mock(JwtUtil.class);
        userDetailsService = mock(CustomUserDetailsService.class);
        controller = new UserController(userService, authenticationManager, jwtUtil, userDetailsService);
    }

    @Test
    void registerUser_createsUserAndReturnsDto() {
        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setUsername("newuser");
        dto.setPassword("Password1A");
        dto.setEmail("new@vsas");
        dto.setFullName("New User");
        dto.setPhone("123456");
        dto.setCustomIdKey("CID");

        User saved = new User();
        saved.setId(1L);
        saved.setUsername("newuser");
        saved.setEmail("new@vsas");
        saved.setFullName("New User");
        saved.setUserType("GENERAL");
        when(userService.registerUser(any(User.class))).thenReturn(saved);

        ResponseEntity<UserDto> resp = controller.registerUser(dto);
        assertEquals(201, resp.getStatusCode().value());
        assertEquals("newuser", resp.getBody().getUsername());
        verify(userService).registerUser(any(User.class));
    }

    @Test
    void authenticateUser_successfulReturnsJwt() {
        AuthenticationRequestDto req = new AuthenticationRequestDto();
        req.setUsername("u");
        req.setPassword("Password1A");

        UserDetails details = org.springframework.security.core.userdetails.User.withUsername("u")
                .password("enc")
                .authorities("ROLE_USER")
                .build();

        User user = new User();
        user.setUsername("u");
        user.setUserType("GENERAL");

        when(authenticationManager.authenticate(any())).thenReturn(new UsernamePasswordAuthenticationToken("u", "p"));
        when(userDetailsService.loadUserByUsername("u")).thenReturn(details);
        when(jwtUtil.generateToken(details)).thenReturn("jwt-token");
        when(userService.findByUsername("u")).thenReturn(Optional.of(user));

        ResponseEntity<AuthenticationResponseDto> resp = controller.authenticateUser(req);
        assertEquals(200, resp.getStatusCode().value());
        assertEquals("jwt-token", resp.getBody().getToken());
        assertEquals("GENERAL", resp.getBody().getUserType());
    }

    @Test
    void loginUser_successfulDelegatesToServices() {
        LoginRequestDto req = new LoginRequestDto();
        req.setUsername("loginUser");
        req.setPassword("Password1A");

        UserDetails details = org.springframework.security.core.userdetails.User.withUsername("loginUser")
                .password("enc")
                .authorities("ROLE_USER")
                .build();

        User user = new User();
        user.setUsername("loginUser");
        user.setUserType("GENERAL");

        when(authenticationManager.authenticate(any())).thenReturn(new UsernamePasswordAuthenticationToken("loginUser", "pw"));
        when(userDetailsService.loadUserByUsername("loginUser")).thenReturn(details);
        when(jwtUtil.generateToken(details)).thenReturn("login-jwt");
        when(userService.findByUsername("loginUser")).thenReturn(Optional.of(user));

        ResponseEntity<AuthenticationResponseDto> resp = controller.loginUser(req);
        assertEquals(200, resp.getStatusCode().value());
        assertEquals("login-jwt", resp.getBody().getToken());
    }

    @Test
    void createGuestUser_successReturnsJwt() {
        User guest = new User();
        guest.setUsername("guest_1");
        guest.setUserType("GUEST");

        UserDetails details = org.springframework.security.core.userdetails.User.withUsername("guest_1")
                .password("enc")
                .authorities("ROLE_GUEST")
                .build();

        when(userService.createGuestUser()).thenReturn(guest);
        when(userDetailsService.loadUserByUsername("guest_1")).thenReturn(details);
        when(jwtUtil.generateToken(details)).thenReturn("guest-jwt");

        ResponseEntity<AuthenticationResponseDto> resp = controller.createGuestUser();
        assertEquals(200, resp.getStatusCode().value());
        assertEquals("guest-jwt", resp.getBody().getToken());
        assertEquals("guest_1", resp.getBody().getUsername());
    }

    @Test
    void createGuestUser_whenServiceFails_returnsServerError() {
        when(userService.createGuestUser()).thenThrow(new RuntimeException("fail"));
        ResponseEntity<AuthenticationResponseDto> resp = controller.createGuestUser();
        assertEquals(500, resp.getStatusCode().value());
    }

    @Test
    void getCurrentUserProfile_requiresAuthenticationAndReturnsProfile() {
        assertEquals(401, controller.getCurrentUserProfile(null).getStatusCode().value());

        User current = new User();
        current.setId(1L);
        current.setUsername("user");
        current.setEmail("user@vsas");
        current.setFullName("User Name");
        current.setUserType("GENERAL");
        when(userService.findByUsername("user")).thenReturn(Optional.of(current));

        ResponseEntity<UserDto> resp = controller.getCurrentUserProfile(new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        assertEquals("user@vsas", resp.getBody().getEmail());
    }

    @Test
    void getAllUsers_whenCurrentUserMissing_returnsUnauthorized() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        assertEquals(401, controller.getAllUsers(auth).getStatusCode().value());
    }

    @Test
    void updateUser_whenCurrentUserMissing_returnsUnauthorized() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        ResponseEntity<UserDto> resp = controller.updateUser(1L, new UserDto(), auth);
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void deleteUser_whenCurrentUserMissing_returnsUnauthorized() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        ResponseEntity<Void> resp = controller.deleteUser(1L, auth);
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void changePassword_whenCurrentUserMissing_returnsUnauthorized() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        ResponseEntity<Void> resp = controller.changePassword(1L, new ChangePasswordRequestDto(), auth);
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void adminCreateUser_whenCurrentUserMissing_returnsUnauthorized() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        RegisterRequestDto dto = new RegisterRequestDto();
        ResponseEntity<UserDto> resp = controller.adminCreateUser(auth, dto, "GENERAL");
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_whenCurrentUserMissing_returnsUnauthorized() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[]{1});
        ResponseEntity<?> resp = controller.uploadProfilePhoto(1L, file, auth);
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void getCurrentUserPhoto_whenCurrentUserMissing_returnsNotFound() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        ResponseEntity<?> resp = controller.getCurrentUserPhoto(auth);
        assertEquals(404, resp.getStatusCode().value());
    }

    @Test
    void adminCreateUser_updatesUserTypeWhenMismatch() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));

        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setUsername("new");
        dto.setPassword("Password1A");
        dto.setEmail("new@vsas");
        dto.setFullName("New User");
        dto.setPhone("123");
        dto.setCustomIdKey("CID");

        User saved = new User();
        saved.setId(6L);
        saved.setUsername("new");
        saved.setEmail("new@vsas");
        saved.setFullName("New User");
        saved.setPhone("123");
        saved.setCustomIdKey("CID");
        saved.setUserType("GENERAL");
        when(userService.registerUser(any(User.class))).thenReturn(saved);

        User updated = new User();
        updated.setId(6L);
        updated.setUsername("new");
        updated.setEmail("new@vsas");
        updated.setFullName("New User");
        updated.setPhone("123");
        updated.setCustomIdKey("CID");
        updated.setUserType("ADMIN");
        when(userService.updateUserType(6L, "ADMIN")).thenReturn(updated);

        var auth = new UsernamePasswordAuthenticationToken("admin", "pw", java.util.List.of());
        ResponseEntity<UserDto> resp = controller.adminCreateUser(auth, dto, "ADMIN");

        assertEquals(201, resp.getStatusCode().value());
        verify(userService).updateUserType(6L, "ADMIN");
        assertEquals("ADMIN", resp.getBody().getUserType());
    }

    @Test
    void adminCreateUser_successWithoutTypeChange() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));

        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setUsername("member");
        dto.setPassword("Password1A");
        dto.setEmail("member@vsas");
        dto.setFullName("Member");

        User saved = new User();
        saved.setId(11L);
        saved.setUsername("member");
        saved.setEmail("member@vsas");
        saved.setFullName("Member");
        saved.setPhone("123");
        saved.setUserType("GENERAL");
        when(userService.registerUser(any(User.class))).thenReturn(saved);

        var auth = new UsernamePasswordAuthenticationToken("admin", "pw", java.util.List.of());
        ResponseEntity<UserDto> resp = controller.adminCreateUser(auth, dto, "GENERAL");

        assertEquals(201, resp.getStatusCode().value());
        verify(userService, never()).updateUserType(anyLong(), anyString());
        assertEquals("GENERAL", resp.getBody().getUserType());
    }

    @Test
    void uploadProfilePhoto_adminCanUpdateOtherUser() throws Exception {
        User admin = new User(); admin.setId(99L); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));

        User target = new User(); target.setId(5L); target.setUsername("target");
        when(userService.findById(5L)).thenReturn(Optional.of(target));
        when(userService.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        Path tmp = Files.createTempFile("admin-upload", ".jpg");
        Files.write(tmp, new byte[]{1, 2, 3});
        tmp.toFile().deleteOnExit();
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file", "photo.jpg", "image/jpeg", Files.readAllBytes(tmp));

        ResponseEntity<?> resp = controller.uploadProfilePhoto(5L, file, new UsernamePasswordAuthenticationToken("admin", "pw", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        verify(userService).findById(5L);
        verify(userService).save(target);
    }

    @Test
    void uploadProfilePhoto_withNullFile_returnsBadRequest() {
        User current = new User(); current.setId(4L); current.setUsername("user"); current.setUserType("GENERAL");
        when(userService.findByUsername("user")).thenReturn(Optional.of(current));

        var auth = new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of());
        ResponseEntity<?> resp = controller.uploadProfilePhoto(4L, null, auth);
        assertEquals(400, resp.getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_withUnauthenticatedPrincipal_returnsUnauthorized() {
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[]{1});
        ResponseEntity<?> resp = controller.uploadProfilePhoto(1L, file, new UsernamePasswordAuthenticationToken("user", "pw"));
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_generalUserUploadingOtherUser_forbidden() {
        User current = new User(); current.setId(4L); current.setUsername("user"); current.setUserType("GENERAL");
        when(userService.findByUsername("user")).thenReturn(Optional.of(current));
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[]{1});
        var auth = new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of());
        ResponseEntity<?> resp = controller.uploadProfilePhoto(5L, file, auth);
        assertEquals(403, resp.getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_emptyFile_returnsBadRequest() {
        User current = new User(); current.setId(4L); current.setUsername("user"); current.setUserType("GENERAL");
        when(userService.findByUsername("user")).thenReturn(Optional.of(current));

        org.springframework.mock.web.MockMultipartFile empty = new org.springframework.mock.web.MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[0]);
        var auth = new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of());
        ResponseEntity<?> resp = controller.uploadProfilePhoto(4L, empty, auth);
        assertEquals(400, resp.getStatusCode().value());
    }

    @Test
    void getUserPhoto_whenFileMissing_returnsNotFound() {
        User target = new User();
        target.setId(8L);
        target.setProfilePhotoPath("missing-" + System.nanoTime());
        when(userService.findById(8L)).thenReturn(Optional.of(target));

        var auth = new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of());
        ResponseEntity<?> resp = controller.getUserPhoto(8L, auth);
        assertEquals(404, resp.getStatusCode().value());
    }

    @Test
    void getCurrentUserPhoto_whenFileMissing_returnsNotFound() {
        User current = new User();
        current.setUsername("user");
        current.setProfilePhotoPath("missing-" + System.nanoTime());
        when(userService.findByUsername("user")).thenReturn(Optional.of(current));

        var auth = new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of());
        ResponseEntity<?> resp = controller.getCurrentUserPhoto(auth);
        assertEquals(404, resp.getStatusCode().value());
    }

    @Test
    void getUserPhoto_successReturnsResource() throws Exception {
        Path tmp = Files.createTempFile("photo", ".jpg");
        Files.write(tmp, new byte[]{1, 2, 3});
        tmp.toFile().deleteOnExit();

        User target = new User();
        target.setId(5L);
        target.setProfilePhotoPath(tmp.toString());
        when(userService.findById(5L)).thenReturn(Optional.of(target));

        ResponseEntity<?> resp = controller.getUserPhoto(5L, new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        assertNotNull(resp.getBody());
    }

    @Test
    void getCurrentUserPhoto_successReturnsResource() throws Exception {
        Path tmp = Files.createTempFile("current-photo", ".png");
        Files.write(tmp, new byte[]{4, 5, 6});
        tmp.toFile().deleteOnExit();

        User current = new User();
        current.setUsername("user");
        current.setProfilePhotoPath(tmp.toString());
        when(userService.findByUsername("user")).thenReturn(Optional.of(current));

        ResponseEntity<?> resp = controller.getCurrentUserPhoto(new UsernamePasswordAuthenticationToken("user", "pw", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        assertNotNull(resp.getBody());
    }

    @Test
    void authenticateUser_unauthorizedOnBadCredentials() {
        var req = new com.vsas.dto.auth.AuthenticationRequestDto();
        req.setUsername("u"); req.setPassword("Password1A");
        when(userService.findByUsername("u")).thenReturn(Optional.of(new User()));
        doThrow(new RuntimeException("bad")).when(authenticationManager).authenticate(any());
        assertEquals(401, controller.authenticateUser(req).getStatusCode().value());
    }

    @Test
    void authenticateUser_userNotFound_returns401() {
        var req = new com.vsas.dto.auth.AuthenticationRequestDto();
        req.setUsername("u"); req.setPassword("Password1A");
        when(userService.findByUsername("u")).thenReturn(Optional.empty());
        assertEquals(401, controller.authenticateUser(req).getStatusCode().value());
    }

    @Test
    void updateUser_authChecks_andSuccess() {
        UserDto patch = new UserDto(); patch.setEmail("e");
        // unauthenticated
        assertEquals(401, controller.updateUser(1L, patch, null).getStatusCode().value());

        // user not found
        assertEquals(401, controller.updateUser(1L, patch, new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());

        // forbidden when other user
        User u = new User(); u.setId(2L); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.updateUser(1L, patch, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());

        // admin can update
        u.setUserType("ADMIN");
        User updated = new User(); updated.setId(1L); updated.setEmail("e");
        when(userService.updateUserProfile(eq(1L), any(User.class))).thenReturn(updated);
        ResponseEntity<UserDto> ok = controller.updateUser(1L, patch, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(200, ok.getStatusCode().value());
        assertEquals("e", ok.getBody().getEmail());
    }

    @Test
    void getAllUsers_requiresAdmin() {
        // unauthenticated
        assertEquals(401, controller.getAllUsers(null).getStatusCode().value());
        // user not found
        assertEquals(401, controller.getAllUsers(new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());
        // general forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.getAllUsers(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        // admin ok
        u.setUserType("ADMIN");
        when(userService.getAllUsers()).thenReturn(List.of(new User()));
        assertEquals(200, controller.getAllUsers(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
    }

    @Test
    void deleteUser_requiresAdmin() {
        // unauthenticated
        assertEquals(401, controller.deleteUser(1L, null).getStatusCode().value());
        // user not found
        assertEquals(401, controller.deleteUser(1L, new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());
        // general forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.deleteUser(1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        // admin ok
        u.setUserType("ADMIN");
        assertEquals(204, controller.deleteUser(1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        verify(userService).deleteUser(1L);
    }

    @Test
    void changePassword_authChecks_andBadRequest() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto(); dto.setOldPassword("o"); dto.setNewPassword("n");
        // unauthenticated
        assertEquals(401, controller.changePassword(1L, dto, null).getStatusCode().value());
        // current user not found
        assertEquals(401, controller.changePassword(1L, dto, new UsernamePasswordAuthenticationToken("u", "p")).getStatusCode().value());
        // forbidden when other user
        User u = new User(); u.setId(2L); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.changePassword(1L, dto, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
        // admin ok, but bad request on illegal arg
        u.setUserType("ADMIN");
        doThrow(new IllegalArgumentException("Incorrect old password.")).when(userService).changePassword(1L, "o", "n");
        assertEquals(400, controller.changePassword(1L, dto, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())).getStatusCode().value());
    }

    @Test
    void adminCreateUser_variousBranches() {
        RegisterRequestDto rq = new RegisterRequestDto(); rq.setUsername("x"); rq.setPassword("Password1A"); rq.setEmail("e");
        // unauthenticated
        assertEquals(401, controller.adminCreateUser(null, rq, "GENERAL").getStatusCode().value());
        // current user not found
        assertEquals(401, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p"), rq, "GENERAL").getStatusCode().value());
        // forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), rq, "GENERAL").getStatusCode().value());
        // invalid desired type
        u.setUserType("ADMIN");
        assertEquals(400, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), rq, "INVALID").getStatusCode().value());
        // conflict on duplicate
        doThrow(new UserAlreadyExistsException("dup")).when(userService).registerUser(any(User.class));
        assertEquals(409, controller.adminCreateUser(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), rq, "GENERAL").getStatusCode().value());
    }

    @Test
    void updateUserType_branches() {
        // unauthorized
        assertEquals(401, controller.updateUserType(null, 1L, "ADMIN").getStatusCode().value());
        // user not found
        assertEquals(401, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p"), 1L, "ADMIN").getStatusCode().value());
        // forbidden
        User u = new User(); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        assertEquals(403, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), 1L, "ADMIN").getStatusCode().value());
        // invalid desired type
        u.setUserType("ADMIN");
        assertEquals(400, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), 1L, "INVALID").getStatusCode().value());
        // not found handled
        doThrow(new ResourceNotFoundException("not found")).when(userService).updateUserType(99L, "ADMIN");
        assertEquals(404, controller.updateUserType(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()), 99L, "ADMIN").getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_and_getPhoto() throws Exception {
        // current user GENERAL can upload own photo
        User current = new User(); current.setId(7L); current.setUsername("u"); current.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(java.util.Optional.of(current));

        byte[] data = new byte[]{(byte)0xFF,(byte)0xD8,(byte)0xFF}; // minimal jpeg header
        org.springframework.mock.web.MockMultipartFile mf = new org.springframework.mock.web.MockMultipartFile("file","a.jpg","image/jpeg",data);
        ResponseEntity<?> ok = controller.uploadProfilePhoto(7L, mf, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(200, ok.getStatusCode().value());

        // not found when no photo path set
        User other = new User(); other.setId(8L); other.setUsername("x"); other.setUserType("GENERAL");
        when(userService.findById(8L)).thenReturn(java.util.Optional.of(other));
        assertEquals(404, controller.getUserPhoto(8L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_invalidType_and_payloadTooLarge() {
        User current = new User(); current.setId(7L); current.setUsername("u"); current.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(java.util.Optional.of(current));

        // invalid type
        org.springframework.mock.web.MockMultipartFile bad = new org.springframework.mock.web.MockMultipartFile("file","a.txt","text/plain","x".getBytes());
        assertEquals(400, controller.uploadProfilePhoto(7L, bad, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // big payload (simulate by length > 2MB)
        byte[] big = new byte[2*1024*1024 + 1];
        org.springframework.mock.web.MockMultipartFile bigf = new org.springframework.mock.web.MockMultipartFile("file","b.jpg","image/jpeg", big);
        assertEquals(413, controller.uploadProfilePhoto(7L, bigf, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());
    }

    @Test
    void getCurrentUserProfile_withUnauthenticatedToken_returns401() {
        var unauth = new UsernamePasswordAuthenticationToken("user", "pw");
        assertEquals(401, controller.getCurrentUserProfile(unauth).getStatusCode().value());
    }

    @Test
    void getCurrentUserProfile_whenUserNotFound_returns401() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("ghost", "pw", java.util.List.of());
        assertEquals(401, controller.getCurrentUserProfile(auth).getStatusCode().value());
    }

    @Test
    void adminCreateUser_blankUserType_defaultsToGeneral() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));

        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setUsername("member"); dto.setPassword("Password1A"); dto.setEmail("m@vsas"); dto.setFullName("Member");

        User saved = new User(); saved.setId(100L); saved.setUsername("member"); saved.setEmail("m@vsas"); saved.setUserType("GENERAL");
        when(userService.registerUser(any(User.class))).thenReturn(saved);

        var auth = new UsernamePasswordAuthenticationToken("admin", "pw", java.util.List.of());
        var resp = controller.adminCreateUser(auth, dto, "   ");
        assertEquals(201, resp.getStatusCode().value());
        assertEquals("GENERAL", resp.getBody().getUserType());
    }

    @Test
    void adminCreateUser_hasProfilePhotoBlank_setsHasProfilePhotoFalse() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));

        RegisterRequestDto dto = new RegisterRequestDto(); dto.setUsername("x"); dto.setPassword("Password1A"); dto.setEmail("x@vsas"); dto.setFullName("X");

        User saved = new User(); saved.setId(1L); saved.setUsername("x"); saved.setEmail("x@vsas"); saved.setUserType("GENERAL"); saved.setProfilePhotoPath("   ");
        when(userService.registerUser(any(User.class))).thenReturn(saved);

        var auth = new UsernamePasswordAuthenticationToken("admin", "pw", java.util.List.of());
        var resp = controller.adminCreateUser(auth, dto, null);
        assertEquals(201, resp.getStatusCode().value());
        assertFalse(resp.getBody().isHasProfilePhoto());
    }

    @Test
    void updateUserType_withBlankParam_returnsBadRequest() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));
        var auth = new UsernamePasswordAuthenticationToken("admin", "pw", java.util.List.of());
        assertEquals(400, controller.updateUserType(auth, 1L, "   ").getStatusCode().value());
    }

    @Test
    void getUserPhoto_withUnauthenticatedToken_returns401() {
        assertEquals(401, controller.getUserPhoto(1L, new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());
    }

    @Test
    void getCurrentUserPhoto_withUnauthenticatedToken_returns401() {
        assertEquals(401, controller.getCurrentUserPhoto(new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());
    }

    @Test
    void previewScroll_contentTypeNull_usesOctetStream() throws Exception {
        java.nio.file.Path tmp = java.nio.file.Files.createTempFile("preview", "");
        java.nio.file.Files.writeString(tmp, "no-ext");
        com.vsas.entity.Scroll s = new com.vsas.entity.Scroll(); s.setId(10L); s.setFilePath(tmp.toString());
        com.vsas.service.ScrollService sc = org.mockito.Mockito.mock(com.vsas.service.ScrollService.class); com.vsas.service.UserService us = org.mockito.Mockito.mock(com.vsas.service.UserService.class); org.mockito.Mockito.when(sc.getScrollById(10L)).thenReturn(s); var resp = new com.vsas.controller.ScrollController(sc, us)
                .previewScroll(10L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        assertNotNull(resp.getHeaders().getFirst(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION));
        tmp.toFile().deleteOnExit();
    }

    @Test
    void adminCreateUser_setsHasProfilePhotoTrue() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));
        RegisterRequestDto dto = new RegisterRequestDto(); dto.setUsername("y"); dto.setPassword("Password1A"); dto.setEmail("y@vsas"); dto.setFullName("Y");
        User saved = new User(); saved.setId(2L); saved.setUsername("y"); saved.setEmail("y@vsas"); saved.setUserType("GENERAL"); saved.setProfilePhotoPath("/tmp/p.jpg");
        when(userService.registerUser(any(User.class))).thenReturn(saved);
        var auth = new UsernamePasswordAuthenticationToken("admin", "pw", java.util.List.of());
        ResponseEntity<UserDto> resp = controller.adminCreateUser(auth, dto, "GENERAL");
        assertEquals(201, resp.getStatusCode().value());
        assertTrue(resp.getBody().isHasProfilePhoto());
    }

    @Test
    void getUserPhoto_targetAbsent_returnsNotFound() {
        when(userService.findById(123L)).thenReturn(Optional.empty());
        var auth = new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of());
        assertEquals(401, controller.getUserPhoto(123L, null).getStatusCode().value()); // ensure auth check
        assertEquals(404, controller.getUserPhoto(123L, auth).getStatusCode().value());
    }

    @Test
    void getUserPhoto_contentTypeNull_defaultsToOctet() throws Exception {
        java.nio.file.Path tmp = java.nio.file.Files.createTempFile("photo-noext", "");
        java.nio.file.Files.write(tmp, new byte[]{1,2,3}); tmp.toFile().deleteOnExit();
        User target = new User(); target.setId(3L); target.setProfilePhotoPath(tmp.toString());
        when(userService.findById(3L)).thenReturn(Optional.of(target));
        var auth = new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of());
        ResponseEntity<?> resp = controller.getUserPhoto(3L, auth);
        assertEquals(200, resp.getStatusCode().value());
        assertNotNull(resp.getHeaders().getFirst(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION));
    }

    @Test
    void getCurrentUserPhoto_contentTypeNull_defaultsToOctet() throws Exception {
        java.nio.file.Path tmp = java.nio.file.Files.createTempFile("self-photo-noext", "");
        java.nio.file.Files.write(tmp, new byte[]{1,2}); tmp.toFile().deleteOnExit();
        User current = new User(); current.setUsername("u"); current.setProfilePhotoPath(tmp.toString());
        when(userService.findByUsername("u")).thenReturn(Optional.of(current));
        var auth = new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of());
        ResponseEntity<?> resp = controller.getCurrentUserPhoto(auth);
        assertEquals(200, resp.getStatusCode().value());
        assertNotNull(resp.getHeaders().getFirst(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION));
    }

    @Test
    void updateUserType_withUnauthenticatedToken_returns401() {
        assertEquals(401, controller.updateUserType(new UsernamePasswordAuthenticationToken("u","p"), 1L, "ADMIN").getStatusCode().value());
    }

    @Test
    void updateUserType_withNullParam_returnsBadRequest() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));
        var auth = new UsernamePasswordAuthenticationToken("admin", "p", java.util.List.of());
        assertEquals(400, controller.updateUserType(auth, 1L, null).getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_withNullAuth_returns401() {
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file","a.jpg","image/jpeg", new byte[]{1});
        assertEquals(401, controller.uploadProfilePhoto(1L, file, null).getStatusCode().value());
    }

    @Test
    void uploadProfilePhoto_withNullContentType_returnsBadRequest() {
        User current = new User(); current.setId(4L); current.setUsername("user"); current.setUserType("GENERAL");
        when(userService.findByUsername("user")).thenReturn(Optional.of(current));
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file","x", null, new byte[]{1});
        var auth = new UsernamePasswordAuthenticationToken("user","p", java.util.List.of());
        assertEquals(400, controller.uploadProfilePhoto(4L, file, auth).getStatusCode().value());
    }

    @Test
    void updateUserType_success_withValidType() {
        User admin = new User(); admin.setUsername("admin"); admin.setUserType("ADMIN");
        when(userService.findByUsername("admin")).thenReturn(Optional.of(admin));
        User updated = new User(); updated.setId(5L); updated.setUserType("GENERAL");
        when(userService.updateUserType(5L, "GENERAL")).thenReturn(updated);
        var auth = new UsernamePasswordAuthenticationToken("admin","p", java.util.List.of());
        var resp = controller.updateUserType(auth, 5L, "general");
        assertEquals(200, resp.getStatusCode().value());
        assertEquals("GENERAL", resp.getBody().getUserType());
    }
}


