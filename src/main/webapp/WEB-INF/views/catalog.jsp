<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Catalogue"/></jsp:include>
<div class="page-head">
    <div>
        <h1>Catalogue</h1>
        <p>Search by title or author. The little shelf next to each book shows its copies: filled ones are on the shelf, outlined ones are out on loan.</p>
    </div>
</div>
<form method="get" action="${pageContext.request.contextPath}/catalog" class="search" role="search">
    <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="Title or author, e.g. patterns" aria-label="Title or author">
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
        <p class="empty">No book matches <c:if test="${not empty q}">“<c:out value="${q}"/>”</c:if>. Try a shorter word, or <a href="${pageContext.request.contextPath}/catalog">show every book</a>.</p>
    </c:when>
    <c:otherwise>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Title</th><th>Author</th><th>Category</th><th class="right">Year</th><th>On the shelf</th></tr></thead>
            <tbody>
            <c:forEach var="b" items="${books}">
                <tr>
                    <td><a href="${pageContext.request.contextPath}/catalog/book?id=${b.id}"><c:out value="${b.title}"/></a></td>
                    <td><c:out value="${b.author}"/></td>
                    <td><span class="swatch cloth-${b.categoryId % 4}"></span><c:out value="${b.category}"/></td>
                    <td class="right num"><c:out value="${b.publicationYear}"/></td>
                    <td>
                        <span class="mini-shelf cloth-${b.categoryId % 4}" aria-hidden="true"><c:forEach begin="1" end="${b.totalCopies}" var="i"><i class="${i <= b.availableCopies ? '' : 'out'}"></i></c:forEach></span>
                        <span class="num">${b.availableCopies} of ${b.totalCopies}</span>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
