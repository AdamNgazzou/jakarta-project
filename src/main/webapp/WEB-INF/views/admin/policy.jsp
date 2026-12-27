<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Loan policy"/></jsp:include>
<section class="narrow">
    <h1>Loan policy</h1>
    <p class="muted">Applies to new loans. Existing loans keep the due date they were given.</p>
    <form method="post" action="${pageContext.request.contextPath}/admin/policy" class="form">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
        <label>Loan period (days)
            <input name="loanDays" value="${not empty rawLoanDays ? fn:escapeXml(rawLoanDays) : form.loanDays}" required inputmode="numeric">
            <c:if test="${not empty errors.loanDays}"><span class="field-error"><c:out value="${errors.loanDays}"/></span></c:if>
        </label>
        <label>Maximum open loans per member
            <input name="maxActiveLoans" value="${not empty rawMaxActiveLoans ? fn:escapeXml(rawMaxActiveLoans) : form.maxActiveLoans}" required inputmode="numeric">
            <c:if test="${not empty errors.maxActiveLoans}"><span class="field-error"><c:out value="${errors.maxActiveLoans}"/></span></c:if>
        </label>
        <button type="submit">Save policy</button>
    </form>
</section>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
