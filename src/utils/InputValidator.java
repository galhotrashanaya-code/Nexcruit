package utils;

/**
 * Helper class to validate user inputs using beginner-friendly Core Java checks.
 * Uses String and StringBuilder for clear validation messages.
 */
public final class InputValidator {

    private InputValidator() {
    }

    // Checks if the string is not null and not blank
    public static boolean isNonEmpty(String text) {
        if (text == null) {
            return false;
        }
        return !text.trim().isEmpty();
    }

    // Validates full name (at least 2 chars, contains letters, no invalid symbols)
    public static boolean isValidName(String name) {
        if (!isNonEmpty(name)) {
            return false;
        }
        String clean = name.trim();
        if (clean.length() < 2) {
            return false;
        }
        boolean hasLetter = false;
        for (int i = 0; i < clean.length(); i++) {
            char ch = clean.charAt(i);
            if (Character.isLetter(ch)) {
                hasLetter = true;
            } else if (ch != ' ' && ch != '.' && ch != '-' && ch != '\'') {
                return false;
            }
        }
        return hasLetter;
    }

    // Validates email format without spaces or consecutive dots
    public static boolean isValidEmail(String email) {
        if (!isNonEmpty(email)) {
            return false;
        }
        String clean = email.trim();
        if (clean.contains(" ") || clean.contains("..")) {
            return false;
        }
        int atIndex = clean.indexOf('@');
        int lastAtIndex = clean.lastIndexOf('@');
        if (atIndex <= 0 || atIndex != lastAtIndex) {
            return false;
        }
        int dotIndex = clean.lastIndexOf('.');
        return dotIndex > atIndex + 1 && dotIndex < clean.length() - 1;
    }

    // Validates optional/provided phone number (7 to 15 digits)
    public static boolean isValidPhone(String phone) {
        if (!isNonEmpty(phone)) {
            return true; // Optional unless required by caller
        }
        String clean = phone.trim();
        int digitCount = 0;
        for (int i = 0; i < clean.length(); i++) {
            char ch = clean.charAt(i);
            if (Character.isDigit(ch)) {
                digitCount++;
            } else if (ch != '+' && ch != '-' && ch != ' ' && ch != '(' && ch != ')') {
                return false;
            }
        }
        return digitCount >= 7 && digitCount <= 15;
    }

    // Baseline password check for registration (min 4 chars, no whitespace)
    public static boolean isValidPassword(String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        if (password.length() < 4) {
            return false;
        }
        for (int i = 0; i < password.length(); i++) {
            if (Character.isWhitespace(password.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Validates new password requirements for password updates.
     * Returns null if valid, or a descriptive error message built with StringBuilder.
     */
    public static String validateNewPassword(String password) {
        if (password == null || password.isEmpty()) {
            return "New password cannot be empty.";
        }

        boolean hasLetter = false;
        boolean hasDigit = false;
        boolean hasWhitespace = false;

        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isLetter(ch)) {
                hasLetter = true;
            } else if (Character.isDigit(ch)) {
                hasDigit = true;
            } else if (Character.isWhitespace(ch)) {
                hasWhitespace = true;
            }
        }

        StringBuilder errors = new StringBuilder();
        if (password.length() < 6) {
            errors.append("at least 6 characters");
        }
        if (!hasLetter) {
            if (errors.length() > 0) errors.append(", ");
            errors.append("at least one letter");
        }
        if (!hasDigit) {
            if (errors.length() > 0) errors.append(", ");
            errors.append("at least one number");
        }
        if (hasWhitespace) {
            if (errors.length() > 0) errors.append(", ");
            errors.append("no spaces");
        }

        if (errors.length() == 0) {
            return null;
        }
        return "New password must contain: " + errors.toString() + ".";
    }

    // Checks if CGPA is in the realistic college range (0.0 to 10.0)
    public static boolean isValidCgpa(double cgpa) {
        return cgpa >= 0.0 && cgpa <= 10.0;
    }

    // Checks if experience years are non-negative
    public static boolean isValidExperience(int years) {
        return years >= 0 && years <= 50;
    }
}
