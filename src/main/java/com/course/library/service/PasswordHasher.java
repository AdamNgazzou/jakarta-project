package com.course.library.service;

import org.mindrot.jbcrypt.BCrypt;

/** BCrypt hashing (Chapter 6). A plain utility class: EJBs must not have static methods. */
public final class PasswordHasher {

    /** BCrypt work factor. The production checklist requires at least 10. */
    public static final int COST = 12;

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(COST));
    }

    public static boolean matches(String rawPassword, String hash) {
        return BCrypt.checkpw(rawPassword, hash);
    }
}
