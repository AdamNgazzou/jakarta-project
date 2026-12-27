<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%@ taglib prefix="lib" tagdir="/WEB-INF/tags" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Edit book"/></jsp:include>
<a class="back" href="${pageContext.request.contextPath}/admin/books">Back to books</a>
<div class="page-head">
    <div>
        <h1><c:out value="${book.title}"/></h1>
        <p>${book.availableCopies} of ${book.totalCopies} copies on the shelf · <a href="${pageContext.request.contextPath}/catalog/book?id=${book.id}">public page</a></p>
    </div>
</div>
<c:if test="${not empty copies}">
    <lib:shelf copies="${copies}" cloth="${book.categoryId}" label="${book.title}" rowsHere="true"/>
</c:if>
<div class="split">
    <section>
        <h2>Copies</h2>
        <c:choose>
            <c:when test="${empty copies}"><p class="empty">No copy yet. Add the first one below.</p></c:when>
            <c:otherwise>
                <div class="table-wrap">
                <table>
                    <thead><tr><th>Barcode</th><th>Status</th><th>Due back</th><th class="right"><span class="visually-hidden">Actions</span></th></tr></thead>
                    <tbody>
                    <c:forEach var="cp" items="${copies}">
                        <tr id="copy-${cp.id}">
                            <td class="code"><c:out value="${cp.barcode}"/></td>
                            <td><span class="stamp ${fn:toLowerCase(cp.status)}">${cp.status == 'ON_LOAN' ? 'on loan' : fn:toLowerCase(cp.status)}</span></td>
                            <td class="code"><c:out value="${cp.dueDate}"/></td>
                            <td class="right">
                                <c:if test="${cp.status == 'AVAILABLE'}">
                                    <form method="post" action="${pageContext.request.contextPath}/admin/copies" class="inline">
                                        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                                        <input type="hidden" name="action" value="lost">
                                        <input type="hidden" name="bookId" value="${book.id}">
                                        <input type="hidden" name="copyId" value="${cp.id}">
                                        <button type="submit" class="link danger-link">Mark lost</button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
                </div>
            </c:otherwise>
        </c:choose>
        <form method="post" action="${pageContext.request.contextPath}/admin/copies" class="form panel" id="add-copy">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="action" value="add">
            <input type="hidden" name="bookId" value="${book.id}">
            <div class="scan-row">
                <label>New copy barcode <input name="barcode" class="code-input" required placeholder="3610-C5" autocomplete="off"></label>
                <button type="submit">Add copy</button>
            </div>
        </form>
    </section>
    <section class="panel">
        <h2>Details</h2>
        <form method="post" action="${pageContext.request.contextPath}/admin/books/edit" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="id" value="${book.id}">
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
            <button type="submit">Save details</button>
        </form>
    </section>
</div>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
