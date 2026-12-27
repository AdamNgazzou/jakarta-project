<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Staff accounts"/></jsp:include>
<h1>Staff accounts</h1>
<div class="two-col">
    <section>
        <table>
            <thead><tr><th>Username</th><th>Role</th><th>Status</th><th></th></tr></thead>
            <tbody>
            <c:forEach var="u" items="${users}">
                <tr class="${u.enabled ? '' : 'inactive'}">
                    <td><c:out value="${u.username}"/></td>
                    <td><c:out value="${u.role}"/></td>
                    <td>${u.enabled ? 'enabled' : 'disabled'}</td>
                    <td>
                        <c:if test="${u.id != sessionScope.user.id}">
                            <form method="post" action="${pageContext.request.contextPath}/admin/users" class="inline">
                                <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                                <input type="hidden" name="id" value="${u.id}">
                                <input type="hidden" name="action" value="${u.enabled ? 'disable' : 'enable'}">
                                <button type="submit" class="link">${u.enabled ? 'Disable' : 'Enable'}</button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </section>
    <section class="panel">
        <h2>New account</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/users" class="form" autocomplete="off">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="action" value="create">
            <label>Username <input name="username" value="${fn:escapeXml(form.username)}" required> <c:if test="${not empty errors.username}"><span class="field-error"><c:out value="${errors.username}"/></span></c:if></label>
            <label>Password <input name="password" type="password" required minlength="10" autocomplete="new-password"> <c:if test="${not empty errors.password}"><span class="field-error"><c:out value="${errors.password}"/></span></c:if></label>
            <label>Role
                <select name="role">
                    <option value="LIBRARIAN" ${form.role == 'ADMIN' ? '' : 'selected'}>Librarian</option>
                    <option value="ADMIN" ${form.role == 'ADMIN' ? 'selected' : ''}>Admin</option>
                </select> <c:if test="${not empty errors.role}"><span class="field-error"><c:out value="${errors.role}"/></span></c:if>
            </label>
            <button type="submit">Create account</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
