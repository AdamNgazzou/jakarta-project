<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Checkout"/></jsp:include>
<h1>Checkout desk</h1>
<c:set var="m" value="${desk.selectedMember}"/>
<div class="two-col">
    <section class="panel">
        <h2>1. Member</h2>
        <c:choose>
            <c:when test="${not empty m}">
                <p class="selected">
                    <strong><c:out value="${m.fullName}"/></strong> <span class="muted"><c:out value="${m.memberNo}"/></span><br>
                    ${m.openLoans} open loan(s)
                    <c:if test="${not m.active}"><span class="warn">deactivated, cannot borrow</span></c:if>
                </p>
                <form method="post" action="${pageContext.request.contextPath}/librarian/checkout" class="inline">
                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                    <input type="hidden" name="action" value="clear">
                    <button type="submit" class="secondary">Change member</button>
                </form>
            </c:when>
            <c:otherwise>
                <form method="post" action="${pageContext.request.contextPath}/librarian/checkout" class="form">
                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                    <input type="hidden" name="action" value="selectMember">
                    <label>Member number
                        <input name="memberNo" value="${fn:escapeXml(memberNo)}" placeholder="M-00001" required autofocus>
                        <c:if test="${not empty errors.memberNo}"><span class="field-error"><c:out value="${errors.memberNo}"/></span></c:if>
                    </label>
                    <button type="submit">Select member</button>
                </form>
                <p class="muted">Don't know the number? <a href="${pageContext.request.contextPath}/librarian/members">Find the member</a>.</p>
            </c:otherwise>
        </c:choose>
    </section>
    <section class="panel">
        <h2>2. Copy</h2>
        <form method="post" action="${pageContext.request.contextPath}/librarian/checkout" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="action" value="borrow">
            <label>Copy barcode
                <input name="barcode" value="${fn:escapeXml(barcode)}" placeholder="3610-C1" required ${empty m ? 'disabled' : 'autofocus'}>
                <c:if test="${not empty errors.barcode}"><span class="field-error"><c:out value="${errors.barcode}"/></span></c:if>
            </label>
            <button type="submit" ${empty m ? 'disabled' : ''}>Lend copy</button>
        </form>
    </section>
</div>

<h2>Lent at this desk (this session)</h2>
<c:choose>
    <c:when test="${empty desk.loansThisSession}"><p class="muted">Nothing yet.</p></c:when>
    <c:otherwise>
        <table>
            <thead><tr><th>Copy</th><th>Book</th><th>Member</th><th>Due</th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${desk.loansThisSession}">
            <tr>
                <td><c:out value="${l.barcode}"/></td>
                <td><a href="${pageContext.request.contextPath}/catalog/book?id=${l.bookId}"><c:out value="${l.bookTitle}"/></a></td>
                <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${l.memberId}"><c:out value="${l.memberName}"/></a> <span class="muted"><c:out value="${l.memberNo}"/></span></td>
                <td><c:out value="${l.dueDate}"/></td>
            </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
