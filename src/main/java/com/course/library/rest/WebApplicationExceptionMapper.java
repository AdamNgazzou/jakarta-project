package com.course.library.rest;

import com.course.library.dto.ErrorDTO;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Errors raised by JAX-RS itself (unknown path 404, wrong method 405, wrong content type 415,
 * unreadable JSON 400, a non-numeric {id} 404) get the same JSON error shape as ours.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException e) {
        int status = e.getResponse().getStatus();
        Response.StatusType type = Response.Status.fromStatusCode(status);
        String reason = type != null ? type.getReasonPhrase() : "Error";
        String message = status == 400 ? "The request body is not valid JSON for this endpoint" : reason;
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorDTO(status, reason, message, null))
                .build();
    }
}
