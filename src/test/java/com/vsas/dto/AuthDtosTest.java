package com.vsas.dto;

import com.vsas.dto.auth.AuthenticationRequestDto;
import com.vsas.dto.auth.AuthenticationResponseDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthDtosTest {
    @Test
    void requestDto_gettersAndSetters() {
        AuthenticationRequestDto req = new AuthenticationRequestDto();
        req.setUsername("u");
        req.setPassword("p");
        assertEquals("u", req.getUsername());
        assertEquals("p", req.getPassword());
    }

    @Test
    void responseDto_constructionAndAccessors() {
        AuthenticationResponseDto res = new AuthenticationResponseDto("t", "u", "GENERAL");
        assertEquals("t", res.getToken());
        assertEquals("u", res.getUsername());
        assertEquals("GENERAL", res.getUserType());
        res.setToken("t2");
        assertEquals("t2", res.getToken());
    }
}

