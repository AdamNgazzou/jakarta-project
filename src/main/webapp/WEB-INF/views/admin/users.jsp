<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Staff accounts"/></jsp:include>
<div class="page-head">
    <div><h1>Staff accounts</h1><p>Librarians run the desk. Admins also manage the catalogue, staff and loan policy.</p></div>
</div>
<div class="split">
    <section>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Username</th><th>Role</th><th>Status</th><th class="right"><span class="visually-hidden">Actions</span></th></tr></thead>
            <tbody>
            <c:forEach var="u" items="${users}">
                <tr class="${u.enabled ? '' : 'inactive'}">
                    <td><c:out value="${u.username}"/><c:if test="${u.id == sessionScope.user.id}"> <span class="muted">(you)</span></c:if></td>
                    <td><c:out value="${fn:toLowerCase(u.role)}"/></td>
                    <td><span class="stamp ${u.enabled ? 'available' : 'inactive'}">${u.enabled ? 'enabled' : 'disabled'}</span></td>
                    <td class="right">
                        <c:if test="${u.id != sessionScope.user.id}">
                            <form method="post" action="${pageContext.request.contextPath}/admin/users" class="inline">
                                <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                                <input type="hidden" name="id" value="${u.id}">
                                <input type="hidden" name="action" value="${u.enabled ? 'disable' : 'enable'}">
                                <button type="submit" class="link ${u.enabled ? 'danger-link' : ''}">${u.enabled ? 'Disable' : 'Enable'}</button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </section>
    <section class="panel">
        <h2>New account</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/users" class="form" autocomplete="off">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="action" value="create">
            <label class="${not empty errors.username ? 'has-error' : ''}">Username <input name="username" value="${fn:escapeXml(form.username)}" required> <c:if test="${not empty errors.username}"><span class="field-error"><c:out value="${errors.username}"/></span></c:if></label>
            <label class="${not empty errors.password ? 'has-error' : ''}">Password <input name="password" type="password" required minlength="10" autocomplete="new-password"> <c:if test="${not empty errors.password}"><span class="field-error"><c:out value="${errors.password}"/></span></c:if>
                <span class="muted">At least 10 characters.</span></label>
            <label class="${not empty errors.role ? 'has-error' : ''}">Role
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
