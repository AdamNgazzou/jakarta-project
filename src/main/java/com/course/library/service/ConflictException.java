package com.course.library.service;

/**
 * The request is valid but clashes with the current state: "already taken", "on loan", ...
 * When the clash is about one form field (a duplicate ISBN, say), {@code field} names it so
 * the page can show the message next to that field.
 */
public class ConflictException extends LibraryException {

    private final String field;

    public ConflictException(String message) {
        this(null, message);
    }

    public ConflictException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }

    @Override
    public int status() {
        return 409;
    }
}
