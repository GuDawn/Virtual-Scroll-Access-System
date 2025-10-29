package com.vsas.dto.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthenticationResponseDtoTest {

    @Test
    void gettersAndSettersRoundTripValues() {
        AuthenticationResponseDto dto = new AuthenticationResponseDto("token-1", "userA", "ADMIN");

        assertEquals("token-1", dto.getToken());
        assertEquals("userA", dto.getUsername());
        assertEquals("ADMIN", dto.getUserType());

        dto.setToken("token-2");
        dto.setUsername("userB");
        dto.setUserType("GENERAL");

        assertEquals("token-2", dto.getToken());
        assertEquals("userB", dto.getUsername());
        assertEquals("GENERAL", dto.getUserType());
    }
}

