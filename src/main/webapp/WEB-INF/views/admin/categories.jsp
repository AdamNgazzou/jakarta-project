<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Categories"/></jsp:include>
<div class="page-head">
    <div><h1>Categories</h1><p>Each category has its own bookcloth colour, used for its spines everywhere in the app.</p></div>
</div>
<div class="split">
    <section>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Category</th><th class="right">Books</th></tr></thead>
            <tbody>
            <c:forEach var="cat" items="${categories}">
                <tr><td><span class="swatch cloth-${cat.id % 4}"></span><a href="${pageContext.request.contextPath}/catalog?category=${cat.id}"><c:out value="${cat.name}"/></a></td><td class="right num">${cat.bookCount}</td></tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </section>
    <section class="panel">
        <h2>New category</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/categories" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <label class="${not empty errors.name ? 'has-error' : ''}">Name <input name="name" value="${fn:escapeXml(form.name)}" required maxlength="80"> <c:if test="${not empty errors.name}"><span class="field-error"><c:out value="${errors.name}"/></span></c:if></label>
            <button type="submit">Create category</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
