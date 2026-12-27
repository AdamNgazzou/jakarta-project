package com.course.library.dto;

import com.course.library.model.User;
import jakarta.json.bind.annotation.JsonbTransient;

import java.io.Serializable;

/**
 * What the HTTP session remembers about the logged-in staff member.
 * Deliberately not the User entity: the password hash never goes into the session.
 */
public record SessionUser(Long id, String username, String role) implements Serializable {

    public static SessionUser from(User user) {
        return new SessionUser(user.getId(), user.getUsername(), user.getRole());
    }

    @JsonbTransient
    public boolean isAdmin() {
        return User.ROLE_ADMIN.equals(role);
    }

    /** Admins can do everything a librarian can. */
    @JsonbTransient
    public boolean isStaff() {
        return User.ROLE_LIBRARIAN.equals(role) || User.ROLE_ADMIN.equals(role);
    }
}
