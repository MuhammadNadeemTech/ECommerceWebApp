package com.shop;

import static org.junit.jupiter.api.Assertions.*;

import com.shop.util.PasswordUtil;
import org.junit.jupiter.api.Test;

class PasswordUtilTest {

    @Test
    void correctPasswordMatches() {
        String hash = PasswordUtil.hash("secret123");
        assertTrue(PasswordUtil.verify("secret123", hash));
    }

    @Test
    void wrongPasswordDoesNotMatch() {
        String hash = PasswordUtil.hash("secret123");
        assertFalse(PasswordUtil.verify("secret124", hash));
    }

    @Test
    void samePasswordGivesDifferentHashes() {
        // random salt -> two hashes of the same password are never equal
        assertNotEquals(PasswordUtil.hash("secret123"), PasswordUtil.hash("secret123"));
    }

    @Test
    void sampleDataHashWorks() {
        // hash of "admin123" used in database/02_sample_data.sql
        String stored = "pbkdf2$65536$20/oSjwRs6g17QrMfAySbg==$uV9UI+kzPH7fjV46zhoahuLX0TSGOXyrPcZqBA+x7nk=";
        assertTrue(PasswordUtil.verify("admin123", stored));
    }

    @Test
    void brokenHashIsRejected() {
        assertFalse(PasswordUtil.verify("admin123", "not-a-hash"));
        assertFalse(PasswordUtil.verify(null, "pbkdf2$1$a$b"));
    }
}
