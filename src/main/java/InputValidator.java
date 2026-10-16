import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

// Input validation helpers
class InputValidator {
    /** Largest amount that fits the DECIMAL(15,2) balance column. */
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999999.99");

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /** 10 to 14 digits with an optional leading +, which fits the VARCHAR(15) phone column. */
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{10,14}$");

    static boolean isValidEmail(String email) {
        return email != null && email.length() <= 100 && EMAIL.matcher(email).matches();
    }

    static boolean isValidPhone(String phone) {
        return phone != null && PHONE.matcher(phone).matches();
    }

    /**
     * Parses a money amount typed by the user. Money is handled as
     * BigDecimal everywhere, because double cannot represent values such as
     * 0.10 exactly.
     * Rejects text that is not a plain number (including NaN and Infinity),
     * negative values, more than 2 decimal places and values too large for
     * the database column.
     *
     * @throws IllegalArgumentException with a message that can be shown to the user
     */
    static BigDecimal parseAmount(String text, boolean allowZero) {
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid amount!");
        }

        if (value.signum() < 0) {
            throw new IllegalArgumentException("Amount cannot be negative!");
        }
        if (value.signum() == 0 && !allowZero) {
            throw new IllegalArgumentException("Amount must be greater than zero!");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places!");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Amount is too large!");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }
}
