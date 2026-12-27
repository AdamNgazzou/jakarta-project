<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="${member.fullName}"/></jsp:include>
<p><a href="${pageContext.request.contextPath}/librarian/members">&larr; Members</a></p>
<h1><c:out value="${member.fullName}"/> <span class="muted"><c:out value="${member.memberNo}"/></span></h1>
<dl class="facts">
    <dt>Email</dt><dd><c:out value="${member.email}"/></dd>
    <dt>Registered</dt><dd><c:out value="${member.registeredOn}"/></dd>
    <dt>Status</dt><dd>${member.active ? 'Active' : 'Deactivated'}</dd>
    <dt>Open loans</dt><dd>${member.openLoans}</dd>
</dl>
<p>
    <c:if test="${member.active}">
        <a class="button" href="${pageContext.request.contextPath}/librarian/checkout?memberId=${member.id}">Lend a copy to this member</a>
    </c:if>
    <c:if test="${sessionScope.user.role == 'ADMIN'}">
        <form method="post" action="${pageContext.request.contextPath}/admin/members/status" class="inline">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="id" value="${member.id}">
            <input type="hidden" name="active" value="${not member.active}">
            <button type="submit" class="secondary">${member.active ? 'Deactivate member' : 'Reactivate member'}</button>
        </form>
    </c:if>
</p>
<h2>Loan history</h2>
<c:choose>
    <c:when test="${empty loans}"><p class="muted">No loans yet.</p></c:when>
    <c:otherwise>
        <table>
            <thead><tr><th>Copy</th><th>Book</th><th>Borrowed</th><th>Due</th><th>Returned</th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${loans}">
                <tr>
                    <td><c:out value="${l.barcode}"/></td>
                    <td><c:out value="${l.bookTitle}"/></td>
                    <td><c:out value="${l.borrowedAt.toLocalDate()}"/></td>
                    <td><c:out value="${l.dueDate}"/> <c:if test="${l.daysOverdue > 0}"><span class="warn">${l.daysOverdue} day(s) late</span></c:if></td>
                    <td>
                        <c:choose>
                            <c:when test="${l.open}"><a href="${pageContext.request.contextPath}/librarian/return?barcode=${fn:escapeXml(l.barcode)}">Return now</a></c:when>
                            <c:otherwise><c:out value="${l.returnedAt.toLocalDate()}"/></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
