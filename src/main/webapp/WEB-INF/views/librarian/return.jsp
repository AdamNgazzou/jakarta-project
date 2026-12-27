<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%@ taglib prefix="lib" tagdir="/WEB-INF/tags" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Return"/></jsp:include>
<div class="page-head">
    <div>
        <h1>Return desk</h1>
        <p>Scan the copy that came back, check the loan, confirm.</p>
    </div>
</div>

<div class="desk">
    <section class="panel step ${not empty loan ? 'done' : ''}" aria-labelledby="step-scan">
        <span class="step-n" aria-hidden="true">1</span>
        <h2 id="step-scan">Copy</h2>
        <form method="get" action="${pageContext.request.contextPath}/librarian/return" class="form">
            <div class="scan-row">
                <label class="${not empty errors.barcode ? 'has-error' : ''}">Barcode
                    <input name="barcode" class="code-input" value="${fn:escapeXml(barcode)}" placeholder="3610-C1" required autofocus autocomplete="off">
                    <c:if test="${not empty errors.barcode}"><span class="field-error"><c:out value="${errors.barcode}"/></span></c:if>
                </label>
                <button type="submit">Find loan</button>
            </div>
        </form>
    </section>

    <section class="panel step" aria-labelledby="step-confirm">
        <span class="step-n" aria-hidden="true">2</span>
        <h2 id="step-confirm">Confirm</h2>
        <c:choose>
            <c:when test="${not empty loan}">
                <dl class="facts">
                    <dt>Copy</dt><dd><span class="code"><c:out value="${loan.barcode}"/></span> · <c:out value="${loan.bookTitle}"/></dd>
                    <dt>Borrower</dt><dd><c:out value="${loan.memberName}"/> <span class="code muted"><c:out value="${loan.memberNo}"/></span></dd>
                    <dt>Lent</dt><dd><span class="code"><c:out value="${loan.borrowedAt.toLocalDate()}"/></span> by <c:out value="${loan.checkedOutBy}"/></dd>
                    <dt>Due</dt><dd><span class="code"><c:out value="${loan.dueDate}"/></span>
                        <c:if test="${loan.daysOverdue > 0}"><c:set var="l" value="${loan}"/>
                            <span class="stamp ${l.daysOverdue > 21 ? 'late-3' : (l.daysOverdue > 7 ? 'late-2' : 'late-1')}">${loan.daysOverdue} ${loan.daysOverdue == 1 ? 'day' : 'days'} late</span></c:if></dd>
                </dl>
                <%-- The loan id goes in the form, so submitting twice returns the SAME loan twice:
                     the second submit is reported as "already returned" and changes nothing. --%>
                <form method="post" action="${pageContext.request.contextPath}/librarian/return">
                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                    <input type="hidden" name="loanId" value="${loan.id}">
                    <button type="submit">Confirm return</button>
                </form>
            </c:when>
            <c:otherwise><p class="muted">The open loan for the scanned copy appears here.</p></c:otherwise>
        </c:choose>
    </section>
</div>

<c:if test="${not empty shelfBook}">
    <h2>On the shelf: <a href="${pageContext.request.contextPath}/catalog/book?id=${shelfBook.id}"><c:out value="${shelfBook.title}"/></a></h2>
    <lib:shelf copies="${shelfCopies}" cloth="${shelfBook.categoryId}" label="${shelfBook.title}"/>
</c:if>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
