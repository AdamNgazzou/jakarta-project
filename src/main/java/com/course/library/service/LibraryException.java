package com.course.library.service;

import jakarta.ejb.ApplicationException;

/**
 * Base class of every business-rule failure.
 *
 * <p>{@code @ApplicationException(rollback = true)}: when a service EJB throws one of these,
 * the container rolls the transaction back AND delivers the exception to the caller unchanged.
 * Without it, a RuntimeException thrown from an EJB is wrapped in {@code EJBException}, and the
 * web/REST layers could not tell "not found" from "conflict".
 */
@ApplicationException(rollback = true, inherited = true)
public abstract class LibraryException extends RuntimeException {

    protected LibraryException(String message) {
        super(message);
    }

    /** HTTP status this failure maps to on both front doors. */
    public abstract int status();
}
