package com.course.library.service;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Runs Bean Validation and turns violations into a {@link ValidationException}. */
public final class Validations {

    private Validations() {
    }

    public static <T> void check(Validator validator, T form) {
        if (form == null) {
            throw ValidationException.of("body", "Request data is missing");
        }
        Set<ConstraintViolation<T>> violations = validator.validate(form);
        if (!violations.isEmpty()) {
            Map<String, String> errors = new LinkedHashMap<>();
            for (ConstraintViolation<T> v : violations) {
                errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage());
            }
            throw new ValidationException(errors);
        }
    }

    /** Turns free text into a lower-case LIKE pattern; blank means "match everything". */
    public static String likePattern(String text) {
        if (text == null || text.isBlank()) {
            return "%";
        }
        String escaped = text.trim().toLowerCase()
                .replace("%", "")
                .replace("_", "");
        return "%" + escaped + "%";
    }
}
