package com.course.library.rest;

import com.course.library.dto.ErrorDTO;
import com.course.library.service.ConflictException;
import com.course.library.service.LibraryException;
import com.course.library.service.ValidationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.Map;

/** Business exceptions -> status code + JSON error body (400/401/403/404/409). */
@Provider
public class LibraryExceptionMapper implements ExceptionMapper<LibraryException> {

    @Override
    public Response toResponse(LibraryException e) {
        Map<String, String> fields = null;
        if (e instanceof ValidationException ve) {
            fields = ve.getFieldErrors();
        } else if (e instanceof ConflictException ce && ce.getField() != null) {
            fields = Map.of(ce.getField(), ce.getMessage());
        }
        Response.Status status = Response.Status.fromStatusCode(e.status());
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorDTO(e.status(), status.getReasonPhrase(), e.getMessage(), fields))
                .build();
    }
}
