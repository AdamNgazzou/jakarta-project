package com.course.library.service;

/** Logged in but not allowed: "I know who you are, and you may not do this" (403). */
public class ForbiddenException extends LibraryException {

    public ForbiddenException(String message) {
        super(message);
    }

    @Override
    public int status() {
        return 403;
    }
}
