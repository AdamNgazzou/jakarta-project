package com.course.library.service;

/** Thrown when a borrow loses the race for a copy, or the copy is on loan or lost. */
public class CopyNotAvailableException extends ConflictException {

    public CopyNotAvailableException(String message) {
        super(message);
    }
}
