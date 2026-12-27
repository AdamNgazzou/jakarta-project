package com.course.library.service;

import com.course.library.dto.SessionUser;

/**
 * The single place where roles are checked. Every protected service method calls one of
 * these first, so the rule holds for the web pages AND the REST API, whichever door the
 * request came through. Filters and hidden buttons are extra layers, not the guarantee.
 */
public final class Authz {

    private Authz() {
    }

    /** LIBRARIAN or ADMIN. */
    public static SessionUser requireStaff(SessionUser actor) {
        if (actor == null) {
            throw new NotAuthenticatedException();
        }
        if (!actor.isStaff()) {
            throw new ForbiddenException("Library staff only");
        }
        return actor;
    }

    public static SessionUser requireAdmin(SessionUser actor) {
        requireStaff(actor);
        if (!actor.isAdmin()) {
            throw new ForbiddenException("Administrators only");
        }
        return actor;
    }
}
