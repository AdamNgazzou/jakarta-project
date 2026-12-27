<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="${book.title}"/></jsp:include>
<p><a href="${pageContext.request.contextPath}/catalog">&larr; Catalogue</a></p>
<h1><c:out value="${book.title}"/></h1>
<dl class="facts">
    <dt>Author</dt><dd><c:out value="${book.author}"/></dd>
    <dt>ISBN</dt><dd><c:out value="${book.isbn}"/></dd>
    <dt>Category</dt><dd><c:out value="${book.category}"/></dd>
    <dt>Year</dt><dd><c:out value="${book.publicationYear}"/></dd>
    <dt>Available</dt><dd>${book.availableCopies} of ${book.totalCopies} copies</dd>
</dl>
<h2>Copies</h2>
<c:choose>
    <c:when test="${empty copies}"><p class="muted">The library has no copy of this book yet.</p></c:when>
    <c:otherwise>
        <table>
            <thead><tr><th>Barcode</th><th>Status</th><th>Due back</th></tr></thead>
            <tbody>
            <c:forEach var="cp" items="${copies}">
                <tr>
                    <td><c:out value="${cp.barcode}"/></td>
                    <td><span class="status ${fn:toLowerCase(cp.status)}">${cp.status}</span></td>
                    <td><c:out value="${cp.dueDate}"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:otherwise>
</c:choose>
<c:if test="${sessionScope.user.role == 'ADMIN'}">
    <p><a class="button" href="${pageContext.request.contextPath}/admin/books/edit?id=${book.id}">Edit book and copies</a></p>
</c:if>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
