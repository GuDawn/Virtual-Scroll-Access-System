package com.vsas.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserEntityTest {

    @Test
    void roleHelperMethodsReflectUserType() {
        User user = new User();

        user.setUserType("ADMIN");
        assertTrue(user.isAdmin());
        assertFalse(user.isGeneral());
        assertFalse(user.isGuest());

        user.setUserType("GENERAL");
        assertFalse(user.isAdmin());
        assertTrue(user.isGeneral());
        assertFalse(user.isGuest());

        user.setUserType("GUEST");
        assertFalse(user.isAdmin());
        assertFalse(user.isGeneral());
        assertTrue(user.isGuest());
    }

    @Test
    void profilePhotoPathAccessorsWork() {
        User user = new User();
        user.setProfilePhotoPath("path/to/photo");
        assertEquals("path/to/photo", user.getProfilePhotoPath());
    }
}

