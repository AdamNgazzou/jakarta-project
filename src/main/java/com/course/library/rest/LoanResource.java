package com.course.library.rest;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.LoanRequest;
import com.course.library.dto.ReturnResultDTO;
import com.course.library.service.LoanService;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

/** Loans API. Staff only: LoanService checks the role, this class only translates HTTP. */
@Path("/loans")
@Produces(MediaType.APPLICATION_JSON)
public class LoanResource {

    @Inject
    private LoanService loanService;

    public LoanResource() {
    }

    LoanResource(LoanService loanService) {
        this.loanService = loanService;
    }

    /** POST /api/loans {copyId, memberId} -> 201 + Location | 400 | 401 | 403 | 404 | 409 */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response borrow(LoanRequest request, @Context HttpServletRequest req, @Context UriInfo uriInfo) {
        LoanDTO loan = loanService.borrow(ApiSession.currentUser(req), request);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(loan.id())).build();
        return Response.created(location).entity(loan).build();
    }

    /** GET /api/loans/{id} -> 200 | 401 | 403 | 404 */
    @GET
    @Path("/{id}")
    public LoanDTO get(@PathParam("id") Long id, @Context HttpServletRequest req) {
        return loanService.getLoan(ApiSession.currentUser(req), id);
    }

    /**
     * PUT /api/loans/{id}/return -> 200 | 401 | 403 | 404.
     * PUT because it is idempotent: calling it twice leaves the same state, and the second
     * response says {"alreadyReturned": true}.
     */
    @PUT
    @Path("/{id}/return")
    public ReturnResultDTO returnLoan(@PathParam("id") Long id, @Context HttpServletRequest req) {
        return loanService.returnLoan(ApiSession.currentUser(req), id);
    }

    /** GET /api/loans/overdue -> 200 | 401 | 403 */
    @GET
    @Path("/overdue")
    public List<LoanDTO> overdue(@Context HttpServletRequest req) {
        return loanService.overdueLoans(ApiSession.currentUser(req));
    }
}
