<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Catalogue"/></jsp:include>
<h1>Catalogue</h1>
<form method="get" action="${pageContext.request.contextPath}/catalog" class="search">
    <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="Title or author" aria-label="Search">
    <select name="category" aria-label="Category">
        <option value="">All categories</option>
        <c:forEach var="cat" items="${categories}">
            <option value="${cat.id}" ${cat.id == selectedCategory ? 'selected' : ''}><c:out value="${cat.name}"/></option>
        </c:forEach>
    </select>
    <button type="submit">Search</button>
</form>
<c:choose>
    <c:when test="${empty books}">
        <p class="muted">No book matches your search.</p>
    </c:when>
    <c:otherwise>
        <table>
            <thead><tr><th>Title</th><th>Author</th><th>Category</th><th>Year</th><th>Available</th></tr></thead>
            <tbody>
            <c:forEach var="b" items="${books}">
                <tr>
                    <td><a href="${pageContext.request.contextPath}/catalog/book?id=${b.id}"><c:out value="${b.title}"/></a></td>
                    <td><c:out value="${b.author}"/></td>
                    <td><c:out value="${b.category}"/></td>
                    <td><c:out value="${b.publicationYear}"/></td>
                    <td><span class="${b.availableCopies > 0 ? 'ok' : 'warn'}">${b.availableCopies} / ${b.totalCopies}</span></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
