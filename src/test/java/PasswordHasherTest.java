import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void hashVerifiesWithTheSamePassword() {
        String stored = PasswordHasher.hash("secret12");
        assertTrue(PasswordHasher.verify("secret12", stored));
    }

    @Test
    void hashDoesNotVerifyWithAnotherPassword() {
        String stored = PasswordHasher.hash("secret12");
        assertFalse(PasswordHasher.verify("secret13", stored));
        assertFalse(PasswordHasher.verify("", stored));
    }

    @Test
    void samePasswordGetsADifferentHashEachTime() {
        assertNotEquals(PasswordHasher.hash("secret12"), PasswordHasher.hash("secret12"));
    }

    @Test
    void storedFormatIsPrefixIterationsSaltHash() {
        String[] parts = PasswordHasher.hash("secret12").split("\\$");
        assertEquals(4, parts.length);
        assertEquals("pbkdf2", parts[0]);
        assertTrue(Integer.parseInt(parts[1]) >= 100_000);
    }

    @Test
    void newHashesDoNotNeedAnUpgrade() {
        assertFalse(PasswordHasher.needsUpgrade(PasswordHasher.hash("secret12")));
    }

    @Test
    void oldSha256HashesStillVerifyAndAreMarkedForUpgrade() {
        // SHA-256 of "admin123", the format used before PBKDF2
        String legacy = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        assertEquals(legacy, PasswordHasher.legacySha256("admin123"));
        assertTrue(PasswordHasher.needsUpgrade(legacy));
        assertTrue(PasswordHasher.verify("admin123", legacy));
        assertFalse(PasswordHasher.verify("admin124", legacy));
    }

    @Test
    void malformedStoredValuesNeverVerify() {
        assertFalse(PasswordHasher.verify("secret12", null));
        assertFalse(PasswordHasher.verify("secret12", "pbkdf2$abc$def"));
        assertFalse(PasswordHasher.verify("secret12", "pbkdf2$notanumber$c2FsdA==$aGFzaA=="));
        assertFalse(PasswordHasher.verify("secret12", "pbkdf2$1000$***$***"));
    }
}
