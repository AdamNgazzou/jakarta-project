<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Dashboard"/></jsp:include>
<h1>Librarian dashboard</h1>
<div class="cards">
    <div class="card"><span class="big">${openCount}</span> copies on loan</div>
    <div class="card ${empty overdue ? '' : 'danger'}"><span class="big">${fn:length(overdue)}</span> overdue</div>
    <a class="card action" href="${pageContext.request.contextPath}/librarian/checkout">Check out &rarr;</a>
    <a class="card action" href="${pageContext.request.contextPath}/librarian/return">Return &rarr;</a>
</div>

<h2>Overdue loans</h2>
<c:choose>
    <c:when test="${empty overdue}"><p class="muted">Nothing overdue.</p></c:when>
    <c:otherwise>
        <table>
            <thead><tr><th>Copy</th><th>Book</th><th>Member</th><th>Due</th><th>Days late</th><th></th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${overdue}">
            <tr>
                <td><c:out value="${l.barcode}"/></td>
                <td><a href="${pageContext.request.contextPath}/catalog/book?id=${l.bookId}"><c:out value="${l.bookTitle}"/></a></td>
                <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${l.memberId}"><c:out value="${l.memberName}"/></a> <span class="muted"><c:out value="${l.memberNo}"/></span></td>
                <td><c:out value="${l.dueDate}"/></td>
                <td class="warn">${l.daysOverdue}</td>
                <td><a href="${pageContext.request.contextPath}/librarian/return?barcode=${fn:escapeXml(l.barcode)}">Return</a></td>
            </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:otherwise>
</c:choose>

<h2>Latest checkouts</h2>
<c:choose>
    <c:when test="${empty recent}"><p class="muted">No loans yet.</p></c:when>
    <c:otherwise>
        <table>
            <thead><tr><th>Copy</th><th>Book</th><th>Member</th><th>Due</th><th>Status</th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${recent}">
            <tr>
                <td><c:out value="${l.barcode}"/></td>
                <td><a href="${pageContext.request.contextPath}/catalog/book?id=${l.bookId}"><c:out value="${l.bookTitle}"/></a></td>
                <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${l.memberId}"><c:out value="${l.memberName}"/></a> <span class="muted"><c:out value="${l.memberNo}"/></span></td>
                <td><c:out value="${l.dueDate}"/></td>
                <td>
                    <c:choose>
                        <c:when test="${not l.open}"><span class="status available">returned</span></c:when>
                        <c:when test="${l.daysOverdue > 0}"><span class="status lost">overdue</span></c:when>
                        <c:otherwise><span class="status on_loan">on loan</span></c:otherwise>
                    </c:choose>
                </td>
            </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
