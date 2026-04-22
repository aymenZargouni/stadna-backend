package tn.stadna.project.util;

/**
 * Password strength tiers aligned with the Angular register form (length + character classes).
 */
public final class PasswordStrength {

    public enum Level {
        WEAK,
        MEDIUM,
        STRONG
    }

    private PasswordStrength() {
    }

    public static Level levelOf(String password) {
        if (password == null || password.isEmpty()) {
            return Level.WEAK;
        }
        boolean lower = password.chars().anyMatch(Character::isLowerCase);
        boolean upper = password.chars().anyMatch(Character::isUpperCase);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        boolean symbol = password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch));
        int classes = (lower ? 1 : 0) + (upper ? 1 : 0) + (digit ? 1 : 0) + (symbol ? 1 : 0);
        int len = password.length();

        if (len < 8 || classes <= 1) {
            return Level.WEAK;
        }
        if (classes >= 4 || (classes == 3 && len >= 12)) {
            return Level.STRONG;
        }
        return Level.MEDIUM;
    }
}
