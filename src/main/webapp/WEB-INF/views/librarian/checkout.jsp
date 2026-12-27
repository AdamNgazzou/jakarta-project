<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%@ taglib prefix="lib" tagdir="/WEB-INF/tags" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Check out"/></jsp:include>
<c:set var="m" value="${desk.selectedMember}"/>
<div class="page-head">
    <div>
        <h1>Checkout desk</h1>
        <p>Choose the borrower once, then scan each copy they take.</p>
    </div>
</div>

<div class="desk">
    <section class="panel step ${not empty m ? 'done' : ''}" aria-labelledby="step-member">
        <span class="step-n" aria-hidden="true">1</span>
        <h2 id="step-member">Borrower</h2>
        <c:choose>
            <c:when test="${not empty m}">
                <div class="member-card">
                    <strong><c:out value="${m.fullName}"/></strong>
                    <span class="code muted"><c:out value="${m.memberNo}"/></span>
                    <span class="muted">${m.openLoans} open ${m.openLoans == 1 ? 'loan' : 'loans'}</span>
                    <c:if test="${not m.active}"><span class="stamp inactive">deactivated</span></c:if>
                </div>
                <form method="post" action="${pageContext.request.contextPath}/librarian/checkout">
                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                    <input type="hidden" name="action" value="clear">
                    <button type="submit" class="secondary">Change borrower</button>
                </form>
            </c:when>
            <c:otherwise>
                <form method="post" action="${pageContext.request.contextPath}/librarian/checkout" class="form">
                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                    <input type="hidden" name="action" value="selectMember">
                    <div class="scan-row">
                        <label class="${not empty errors.memberNo ? 'has-error' : ''}">Member number
                            <input name="memberNo" class="code-input" value="${fn:escapeXml(memberNo)}" placeholder="M-00001" required autofocus autocomplete="off">
                            <c:if test="${not empty errors.memberNo}"><span class="field-error"><c:out value="${errors.memberNo}"/></span></c:if>
                        </label>
                        <button type="submit">Select</button>
                    </div>
                </form>
                <p class="muted">No card with them? <a href="${pageContext.request.contextPath}/librarian/members">Find the member</a>.</p>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="panel step" aria-labelledby="step-copy">
        <span class="step-n" aria-hidden="true">2</span>
        <h2 id="step-copy">Copy</h2>
        <form method="post" action="${pageContext.request.contextPath}/librarian/checkout" class="form">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
            <input type="hidden" name="action" value="borrow">
            <div class="scan-row">
                <label class="${not empty errors.barcode ? 'has-error' : ''}">Barcode
                    <input name="barcode" class="code-input" value="${fn:escapeXml(barcode)}" placeholder="3610-C1" required autocomplete="off" ${empty m ? 'disabled' : 'autofocus'}>
                    <c:if test="${not empty errors.barcode}"><span class="field-error"><c:out value="${errors.barcode}"/></span></c:if>
                </label>
                <button type="submit" ${empty m ? 'disabled' : ''}>Lend</button>
            </div>
        </form>
        <c:if test="${empty m}"><p class="muted">Choose the borrower first.</p></c:if>
    </section>
</div>

<c:if test="${not empty shelfBook}">
    <h2>On the shelf: <a href="${pageContext.request.contextPath}/catalog/book?id=${shelfBook.id}"><c:out value="${shelfBook.title}"/></a></h2>
    <lib:shelf copies="${shelfCopies}" cloth="${shelfBook.categoryId}" label="${shelfBook.title}"/>
</c:if>

<h2>Lent at this desk</h2>
<c:choose>
    <c:when test="${empty desk.loansThisSession}"><p class="empty">Copies you lend during this session appear here.</p></c:when>
    <c:otherwise>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Copy</th><th>Book</th><th>Borrower</th><th>Due back</th></tr></thead>
            <tbody>
            <c:forEach var="l" items="${desk.loansThisSession}">
                <tr>
                    <td class="code"><c:out value="${l.barcode}"/></td>
                    <td><a href="${pageContext.request.contextPath}/catalog/book?id=${l.bookId}"><c:out value="${l.bookTitle}"/></a></td>
                    <td><a href="${pageContext.request.contextPath}/librarian/members/view?id=${l.memberId}"><c:out value="${l.memberName}"/></a>
                        <span class="code muted"><c:out value="${l.memberNo}"/></span></td>
                    <td class="code"><c:out value="${l.dueDate}"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
        </div>
    </c:otherwise>
</c:choose>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
