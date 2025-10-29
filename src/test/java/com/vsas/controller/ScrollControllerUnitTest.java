package com.vsas.controller;

import com.vsas.constants.UserType;
import com.vsas.entity.Scroll;
import com.vsas.entity.User;
import com.vsas.service.ScrollService;
import com.vsas.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ScrollControllerUnitTest {

    private ScrollService scrollService;
    private UserService userService;
    private ScrollController controller;

    @BeforeEach
    void setUp() {
        scrollService = mock(ScrollService.class);
        userService = mock(UserService.class);
        controller = new ScrollController(scrollService, userService);
    }

    @Test
    void uploadScroll_whenFileEmpty_returnsBadRequest() {
        MockMultipartFile empty = new MockMultipartFile("file", new byte[0]);
        ResponseEntity<?> resp = controller.uploadScroll(empty, "n", 1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(400, resp.getStatusCode().value());
    }

    @Test
    void uploadScroll_withAuth_andFile_returnsCreated() throws Exception {
        java.nio.file.Files.createDirectories(java.nio.file.Paths.get("uploads"));
        String fname = "a-" + System.nanoTime() + ".txt";
        MockMultipartFile file = new MockMultipartFile("file", fname, "text/plain", "x".getBytes());
        ResponseEntity<?> resp = controller.uploadScroll(file, "name", 1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(201, resp.getStatusCode().value());
        verify(scrollService).addScroll(eq("name"), anyString(), eq(1L));
    }

    @Test
    void uploadScroll_requiresAuthenticatedUser() {
        MockMultipartFile file = new MockMultipartFile("file", "n.txt", "text/plain", "x".getBytes());
        ResponseEntity<?> resp = controller.uploadScroll(file, "name", 1L, null);
        assertEquals(401, resp.getStatusCode().value());
        verify(scrollService, never()).addScroll(any(), any(), any());
    }

    @Test
    void uploadScroll_withUnauthenticatedToken_returnsUnauthorized() {
        MockMultipartFile file = new MockMultipartFile("file", "n.txt", "text/plain", "x".getBytes());
        ResponseEntity<?> resp = controller.uploadScroll(file, "name", 1L, new UsernamePasswordAuthenticationToken("u", "p"));
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void uploadScroll_handlesIoFailureGracefully() {
        MultipartFile faulty = new MultipartFile() {
            @Override public String getName() { return "file"; }
            @Override public String getOriginalFilename() { return null; }
            @Override public String getContentType() { return "text/plain"; }
            @Override public boolean isEmpty() { return false; }
            @Override public long getSize() { return 10; }
            @Override public byte[] getBytes() { return new byte[0]; }
            @Override public java.io.InputStream getInputStream() throws IOException { throw new IOException("boom"); }
            @Override public void transferTo(java.io.File dest) { throw new UnsupportedOperationException(); }
        };
        ResponseEntity<?> resp = controller.uploadScroll(faulty, "name", 1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(500, resp.getStatusCode().value());
        verify(scrollService, never()).addScroll(any(), any(), any());
    }

    @Test
    void searchScrolls_returnsFromService() {
        when(scrollService.searchScrolls(eq("k"), isNull(), isNull(), isNull())).thenReturn(List.of());
        ResponseEntity<List<Scroll>> resp = controller.searchScrolls("k", null, null, null);
        assertEquals(200, resp.getStatusCode().value());
        verify(scrollService).searchScrolls(eq("k"), isNull(), isNull(), isNull());
    }

    @Test
    void downloadScroll_requiresAuth_andBlocksGuest() {
        // unauthorized
        ResponseEntity<?> unauth = controller.downloadScroll(1L, null);
        assertEquals(401, unauth.getStatusCode().value());

        // guest forbidden
        User guest = new User(); guest.setUserType(UserType.GUEST); guest.setUsername("u");
        when(userService.findByUsername("u")).thenReturn(Optional.of(guest));
        ResponseEntity<?> forb = controller.downloadScroll(1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(403, forb.getStatusCode().value());
    }

    @Test
    void downloadScroll_success_readsFile() throws Exception {
        User general = new User(); general.setUserType(UserType.GENERAL); general.setUsername("u");
        when(userService.findByUsername("u")).thenReturn(Optional.of(general));

        Path tmp = Files.createTempFile("scroll", ".txt");
        Files.writeString(tmp, "hello");
        Scroll s = new Scroll(); s.setId(9L); s.setFilePath(tmp.toString());
        when(scrollService.getScrollAndIncrementDownload(9L)).thenReturn(s);

        ResponseEntity<?> ok = controller.downloadScroll(9L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(200, ok.getStatusCode().value());
        assertNotNull(ok.getBody());
    }

    @Test
    void downloadScroll_whenFileMissing_throwsRuntime() {
        User general = new User(); general.setUserType(UserType.GENERAL); general.setUsername("u");
        when(userService.findByUsername("u")).thenReturn(Optional.of(general));

        Scroll s = new Scroll(); s.setId(9L); s.setFilePath("missing-" + System.nanoTime());
        when(scrollService.getScrollAndIncrementDownload(9L)).thenReturn(s);

        assertThrows(RuntimeException.class, () -> controller.downloadScroll(9L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of())));
    }

    @Test
    void previewScroll_handlesUnauthorizedAndMissingFile() {
        assertEquals(401, controller.previewScroll(1L, null).getStatusCode().value());

        Scroll missing = new Scroll(); missing.setFilePath("non-existent-file-" + System.nanoTime());
        when(scrollService.getScrollById(1L)).thenReturn(missing);

        ResponseEntity<?> resp = controller.previewScroll(1L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(404, resp.getStatusCode().value());
    }

    @Test
    void updateScroll_requiresAuth_thenDelegates() {
        // unauthorized
        assertEquals(401, controller.updateScroll(1L, "n", 1L, null).getStatusCode().value());

        // ok
        Scroll updated = new Scroll(); updated.setId(1L); updated.setName("n");
        when(scrollService.updateScroll(1L, "n", 2L)).thenReturn(updated);
        ResponseEntity<Scroll> resp = controller.updateScroll(1L, "n", 2L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(200, resp.getStatusCode().value());
        assertEquals("n", resp.getBody().getName());
    }

    @Test
    void getAllScrolls_ok() {
        when(scrollService.getAllScrolls()).thenReturn(List.of());
        assertEquals(200, controller.getAllScrolls().getStatusCode().value());
    }

    @Test
    void delete_noContent() {
        ResponseEntity<Void> resp = controller.delete(1L, 2L);
        assertEquals(204, resp.getStatusCode().value());
        verify(scrollService).deleteScroll(1L, 2L);
    }

    @Test
    void getAdminScrollStats_authzScenarios() {
        // unauthorized
        assertEquals(401, controller.getAdminScrollStats(null).getStatusCode().value());

        // user not found
        ResponseEntity<?> r1 = controller.getAdminScrollStats(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(401, r1.getStatusCode().value());

        // general forbidden
        User u = new User(); u.setUsername("u"); u.setUserType(UserType.GENERAL);
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        ResponseEntity<?> r2 = controller.getAdminScrollStats(new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(403, r2.getStatusCode().value());

        // admin ok
        User admin = new User(); admin.setUsername("a"); admin.setUserType(UserType.ADMIN);
        when(userService.findByUsername("a")).thenReturn(Optional.of(admin));
        when(scrollService.getScrollStats()).thenReturn(List.of());
        ResponseEntity<?> r3 = controller.getAdminScrollStats(new UsernamePasswordAuthenticationToken("a", "p", java.util.List.of()));
        assertEquals(200, r3.getStatusCode().value());
    }

    @Test
    void previewScroll_ok_inlineAndNoIncrement() throws Exception {
        java.nio.file.Path tmp = java.nio.file.Files.createTempFile("preview", ".txt");
        java.nio.file.Files.writeString(tmp, "hello preview");
        Scroll s = new Scroll(); s.setId(2L); s.setFilePath(tmp.toString());
        when(scrollService.getScrollById(2L)).thenReturn(s);

        ResponseEntity<?> ok = controller.previewScroll(2L, new UsernamePasswordAuthenticationToken("u", "p", java.util.List.of()));
        assertEquals(200, ok.getStatusCode().value());
        assertNotNull(ok.getBody());
        // ensure we did not touch increment path
        verify(scrollService, times(0)).getScrollAndIncrementDownload(anyLong());
    }

    @Test
    void paginationEndpoints_delegateToService() {
        org.springframework.data.domain.Pageable p = org.springframework.data.domain.PageRequest.of(0, 10);
        org.springframework.data.domain.Page<Scroll> page = new org.springframework.data.domain.PageImpl<>(java.util.List.of());
        when(scrollService.getAllScrollsPage(p)).thenReturn(page);
        assertEquals(200, controller.getAllScrollsPage(p).getStatusCode().value());

        when(scrollService.searchScrollsPage(eq("k"), isNull(), isNull(), isNull(), eq(p))).thenReturn(page);
        assertEquals(200, controller.searchScrollsPage("k", null, null, null, p).getStatusCode().value());
    }

    @Test
    void uploadScroll_filenameWithoutExtension_stillStores() throws Exception {
        java.nio.file.Files.createDirectories(java.nio.file.Paths.get("uploads"));
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file", "nofile", "text/plain", "x".getBytes());
        ResponseEntity<?> resp = controller.uploadScroll(file, "name", 1L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(201, resp.getStatusCode().value());
    }

    @Test
    void previewScroll_unauthenticatedToken_returns401() {
        assertEquals(401, controller.previewScroll(1L, new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());
    }

    @Test
    void downloadScroll_unauthenticatedToken_returns401() {
        assertEquals(401, controller.downloadScroll(1L, new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());
    }

    @Test
    void updateScroll_unauthenticatedToken_returns401() {
        assertEquals(401, controller.updateScroll(1L, "n", 1L, new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());
    }

    @Test
    void getAdminScrollStats_unauthenticatedToken_returns401() {
        assertEquals(401, controller.getAdminScrollStats(new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());
    }
}

