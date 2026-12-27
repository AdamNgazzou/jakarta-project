<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%-- Controlled error page. Shows the status and, for client errors (4xx), our own readable
     message. Server errors (5xx) never show any detail: no message, no stack trace. --%>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Error"/></jsp:include>
<section class="panel" id="error-panel">
    <c:choose>
        <c:when test="${code == 404}"><h1>Not found</h1></c:when>
        <c:when test="${code == 403}"><h1>Not allowed</h1></c:when>
        <c:when test="${code == 409}"><h1>That conflicts with the current state</h1></c:when>
        <c:when test="${code == 400}"><h1>That request is not valid</h1></c:when>
        <c:when test="${code == 405}"><h1>Method not allowed</h1></c:when>
        <c:otherwise><h1>Something went wrong</h1></c:otherwise>
    </c:choose>
    <c:choose>
        <c:when test="${not empty code and code < 500 and not empty requestScope['jakarta.servlet.error.message']}">
            <p><c:out value="${requestScope['jakarta.servlet.error.message']}"/></p>
        </c:when>
        <c:when test="${empty code or code >= 500}">
            <p>An unexpected error occurred. It has been logged. Please try again in a moment.</p>
        </c:when>
    </c:choose>
    <p><a href="${pageContext.request.contextPath}/catalog">Back to the catalogue</a></p>
</section>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
