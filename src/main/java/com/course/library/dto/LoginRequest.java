package com.course.library.dto;

/** JSON body of POST /api/session. */
public record LoginRequest(String username, String password) {
}
