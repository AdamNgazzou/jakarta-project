<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Members"/></jsp:include>
<div class="page-head">
    <div><h1>Members</h1><p>Find a borrower by name, email or member number, or register a new one.</p></div>
</div>
<div class="split">
    <section>
        <form method="get" action="${pageContext.request.contextPath}/librarian/members" class="search" role="search">
            <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="Name, email or M-00001" aria-label="Search members">
            <button type="submit">Find</button>
        </form>
        <c:choose>
            <c:when test="${empty members}"><p class="empty">No member matches. Check the spelling, or register them on the right.</p></c:when>
            <c:otherwise>
                <div class="table-wrap">
                <table>
                    <thead><tr><th>Number</th><th>Name</th><th>Email</th><th class="right">Open loans</th></tr></thead>
                    <tbody>
                    <c:forEach var="mb" items="${members}">
                        <tr class="${mb.active ? '' : 'inactive'}">
                            <td class="code"><c:out value="${mb.memberNo}"/></td>
                            <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${mb.id}"><c:out value="${mb.fullName}"/></a>
                                <c:if test="${not mb.active}"> <span class="stamp inactive">deactivated</span></c:if></td>
                            <td><c:out value="${mb.email}"/></td>
                            <td class="right num">${mb.openLoans}</td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
    <section class="panel">
        <h2>Register a member</h2>
        <form method="post" action="${pageContext.request.contextPath}/librarian/members" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <label class="${not empty errors.fullName ? 'has-error' : ''}">Full name <input name="fullName" value="${fn:escapeXml(form.fullName)}" required maxlength="120" autocomplete="off">
                <c:if test="${not empty errors.fullName}"><span class="field-error"><c:out value="${errors.fullName}"/></span></c:if></label>
            <label class="${not empty errors.email ? 'has-error' : ''}">Email <input name="email" type="email" value="${fn:escapeXml(form.email)}" required maxlength="160" autocomplete="off">
                <c:if test="${not empty errors.email}"><span class="field-error"><c:out value="${errors.email}"/></span></c:if></label>
            <button type="submit">Register</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
