<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Loan policy"/></jsp:include>
<div class="page-head">
    <div><h1>Loan policy</h1><p>Applies to new loans. A loan keeps the due date it was given.</p></div>
</div>
<section class="panel" id="policy-panel">
    <form method="post" action="${pageContext.request.contextPath}/admin/policy" class="form">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
        <label class="${not empty errors.loanDays ? 'has-error' : ''}">Loan period, in days
            <input name="loanDays" class="num" value="${not empty rawLoanDays ? fn:escapeXml(rawLoanDays) : form.loanDays}" required inputmode="numeric">
            <c:if test="${not empty errors.loanDays}"><span class="field-error"><c:out value="${errors.loanDays}"/></span></c:if>
        </label>
        <label class="${not empty errors.maxActiveLoans ? 'has-error' : ''}">Most copies one member may hold at once
            <input name="maxActiveLoans" class="num" value="${not empty rawMaxActiveLoans ? fn:escapeXml(rawMaxActiveLoans) : form.maxActiveLoans}" required inputmode="numeric">
            <c:if test="${not empty errors.maxActiveLoans}"><span class="field-error"><c:out value="${errors.maxActiveLoans}"/></span></c:if>
        </label>
        <button type="submit">Save policy</button>
    </form>
</section>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
