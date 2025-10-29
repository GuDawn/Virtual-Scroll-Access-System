package com.vsas.constants;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class UserTypeTest {

    @Test
    void constantsExposeExpectedValues() throws ClassNotFoundException {
        // Loading the class to ensure the static initializer (if any) executes.
        assertNotNull(Class.forName("com.vsas.constants.UserType"));

        assertEquals("ADMIN", UserType.ADMIN);
        assertEquals("GENERAL", UserType.GENERAL);
        assertEquals("GUEST", UserType.GUEST);

        // Even though instantiation is unnecessary in production, invoking the implicit constructor
        // ensures the class body is exercised for coverage purposes.
        assertNotNull(new UserType());
    }
}
