package com.course.library.dto;

import java.util.Map;

/** JSON error body returned by every failing API call. Never contains a stack trace. */
public record ErrorDTO(int status, String error, String message, Map<String, String> fields) {
}
