<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Edit book"/></jsp:include>
<p><a href="${pageContext.request.contextPath}/admin/books">&larr; Books</a></p>
<h1><c:out value="${book.title}"/></h1>
<div class="two-col">
    <section class="panel">
        <h2>Details</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/books/edit" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="id" value="${book.id}">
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
            <button type="submit">Save</button>
        </form>
    </section>
    <section class="panel">
        <h2>Copies</h2>
        <table>
            <thead><tr><th>Barcode</th><th>Status</th><th>Due</th><th></th></tr></thead>
            <tbody>
            <c:forEach var="cp" items="${copies}">
                <tr>
                    <td><c:out value="${cp.barcode}"/></td>
                    <td><span class="status ${fn:toLowerCase(cp.status)}">${cp.status}</span></td>
                    <td><c:out value="${cp.dueDate}"/></td>
                    <td>
                        <c:if test="${cp.status == 'AVAILABLE'}">
                            <form method="post" action="${pageContext.request.contextPath}/admin/copies" class="inline">
                                <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                                <input type="hidden" name="action" value="lost">
                                <input type="hidden" name="bookId" value="${book.id}">
                                <input type="hidden" name="copyId" value="${cp.id}">
                                <button type="submit" class="link">Mark lost</button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        <form method="post" action="${pageContext.request.contextPath}/admin/copies" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="action" value="add">
            <input type="hidden" name="bookId" value="${book.id}">
            <label>New copy barcode <input name="barcode" required placeholder="3610-C5"></label>
            <button type="submit">Add copy</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
