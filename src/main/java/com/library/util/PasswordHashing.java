package com.library.util;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordHashing {
    private static final int COST = 12;
    private static final int MIN_LENGTH = 12;

    private PasswordHashing() {}

    public static String hash(char[] password) {
        validate(password);
        return BCrypt.hashpw(new String(password), BCrypt.gensalt(COST));
    }

    public static void validate(char[] password) {
        if (password == null || password.length < MIN_LENGTH) {
            throw new IllegalArgumentException("Password must contain at least 12 characters.");
        }
    }

    public static boolean verify(char[] password, String hash) {
        if (password == null || hash == null || hash.isEmpty()) return false;
        try {
            return BCrypt.checkpw(new String(password), hash);
        } catch (IllegalArgumentException malformedHash) {
            return false;
        }
    }
}
