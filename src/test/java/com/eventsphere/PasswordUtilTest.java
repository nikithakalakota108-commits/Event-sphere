package com.eventsphere;

import com.eventsphere.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    @Test
    void hashAndVerifyRoundTrip() {
        String hash1 = PasswordUtil.hashPassword("Admin@123");
        String hash2 = PasswordUtil.hashPassword("Admin@123");

        assertNotEquals(hash1, hash2, "Random salt should produce unique hashes");
        assertTrue(PasswordUtil.verifyPassword("Admin@123", hash1));
        assertTrue(PasswordUtil.verifyPassword("Admin@123", hash2));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", hash1));
        assertFalse(PasswordUtil.verifyPassword("", hash1));
        assertFalse(PasswordUtil.verifyPassword("Admin@123", "malformed"));
    }
}
