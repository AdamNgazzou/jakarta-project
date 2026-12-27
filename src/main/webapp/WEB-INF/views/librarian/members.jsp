<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Members"/></jsp:include>
<h1>Members</h1>
<div class="two-col">
    <section>
        <form method="get" action="${pageContext.request.contextPath}/librarian/members" class="search">
            <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="Name, email or member number" aria-label="Search members">
            <button type="submit">Find</button>
        </form>
        <c:choose>
            <c:when test="${empty members}"><p class="muted">No member found.</p></c:when>
            <c:otherwise>
                <table>
                    <thead><tr><th>Number</th><th>Name</th><th>Email</th><th>Open loans</th></tr></thead>
                    <tbody>
                    <c:forEach var="mb" items="${members}">
                        <tr class="${mb.active ? '' : 'inactive'}">
                            <td><c:out value="${mb.memberNo}"/></td>
                            <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${mb.id}"><c:out value="${mb.fullName}"/></a>
                                <c:if test="${not mb.active}"><span class="muted">(deactivated)</span></c:if></td>
                            <td><c:out value="${mb.email}"/></td>
                            <td>${mb.openLoans}</td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </section>
    <section class="panel">
        <h2>Register a member</h2>
        <form method="post" action="${pageContext.request.contextPath}/librarian/members" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <label>Full name <input name="fullName" value="${fn:escapeXml(form.fullName)}" required maxlength="120">
                <c:if test="${not empty errors.fullName}"><span class="field-error"><c:out value="${errors.fullName}"/></span></c:if></label>
            <label>Email <input name="email" type="email" value="${fn:escapeXml(form.email)}" required maxlength="160">
                <c:if test="${not empty errors.email}"><span class="field-error"><c:out value="${errors.email}"/></span></c:if></label>
            <button type="submit">Register</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
