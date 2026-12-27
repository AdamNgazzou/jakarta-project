<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Dashboard"/></jsp:include>
<div class="page-head">
    <div>
        <h1>Today at the desk</h1>
        <p class="lead-line">
            <strong class="num">${openCount}</strong> ${openCount == 1 ? 'copy is' : 'copies are'} out on loan<c:choose>
            <c:when test="${empty overdue}">, none overdue.</c:when>
            <c:otherwise>, <strong class="late num">${fn:length(overdue)}</strong> overdue.</c:otherwise></c:choose>
        </p>
    </div>
    <div class="quick">
        <a class="button" href="${pageContext.request.contextPath}/librarian/checkout">Check out a copy</a>
        <a class="button secondary" href="${pageContext.request.contextPath}/librarian/return">Take a return</a>
    </div>
</div>

<h2>Overdue loans</h2>
<c:choose>
    <c:when test="${empty overdue}"><p class="empty">Nothing is overdue. Every copy on loan is still within its loan period.</p></c:when>
    <c:otherwise>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Late</th><th>Copy</th><th>Book</th><th>Member</th><th>Was due</th><th class="right">Action</th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${overdue}">
                <tr>
                    <td><span class="stamp ${l.daysOverdue > 21 ? 'late-3' : (l.daysOverdue > 7 ? 'late-2' : 'late-1')}">${l.daysOverdue} ${l.daysOverdue == 1 ? 'day' : 'days'} late</span></td>
                    <td class="code"><c:out value="${l.barcode}"/></td>
                    <td><a href="${pageContext.request.contextPath}/catalog/book?id=${l.bookId}"><c:out value="${l.bookTitle}"/></a></td>
                    <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${l.memberId}"><c:out value="${l.memberName}"/></a>
                        <span class="code muted"><c:out value="${l.memberNo}"/></span></td>
                    <td class="code"><c:out value="${l.dueDate}"/></td>
                    <td class="right"><a href="${pageContext.request.contextPath}/librarian/return?barcode=${fn:escapeXml(l.barcode)}">Take return</a></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </c:otherwise>
</c:choose>

<h2>Latest checkouts</h2>
<c:choose>
    <c:when test="${empty recent}"><p class="empty">No loans yet. Lend the first copy from the <a href="${pageContext.request.contextPath}/librarian/checkout">checkout desk</a>.</p></c:when>
    <c:otherwise>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Copy</th><th>Book</th><th>Member</th><th>Lent</th><th>Due</th><th>Status</th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${recent}">
                <tr>
                    <td class="code"><c:out value="${l.barcode}"/></td>
                    <td><a href="${pageContext.request.contextPath}/catalog/book?id=${l.bookId}"><c:out value="${l.bookTitle}"/></a></td>
                    <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${l.memberId}"><c:out value="${l.memberName}"/></a>
                        <span class="code muted"><c:out value="${l.memberNo}"/></span></td>
                    <td class="code"><c:out value="${l.borrowedAt.toLocalDate()}"/></td>
                    <td class="code"><c:out value="${l.dueDate}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${not l.open}"><span class="stamp returned">returned</span></c:when>
                            <c:when test="${l.daysOverdue > 0}"><span class="stamp ${l.daysOverdue > 21 ? 'late-3' : (l.daysOverdue > 7 ? 'late-2' : 'late-1')}">overdue</span></c:when>
                            <c:otherwise><span class="stamp out">on loan</span></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
