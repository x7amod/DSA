package g2.campussystem.shared;

/**
 * Provides validation helpers shared by the constructors of domain types.
 * Centralising these checks keeps rejection behaviour consistent: invalid input
 * fails fast with an IllegalArgumentException before an object is created.
 */
public final class DomainChecks {

    private DomainChecks() {
    }

    public static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    public static int requirePositive(int value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be > 0");
        }
        return value;
    }
}
