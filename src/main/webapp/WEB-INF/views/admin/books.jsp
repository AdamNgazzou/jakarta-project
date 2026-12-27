<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Books"/></jsp:include>
<h1>Books</h1>
<div class="two-col">
    <section>
        <form method="get" action="${pageContext.request.contextPath}/admin/books" class="search">
            <input type="search" name="q" value="${fn:escapeXml(param.q)}" placeholder="Title or author" aria-label="Search books">
            <button type="submit">Find</button>
        </form>
        <table>
            <thead><tr><th>Title</th><th>Author</th><th>ISBN</th><th>Copies</th></tr></thead>
            <tbody>
            <c:forEach var="b" items="${books}">
                <tr>
                    <td><a href="${pageContext.request.contextPath}/admin/books/edit?id=${b.id}"><c:out value="${b.title}"/></a></td>
                    <td><c:out value="${b.author}"/></td>
                    <td><c:out value="${b.isbn}"/></td>
                    <td>${b.availableCopies} / ${b.totalCopies}</td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </section>
    <section class="panel">
        <h2>Add a book</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/books" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
        <label>Title <input name="title" value="${fn:escapeXml(form.title)}" required maxlength="200"> <c:if test="${not empty errors.title}"><span class="field-error"><c:out value="${errors.title}"/></span></c:if></label>
        <label>Author <input name="author" value="${fn:escapeXml(form.author)}" required maxlength="120"> <c:if test="${not empty errors.author}"><span class="field-error"><c:out value="${errors.author}"/></span></c:if></label>
        <label>ISBN <input name="isbn" value="${fn:escapeXml(form.isbn)}" required placeholder="9780201633610"> <c:if test="${not empty errors.isbn}"><span class="field-error"><c:out value="${errors.isbn}"/></span></c:if></label>
        <label>Year <input name="publicationYear" value="${form.publicationYear}" inputmode="numeric"> <c:if test="${not empty errors.publicationYear}"><span class="field-error"><c:out value="${errors.publicationYear}"/></span></c:if></label>
        <label>Category
            <select name="categoryId" required>
                <option value="">Choose…</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.id}" ${cat.id == form.categoryId ? 'selected' : ''}><c:out value="${cat.name}"/></option>
                </c:forEach>
            </select> <c:if test="${not empty errors.categoryId}"><span class="field-error"><c:out value="${errors.categoryId}"/></span></c:if>
        </label>
            <button type="submit">Add book</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
