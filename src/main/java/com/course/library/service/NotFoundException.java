package com.course.library.service;

public class NotFoundException extends LibraryException {

    public NotFoundException(String message) {
        super(message);
    }

    @Override
    public int status() {
        return 404;
    }
}
