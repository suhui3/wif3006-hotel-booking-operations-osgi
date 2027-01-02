package hotelbooking.login.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherImplTest {

    private final PasswordHasherImpl hasher = new PasswordHasherImpl();

    @Test
    void onlyTheRightPasswordMatches() {
        String hash = hasher.hash("secret1");

        assertTrue(hasher.matches("secret1", hash));
        assertFalse(hasher.matches("secret2", hash));
        assertFalse(hasher.matches("", hash));
    }

    @Test
    void samePasswordGetsADifferentHashEachTime() {
        assertNotEquals(hasher.hash("secret1"), hasher.hash("secret1"));
    }

    // The column User.password has room for 255 characters
    @Test
    void hashFitsInTheDatabaseAndDoesNotContainThePassword() {
        String hash = hasher.hash("12345678901234567890");

        assertTrue(hash.length() <= 255);
        assertFalse(hash.contains("12345678901234567890"));
    }

}
