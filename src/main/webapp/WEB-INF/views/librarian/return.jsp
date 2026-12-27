<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Return"/></jsp:include>
<h1>Return desk</h1>
<form method="get" action="${pageContext.request.contextPath}/librarian/return" class="search">
    <input name="barcode" value="${fn:escapeXml(barcode)}" placeholder="Copy barcode" aria-label="Copy barcode" required autofocus>
    <button type="submit">Find loan</button>
</form>
<c:if test="${not empty errors.barcode}"><span class="field-error"><c:out value="${errors.barcode}"/></span></c:if>
<c:if test="${not empty loan}">
    <section class="panel">
        <h2>Open loan</h2>
        <dl class="facts">
            <dt>Copy</dt><dd><c:out value="${loan.barcode}"/>: <c:out value="${loan.bookTitle}"/></dd>
            <dt>Member</dt><dd><c:out value="${loan.memberName}"/> (<c:out value="${loan.memberNo}"/>)</dd>
            <dt>Borrowed</dt><dd><c:out value="${loan.borrowedAt.toLocalDate()}"/> by <c:out value="${loan.checkedOutBy}"/></dd>
            <dt>Due</dt><dd><c:out value="${loan.dueDate}"/>
                <c:if test="${loan.daysOverdue > 0}"><span class="warn">${loan.daysOverdue} day(s) late</span></c:if></dd>
        </dl>
        <%-- The loan id goes in the form, so submitting twice returns the SAME loan twice:
             the second submit is reported as "already returned" and changes nothing. --%>
        <form method="post" action="${pageContext.request.contextPath}/librarian/return">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="loanId" value="${loan.id}">
            <button type="submit">Confirm return</button>
        </form>
    </section>
</c:if>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
