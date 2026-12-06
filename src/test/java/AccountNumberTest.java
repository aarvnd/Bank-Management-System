import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class AccountNumberTest {

    @Test
    void isAccFollowedByTwelveDigits() {
        for (int i = 0; i < 1000; i++) {
            String number = BankManagementSystem.generateAccountNumber();
            assertTrue(number.matches("ACC[0-9]{12}"), number);
        }
    }

    @Test
    void alwaysHasTheSameLengthAndFitsTheColumn() {
        // accounts.account_number is VARCHAR(20); small random values are
        // padded with zeroes, so every number is 15 characters long
        for (int i = 0; i < 1000; i++) {
            assertEquals(15, BankManagementSystem.generateAccountNumber().length());
        }
    }

    @Test
    void numbersDoNotRepeatInASmallSample() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            seen.add(BankManagementSystem.generateAccountNumber());
        }
        assertEquals(1000, seen.size());
    }
}
