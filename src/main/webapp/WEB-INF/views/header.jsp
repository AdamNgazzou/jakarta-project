<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.fmt" prefix="fmt" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${empty param.title ? 'Library' : param.title}"/> · Library</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/style.css">
</head>
<body>
<header class="topbar">
    <a class="brand" href="${pageContext.request.contextPath}/catalog">Department Library</a>
    <nav>
        <a href="${pageContext.request.contextPath}/catalog">Catalogue</a>
        <c:if test="${not empty sessionScope.user}">
            <a href="${pageContext.request.contextPath}/librarian/dashboard">Dashboard</a>
            <a href="${pageContext.request.contextPath}/librarian/checkout">Checkout</a>
            <a href="${pageContext.request.contextPath}/librarian/return">Return</a>
            <a href="${pageContext.request.contextPath}/librarian/members">Members</a>
            <%-- Hiding admin links is convenience only: the filter and the services enforce the role --%>
            <c:if test="${sessionScope.user.role == 'ADMIN'}">
                <span class="sep">|</span>
                <a href="${pageContext.request.contextPath}/admin/books">Books</a>
                <a href="${pageContext.request.contextPath}/admin/categories">Categories</a>
                <a href="${pageContext.request.contextPath}/admin/users">Staff</a>
                <a href="${pageContext.request.contextPath}/admin/policy">Loan policy</a>
            </c:if>
        </c:if>
    </nav>
    <div class="who">
        <c:choose>
            <c:when test="${not empty sessionScope.user}">
                <span><c:out value="${sessionScope.user.username}"/> (<c:out value="${sessionScope.user.role}"/>)</span>
                <form method="post" action="${pageContext.request.contextPath}/logout" class="inline">
                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                    <button type="submit" class="link">Log out</button>
                </form>
            </c:when>
            <c:otherwise>
                <a href="${pageContext.request.contextPath}/login">Staff login</a>
            </c:otherwise>
        </c:choose>
    </div>
</header>
<main>
<c:if test="${not empty sessionScope.flash}">
    <div class="flash"><c:out value="${sessionScope.flash}"/></div>
    <c:remove var="flash" scope="session"/>
</c:if>
<c:if test="${not empty error}">
    <div class="alert"><c:out value="${error}"/></div>
</c:if>
