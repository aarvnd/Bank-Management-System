import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class InputValidatorTest {

    @Test
    void parsesPlainAmountsWithTwoDecimalPlaces() {
        assertEquals(new BigDecimal("250.50"), InputValidator.parseAmount("250.5", false));
        assertEquals(new BigDecimal("100.00"), InputValidator.parseAmount(" 100 ", false));
        assertEquals(new BigDecimal("0.01"), InputValidator.parseAmount("0.01", false));
    }

    @Test
    void acceptsTrailingZerosBeyondTwoDecimalPlaces() {
        assertEquals(new BigDecimal("10.50"), InputValidator.parseAmount("10.5000", false));
    }

    @Test
    void rejectsTextThatIsNotANumber() {
        for (String text : new String[]{"", "abc", "NaN", "Infinity", "-Infinity", "12,50"}) {
            assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount(text, false), text);
        }
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount("-5", false));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount("-0.01", true));
    }

    @Test
    void zeroIsAllowedOnlyWhenRequested() {
        assertEquals(new BigDecimal("0.00"), InputValidator.parseAmount("0", true));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount("0", false));
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount("10.999", false));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount("0.001", false));
    }

    @Test
    void rejectsAmountsTooLargeForTheBalanceColumn() {
        assertEquals(new BigDecimal("9999999999999.99"), InputValidator.parseAmount("9999999999999.99", false));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount("10000000000000", false));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.parseAmount("1e20", false));
    }

    @Test
    void validatesEmailAddresses() {
        assertTrue(InputValidator.isValidEmail("arvind@example.com"));
        assertTrue(InputValidator.isValidEmail("first.last+tag@mail.example.co.in"));
        assertFalse(InputValidator.isValidEmail("not-an-email"));
        assertFalse(InputValidator.isValidEmail("missing@domain"));
        assertFalse(InputValidator.isValidEmail("@example.com"));
        assertFalse(InputValidator.isValidEmail("two words@example.com"));
        assertFalse(InputValidator.isValidEmail(null));
    }

    @Test
    void rejectsEmailLongerThanTheDatabaseColumn() {
        String longEmail = "a".repeat(95) + "@x.com";
        assertFalse(InputValidator.isValidEmail(longEmail));
    }

    @Test
    void validatesPhoneNumbers() {
        assertTrue(InputValidator.isValidPhone("9876543210"));
        assertTrue(InputValidator.isValidPhone("+919876543210"));
        assertFalse(InputValidator.isValidPhone("98765"));
        assertFalse(InputValidator.isValidPhone("98765-43210"));
        assertFalse(InputValidator.isValidPhone("12ab567890"));
        assertFalse(InputValidator.isValidPhone("123456789012345"));
        assertFalse(InputValidator.isValidPhone(null));
    }
}
