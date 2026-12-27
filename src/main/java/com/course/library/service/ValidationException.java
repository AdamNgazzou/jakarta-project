package com.course.library.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bad input. Carries one message per invalid field so forms can show field-level errors. */
public class ValidationException extends LibraryException {

    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super("Please correct the highlighted fields");
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public static ValidationException of(String field, String message) {
        return new ValidationException(Map.of(field, message));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    @Override
    public int status() {
        return 400;
    }
}
