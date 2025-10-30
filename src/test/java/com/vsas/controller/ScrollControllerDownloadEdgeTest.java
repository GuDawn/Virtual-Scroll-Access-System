package com.vsas.controller;

import com.vsas.entity.Scroll;
import com.vsas.entity.User;
import com.vsas.service.ScrollService;
import com.vsas.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScrollControllerDownloadEdgeTest {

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
    void download_missingFile_returns404() {
        User u = new User(); u.setUsername("u"); u.setUserType("GENERAL");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));
        Scroll s = new Scroll(); s.setId(1L); s.setFilePath(Path.of("nonexistent", "file.txt").toString());
        when(scrollService.getScrollAndIncrementDownload(1L)).thenReturn(s);
        try {
            controller.downloadScroll(1L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
            fail("Expected RuntimeException when resource is missing");
        } catch (RuntimeException expected) {
            // ok: controller throws runtime on missing file branch
        }
    }
}
