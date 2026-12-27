package com.course.library.service;

/** No logged-in user: "I don't know who you are" (401). */
public class NotAuthenticatedException extends LibraryException {

    public NotAuthenticatedException() {
        super("Please log in");
    }

    @Override
    public int status() {
        return 401;
    }
}
