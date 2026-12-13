package utils;

/**
 * Simple helper class to validate user inputs using basic Java checks.
 * Concept used: Static Methods and Utility Class.
 */
public final class InputValidator {

    private InputValidator() {
    }

    public static boolean isNonEmpty(String text) {
        if (text == null) {
            return false;
        }
        return !text.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        if (!isNonEmpty(email)) {
            return false;
        }
        String clean = email.trim();
        int atIndex = clean.indexOf('@');
        int dotIndex = clean.lastIndexOf('.');
        return atIndex > 0 && dotIndex > atIndex + 1 && dotIndex < clean.length() - 1;
    }

    public static boolean isValidPassword(String password) {
        return isNonEmpty(password) && password.trim().length() >= 4;
    }

    public static boolean isStrongNewPassword(String password) {
        if (!isNonEmpty(password) || password.trim().length() < 6) {
            return false;
        }
        return !password.contains(" ");
    }

    public static boolean isValidCgpa(double cgpa) {
        return cgpa >= 0.0 && cgpa <= 10.0;
    }

    public static boolean isValidExperience(int years) {
        return years >= 0 && years <= 50;
    }
}
