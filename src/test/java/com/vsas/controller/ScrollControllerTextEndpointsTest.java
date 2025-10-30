package com.vsas.controller;

import com.vsas.entity.Scroll;
import com.vsas.entity.User;
import com.vsas.exception.ResourceNotFoundException;
import com.vsas.service.ScrollService;
import com.vsas.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ScrollControllerTextEndpointsTest {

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
    void getScrollText_authAndErrorBranches() {
        // unauthorized cases
        assertEquals(401, controller.getScrollText(1L, null).getStatusCode().value());
        assertEquals(401, controller.getScrollText(1L, new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());

        // user not found
        assertEquals(401, controller.getScrollText(1L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // prepare auth user
        User u = new User(); u.setId(10L); u.setUsername("u");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));

        // security exception -> 403
        doThrow(new SecurityException("no")).when(scrollService).readTextContent(1L, 10L);
        assertEquals(403, controller.getScrollText(1L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // unsupported -> 415
        reset(scrollService);
        doThrow(new UnsupportedOperationException("bad type")).when(scrollService).readTextContent(1L, 10L);
        assertEquals(415, controller.getScrollText(1L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // not found -> 404
        reset(scrollService);
        doThrow(new ResourceNotFoundException("missing")).when(scrollService).readTextContent(1L, 10L);
        assertEquals(404, controller.getScrollText(1L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // success -> 200 + header
        reset(scrollService);
        when(scrollService.readTextContent(1L, 10L)).thenReturn("abc");
        ResponseEntity<String> ok = controller.getScrollText(1L, new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(200, ok.getStatusCode().value());
        assertEquals("abc", ok.getBody());
        assertTrue(ok.getHeaders().getFirst("Content-Type").startsWith("text/plain"));
    }

    @Test
    void putScrollText_authAndErrorBranches() {
        // unauthorized
        assertEquals(401, controller.putScrollText(1L, "x", null).getStatusCode().value());
        assertEquals(401, controller.putScrollText(1L, "x", new UsernamePasswordAuthenticationToken("u","p")).getStatusCode().value());

        // user not found
        assertEquals(401, controller.putScrollText(1L, "x", new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // prepare auth user
        User u = new User(); u.setId(10L); u.setUsername("u");
        when(userService.findByUsername("u")).thenReturn(Optional.of(u));

        // payload too large
        doThrow(new IllegalArgumentException("too big")).when(scrollService).replaceTextContent(1L, "x", 10L);
        assertEquals(413, controller.putScrollText(1L, "x", new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // unsupported
        reset(scrollService);
        doThrow(new UnsupportedOperationException("bad type")).when(scrollService).replaceTextContent(1L, "x", 10L);
        assertEquals(415, controller.putScrollText(1L, "x", new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // forbidden
        reset(scrollService);
        doThrow(new SecurityException("no")).when(scrollService).replaceTextContent(1L, "x", 10L);
        assertEquals(403, controller.putScrollText(1L, "x", new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // not found
        reset(scrollService);
        doThrow(new ResourceNotFoundException("missing")).when(scrollService).replaceTextContent(1L, "x", 10L);
        assertEquals(404, controller.putScrollText(1L, "x", new UsernamePasswordAuthenticationToken("u","p", java.util.List.of())).getStatusCode().value());

        // success
        reset(scrollService);
        ResponseEntity<Void> ok = controller.putScrollText(1L, "x", new UsernamePasswordAuthenticationToken("u","p", java.util.List.of()));
        assertEquals(200, ok.getStatusCode().value());
        verify(scrollService).replaceTextContent(1L, "x", 10L);
    }
}

