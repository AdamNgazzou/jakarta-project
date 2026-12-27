<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%@ taglib prefix="lib" tagdir="/WEB-INF/tags" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="${book.title}"/></jsp:include>
<a class="back" href="${pageContext.request.contextPath}/catalog">Back to the catalogue</a>
<div class="page-head">
    <div>
        <h1><c:out value="${book.title}"/></h1>
        <p><c:out value="${book.author}"/><c:if test="${not empty book.publicationYear}">, <span class="num">${book.publicationYear}</span></c:if></p>
        <div class="inline-stats">
            <span><strong>${book.availableCopies}</strong> of <strong>${book.totalCopies}</strong> on the shelf</span>
            <span><span class="swatch cloth-${book.categoryId % 4}"></span><c:out value="${book.category}"/></span>
            <span>ISBN <span class="code"><c:out value="${book.isbn}"/></span></span>
        </div>
    </div>
    <c:if test="${sessionScope.user.role == 'ADMIN'}">
        <a class="button secondary" href="${pageContext.request.contextPath}/admin/books/edit?id=${book.id}">Edit book and copies</a>
    </c:if>
</div>
<c:choose>
    <c:when test="${empty copies}"><p class="empty">The library has no copy of this book yet.</p></c:when>
    <c:otherwise>
        <lib:shelf copies="${copies}" cloth="${book.categoryId}" label="${book.title}" rowsHere="true"/>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Barcode</th><th>Status</th><th>Due back</th></tr></thead>
            <tbody>
            <c:forEach var="cp" items="${copies}">
                <tr id="copy-${cp.id}">
                    <td class="code"><c:out value="${cp.barcode}"/></td>
                    <td><span class="stamp ${fn:toLowerCase(cp.status)}">${cp.status == 'ON_LOAN' ? 'on loan' : fn:toLowerCase(cp.status)}</span></td>
                    <td class="code"><c:out value="${cp.dueDate}"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
