<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="${member.fullName}"/></jsp:include>
<a class="back" href="${pageContext.request.contextPath}/librarian/members">Back to members</a>
<div class="page-head">
    <div>
        <h1><c:out value="${member.fullName}"/></h1>
        <div class="inline-stats">
            <span class="code"><c:out value="${member.memberNo}"/></span>
            <span><c:out value="${member.email}"/></span>
            <span>Member since <span class="code"><c:out value="${member.registeredOn}"/></span></span>
            <span><strong>${member.openLoans}</strong> open ${member.openLoans == 1 ? 'loan' : 'loans'}</span>
            <c:if test="${not member.active}"><span class="stamp inactive">deactivated</span></c:if>
        </div>
    </div>
    <c:if test="${member.active}">
        <a class="button" href="${pageContext.request.contextPath}/librarian/checkout?memberId=${member.id}">Lend a copy to this member</a>
    </c:if>
</div>
<h2>Loan history</h2>
<c:choose>
    <c:when test="${empty loans}"><p class="empty">No loans yet.</p></c:when>
    <c:otherwise>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Copy</th><th>Book</th><th>Lent</th><th>Due</th><th>Returned</th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${loans}">
                <tr>
                    <td class="code"><c:out value="${l.barcode}"/></td>
                    <td><a href="${pageContext.request.contextPath}/catalog/book?id=${l.bookId}"><c:out value="${l.bookTitle}"/></a></td>
                    <td class="code"><c:out value="${l.borrowedAt.toLocalDate()}"/></td>
                    <td><span class="code"><c:out value="${l.dueDate}"/></span>
                        <c:if test="${l.daysOverdue > 0}"> <span class="stamp ${l.daysOverdue > 21 ? 'late-3' : (l.daysOverdue > 7 ? 'late-2' : 'late-1')}">${l.daysOverdue} ${l.daysOverdue == 1 ? 'day' : 'days'} late</span></c:if></td>
                    <td>
                        <c:choose>
                            <c:when test="${l.open}"><a href="${pageContext.request.contextPath}/librarian/return?barcode=${fn:escapeXml(l.barcode)}">Take return</a></c:when>
                            <c:otherwise><span class="stamp returned">returned</span> <span class="code muted"><c:out value="${l.returnedAt.toLocalDate()}"/></span></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </c:otherwise>
</c:choose>
<c:if test="${sessionScope.user.role == 'ADMIN'}">
    <div class="danger-zone">
        <p>${member.active ? 'A deactivated member keeps their history but cannot borrow.' : 'Reactivating lets this member borrow again.'}</p>
        <form method="post" action="${pageContext.request.contextPath}/admin/members/status" class="inline">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="id" value="${member.id}">
            <input type="hidden" name="active" value="${not member.active}">
            <button type="submit" class="${member.active ? 'danger' : 'secondary'}">${member.active ? 'Deactivate member' : 'Reactivate member'}</button>
        </form>
    </div>
</c:if>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
