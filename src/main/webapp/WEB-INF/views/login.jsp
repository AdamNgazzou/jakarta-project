<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<jsp:include page="/WEB-INF/views/header.jsp"><jsp:param name="title" value="Staff login"/></jsp:include>
<section class="narrow">
    <h1>Staff login</h1>
    <c:if test="${param.loggedOut == '1'}"><div class="flash">You are logged out.</div></c:if>
    <form method="post" action="${pageContext.request.contextPath}/login" class="form">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
        <label>Username <input name="username" value="${fn:escapeXml(username)}" autocomplete="username" required autofocus></label>
        <label>Password <input name="password" type="password" autocomplete="current-password" required></label>
        <button type="submit">Log in</button>
    </form>
</section>
<jsp:include page="/WEB-INF/views/footer.jsp"/>
