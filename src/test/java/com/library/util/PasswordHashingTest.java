package com.library.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHashingTest {
    @Test
    void hashesAndVerifiesWithoutStoringThePassword() {
        char[] password = "a-long-test-password".toCharArray();
        String hash = PasswordHashing.hash(password);
        assertNotEquals(new String(password), hash);
        assertTrue(PasswordHashing.verify(password, hash));
        assertFalse(PasswordHashing.verify("another-long-password".toCharArray(), hash));
    }

    @Test
    void rejectsShortPasswords() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHashing.hash("short".toCharArray()));
    }
}
