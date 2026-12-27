<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Categories"/></jsp:include>
<h1>Categories</h1>
<div class="two-col">
    <section>
        <table>
            <thead><tr><th>Name</th><th>Books</th></tr></thead>
            <tbody>
            <c:forEach var="cat" items="${categories}">
                <tr><td><a href="${pageContext.request.contextPath}/catalog?category=${cat.id}"><c:out value="${cat.name}"/></a></td><td>${cat.bookCount}</td></tr>
            </c:forEach>
            </tbody>
        </table>
    </section>
    <section class="panel">
        <h2>New category</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/categories" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <label>Name <input name="name" value="${fn:escapeXml(form.name)}" required maxlength="80"> <c:if test="${not empty errors.name}"><span class="field-error"><c:out value="${errors.name}"/></span></c:if></label>
            <button type="submit">Create</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
