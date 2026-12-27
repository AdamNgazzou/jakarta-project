package com.course.library.rest;

import com.course.library.dto.ErrorDTO;
import com.course.library.dto.LoginRequest;
import com.course.library.dto.SessionUser;
import com.course.library.service.AuthService;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Login/logout for API clients. Same session mechanism as the web pages: on success the
 * response carries a new JSESSIONID cookie, which the client sends on later calls.
 */
@Path("/session")
@Produces(MediaType.APPLICATION_JSON)
public class SessionResource {

    @Inject
    private AuthService authService;

    public SessionResource() {
    }

    SessionResource(AuthService authService) {
        this.authService = authService;
    }

    /** POST /api/session {username, password} -> 200 {id, username, role} | 401 */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response login(LoginRequest login, @Context HttpServletRequest req) {
        SessionUser user = login == null ? null : authService.authenticate(login.username(), login.password());
        if (user == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ErrorDTO(401, "Unauthorized", "Invalid username or password", null))
                    .build();
        }
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate(); // fresh session on login: prevents session fixation
        }
        req.getSession(true).setAttribute(ApiSession.USER, user);
        return Response.ok(user).build();
    }

    /** DELETE /api/session -> 204 (also when there was no session: logging out is idempotent) */
    @DELETE
    public Response logout(@Context HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Response.noContent().build();
    }
}
