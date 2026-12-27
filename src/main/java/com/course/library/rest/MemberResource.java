package com.course.library.rest;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.MemberDTO;
import com.course.library.service.LoanService;
import com.course.library.service.MemberService;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

/** Member data is personal: staff only. */
@Path("/members")
@Produces(MediaType.APPLICATION_JSON)
public class MemberResource {

    @Inject
    private MemberService memberService;

    @Inject
    private LoanService loanService;

    public MemberResource() {
    }

    MemberResource(MemberService memberService, LoanService loanService) {
        this.memberService = memberService;
        this.loanService = loanService;
    }

    /** GET /api/members/{id} -> 200 | 401 | 403 | 404 */
    @GET
    @Path("/{id}")
    public MemberDTO get(@PathParam("id") Long id, @Context HttpServletRequest req) {
        return memberService.get(ApiSession.currentUser(req), id);
    }

    /** GET /api/members/{id}/loans -> 200 (current and past loans, newest first) | 401 | 403 | 404 */
    @GET
    @Path("/{id}/loans")
    public List<LoanDTO> loans(@PathParam("id") Long id, @Context HttpServletRequest req) {
        return loanService.loansOfMember(ApiSession.currentUser(req), id);
    }
}
