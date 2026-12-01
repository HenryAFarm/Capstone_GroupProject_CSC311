package org.example.capstone_groupproject_csc311.backend;

import java.util.regex.Pattern;

public final class PasswordRequirements {
    public static final String ERROR_MESSAGE =
            "Password must be at least 8 characters long, include an uppercase letter, "
                    + "and include a symbol.";

    private static final Pattern MINIMUM_LENGTH = Pattern.compile("^.{8,}$");
    private static final Pattern UPPERCASE_LETTER = Pattern.compile(".*[A-Z].*");
    private static final Pattern SYMBOL = Pattern.compile(".*[^A-Za-z0-9\\s].*");

    private PasswordRequirements() {
    }

    public static boolean isValid(String password) {
        return password != null
                && MINIMUM_LENGTH.matcher(password).matches()
                && UPPERCASE_LETTER.matcher(password).matches()
                && SYMBOL.matcher(password).matches();
    }
}
