<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Books and copies"/></jsp:include>
<div class="page-head">
    <div><h1>Books &amp; copies</h1><p>Add a title, then add one copy per physical book on the shelf.</p></div>
</div>
<div class="split">
    <section>
        <form method="get" action="${pageContext.request.contextPath}/admin/books" class="search" role="search">
            <input type="search" name="q" value="${fn:escapeXml(param.q)}" placeholder="Title or author" aria-label="Search books">
            <button type="submit">Find</button>
        </form>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Title</th><th>Author</th><th>ISBN</th><th>Copies</th></tr></thead>
            <tbody>
            <c:forEach var="b" items="${books}">
                <tr>
                    <td><span class="swatch cloth-${b.categoryId % 4}"></span><a href="${pageContext.request.contextPath}/admin/books/edit?id=${b.id}"><c:out value="${b.title}"/></a></td>
                    <td><c:out value="${b.author}"/></td>
                    <td class="code"><c:out value="${b.isbn}"/></td>
                    <td><span class="mini-shelf cloth-${b.categoryId % 4}" aria-hidden="true"><c:forEach begin="1" end="${b.totalCopies}" var="i"><i class="${i <= b.availableCopies ? '' : 'out'}"></i></c:forEach></span><span class="num">${b.availableCopies} / ${b.totalCopies}</span></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </section>
    <section class="panel">
        <h2>Add a book</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/books" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <label class="${not empty errors.title ? 'has-error' : ''}">Title <input name="title" value="${fn:escapeXml(form.title)}" required maxlength="200"> <c:if test="${not empty errors.title}"><span class="field-error"><c:out value="${errors.title}"/></span></c:if></label>
            <label class="${not empty errors.author ? 'has-error' : ''}">Author <input name="author" value="${fn:escapeXml(form.author)}" required maxlength="120"> <c:if test="${not empty errors.author}"><span class="field-error"><c:out value="${errors.author}"/></span></c:if></label>
            <label class="${not empty errors.isbn ? 'has-error' : ''}">ISBN <input name="isbn" class="code-input" value="${fn:escapeXml(form.isbn)}" required placeholder="9780201633610"> <c:if test="${not empty errors.isbn}"><span class="field-error"><c:out value="${errors.isbn}"/></span></c:if></label>
            <label class="${not empty errors.publicationYear ? 'has-error' : ''}">Year <input name="publicationYear" value="${form.publicationYear}" inputmode="numeric" placeholder="2008"> <c:if test="${not empty errors.publicationYear}"><span class="field-error"><c:out value="${errors.publicationYear}"/></span></c:if></label>
            <label class="${not empty errors.categoryId ? 'has-error' : ''}">Category
                <select name="categoryId" required>
                    <option value="">Choose a category</option>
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
