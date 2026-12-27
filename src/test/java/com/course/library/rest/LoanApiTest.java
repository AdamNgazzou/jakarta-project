package com.course.library.rest;

import com.course.library.dto.LoanDTO;
import com.course.library.dto.LoanRequest;
import com.course.library.dto.ReturnResultDTO;
import com.course.library.dto.SessionUser;
import com.course.library.service.CopyNotAvailableException;
import com.course.library.service.ForbiddenException;
import com.course.library.service.LoanService;
import com.course.library.service.MemberService;
import com.course.library.service.NotAuthenticatedException;
import com.course.library.service.NotFoundException;
import com.course.library.service.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.mock.MockDispatcherFactory;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.jboss.resteasy.spi.Dispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The REST layer through a real JAX-RS runtime (RESTEasy's in-memory dispatcher): real routing,
 * real JSON (JSON-B), real exception mappers. Only the service is mocked, so these tests pin
 * the HTTP contract of docs/api.md: methods, paths, status codes and error bodies.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoanApiTest {

    private static final SessionUser LIBRARIAN = new SessionUser(1L, "lib", "LIBRARIAN");

    @Mock private LoanService loanService;
    @Mock private MemberService memberService;
    @Mock private HttpServletRequest servletRequest;
    @Mock private HttpSession session;

    private Dispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = MockDispatcherFactory.createDispatcher();
        dispatcher.getRegistry().addSingletonResource(new LoanResource(loanService));
        dispatcher.getRegistry().addSingletonResource(new MemberResource(memberService, loanService));
        dispatcher.getProviderFactory().registerProvider(LibraryExceptionMapper.class);
        dispatcher.getProviderFactory().registerProvider(WebApplicationExceptionMapper.class);
        dispatcher.getProviderFactory().registerProvider(ProcessingExceptionMapper.class);
        dispatcher.getProviderFactory().registerProvider(UnexpectedExceptionMapper.class);
        dispatcher.getDefaultContextObjects().put(HttpServletRequest.class, servletRequest);
    }

    private void loggedInAs(SessionUser user) {
        when(servletRequest.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(user);
    }

    @Test
    void postLoanReturns201WithLocationAndBody() throws Exception {
        loggedInAs(LIBRARIAN);
        when(loanService.borrow(eq(LIBRARIAN), eq(new LoanRequest(3L, 7L)))).thenReturn(loan(55L, true));

        MockHttpResponse resp = send(MockHttpRequest.post("/loans"), "{\"copyId\":3,\"memberId\":7}");

        assertEquals(201, resp.getStatus());
        assertTrue(String.valueOf(resp.getOutputHeaders().getFirst("Location")).endsWith("/loans/55"));
        assertTrue(resp.getContentAsString().contains("\"id\":55"));
        assertTrue(resp.getContentAsString().contains("\"barcode\":\"DP-1\""));
    }

    @Test
    void postLoanForACopyAlreadyOnLoanReturns409() throws Exception {
        loggedInAs(LIBRARIAN);
        when(loanService.borrow(any(), any())).thenThrow(new CopyNotAvailableException("Copy DP-1 is not available"));

        MockHttpResponse resp = send(MockHttpRequest.post("/loans"), "{\"copyId\":3,\"memberId\":7}");

        assertEquals(409, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("\"message\":\"Copy DP-1 is not available\""));
    }

    @Test
    void postLoanWithoutSessionReturns401() throws Exception {
        when(servletRequest.getSession(false)).thenReturn(null);
        when(loanService.borrow(eq(null), any())).thenThrow(new NotAuthenticatedException());

        assertEquals(401, send(MockHttpRequest.post("/loans"), "{\"copyId\":3,\"memberId\":7}").getStatus());
    }

    @Test
    void wrongRoleReturns403() throws Exception {
        SessionUser stranger = new SessionUser(9L, "x", "VISITOR");
        loggedInAs(stranger);
        when(loanService.overdueLoans(stranger)).thenThrow(new ForbiddenException("Library staff only"));

        assertEquals(403, dispatch(MockHttpRequest.get("/loans/overdue")).getStatus());
    }

    @Test
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        loggedInAs(LIBRARIAN);
        when(loanService.borrow(any(), any()))
                .thenThrow(new ValidationException(Map.of("copyId", "copyId is required")));

        MockHttpResponse resp = send(MockHttpRequest.post("/loans"), "{\"memberId\":7}");

        assertEquals(400, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("\"copyId\":\"copyId is required\""));
    }

    @Test
    void malformedJsonReturns400NotAStackTrace() throws Exception {
        loggedInAs(LIBRARIAN);
        MockHttpResponse resp = send(MockHttpRequest.post("/loans"), "{not json");
        assertEquals(400, resp.getStatus());
        assertFalse(resp.getContentAsString().contains("Exception"));
    }

    @Test
    void formPostIsRejectedWith415() throws Exception {
        loggedInAs(LIBRARIAN);
        MockHttpRequest req = MockHttpRequest.post("/loans").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .content("copyId=3&memberId=7".getBytes(StandardCharsets.UTF_8));
        assertEquals(415, dispatch(req).getStatus());
    }

    @Test
    void putReturnIsIdempotentAndSaysSo() throws Exception {
        loggedInAs(LIBRARIAN);
        when(loanService.returnLoan(LIBRARIAN, 55L)).thenReturn(new ReturnResultDTO(loan(55L, false), true));

        MockHttpResponse resp = dispatch(MockHttpRequest.put("/loans/55/return"));

        assertEquals(200, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("\"alreadyReturned\":true"));
        verify(loanService).returnLoan(LIBRARIAN, 55L);
    }

    @Test
    void returnOfUnknownLoanReturns404() throws Exception {
        loggedInAs(LIBRARIAN);
        when(loanService.returnLoan(LIBRARIAN, 999L)).thenThrow(new NotFoundException("Loan 999 does not exist"));

        assertEquals(404, dispatch(MockHttpRequest.put("/loans/999/return")).getStatus());
    }

    @Test
    void nonNumericIdReturns404JsonFromJaxRs() throws Exception {
        MockHttpResponse resp = dispatch(MockHttpRequest.put("/loans/abc/return"));
        assertEquals(404, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("\"status\":404"));
    }

    @Test
    void unexpectedErrorReturns500WithoutDetails() throws Exception {
        loggedInAs(LIBRARIAN);
        when(loanService.overdueLoans(LIBRARIAN)).thenThrow(new IllegalStateException("database is down: secret detail"));

        MockHttpResponse resp = dispatch(MockHttpRequest.get("/loans/overdue"));

        assertEquals(500, resp.getStatus());
        assertFalse(resp.getContentAsString().contains("secret detail"));
    }

    @Test
    void memberLoansReturns200() throws Exception {
        loggedInAs(LIBRARIAN);
        when(loanService.loansOfMember(LIBRARIAN, 7L)).thenReturn(List.of(loan(55L, true)));

        MockHttpResponse resp = dispatch(MockHttpRequest.get("/members/7/loans"));

        assertEquals(200, resp.getStatus());
        assertTrue(resp.getContentAsString().startsWith("["));
    }

    // ---------- helpers ----------

    private MockHttpResponse send(MockHttpRequest req, String json) {
        return dispatch(req.contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                .content(json.getBytes(StandardCharsets.UTF_8)));
    }

    private MockHttpResponse dispatch(MockHttpRequest req) {
        MockHttpResponse resp = new MockHttpResponse();
        dispatcher.invoke(req, resp);
        return resp;
    }

    private static LoanDTO loan(Long id, boolean open) {
        return new LoanDTO(id, 3L, "DP-1", 1L, "Design Patterns", 7L, "M-00007", "Sara",
                LocalDateTime.of(2026, 3, 1, 10, 0), LocalDate.of(2026, 3, 15),
                open ? null : LocalDateTime.of(2026, 3, 10, 9, 0), "lib", open ? null : "lib", open, 0);
    }
}
