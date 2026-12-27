<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%@ taglib uri="jakarta.tags.functions" prefix="fn" %>
<%-- Shared layout: opens the page and draws the buckram rail (navigation).
     After a forward, the original URL is in jakarta.servlet.forward.request_uri;
     it decides which navigation link is marked as the current page. --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="here" value="${requestScope['jakarta.servlet.forward.request_uri']}"/>
<c:set var="here" value="${empty here ? pageContext.request.requestURI : here}"/>
<c:set var="path" value="${fn:substringAfter(here, ctx)}"/>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${empty param.title ? 'Library' : param.title}"/> · Department Library</title>
    <link rel="stylesheet" href="${ctx}/static/style.css">
</head>
<body>
<div class="app">
<aside class="rail">
    <a class="brand" href="${ctx}/catalog">
        <span class="brand-name">Department Library</span>
        <span class="brand-sub">Loan desk</span>
    </a>
    <nav class="nav" aria-label="Main">
        <c:if test="${not empty sessionScope.user}">
            <span class="nav-group">Desk</span>
            <a href="${ctx}/librarian/dashboard" ${path == '/librarian/dashboard' ? 'aria-current="page"' : ''}>Dashboard</a>
            <a href="${ctx}/librarian/checkout" ${path == '/librarian/checkout' ? 'aria-current="page"' : ''}>Check out</a>
            <a href="${ctx}/librarian/return" ${path == '/librarian/return' ? 'aria-current="page"' : ''}>Return</a>
            <a href="${ctx}/librarian/members" ${fn:startsWith(path, '/librarian/members') ? 'aria-current="page"' : ''}>Members</a>
        </c:if>
        <span class="nav-group">Catalogue</span>
        <a href="${ctx}/catalog" ${path == '/catalog' or path == '/' or path == '' or fn:startsWith(path, '/catalog/') ? 'aria-current="page"' : ''}>Search books</a>
        <%-- Hiding admin links is convenience only: the filter and the services enforce the role --%>
        <c:if test="${sessionScope.user.role == 'ADMIN'}">
            <span class="nav-group">Administration</span>
            <a href="${ctx}/admin/books" ${fn:startsWith(path, '/admin/books') ? 'aria-current="page"' : ''}>Books &amp; copies</a>
            <a href="${ctx}/admin/categories" ${path == '/admin/categories' ? 'aria-current="page"' : ''}>Categories</a>
            <a href="${ctx}/admin/users" ${path == '/admin/users' ? 'aria-current="page"' : ''}>Staff accounts</a>
            <a href="${ctx}/admin/policy" ${path == '/admin/policy' ? 'aria-current="page"' : ''}>Loan policy</a>
        </c:if>
    </nav>
    <div class="who">
        <c:choose>
            <c:when test="${not empty sessionScope.user}">
                <span class="who-name"><c:out value="${sessionScope.user.username}"/></span>
                <span class="who-role"><c:out value="${fn:toLowerCase(sessionScope.user.role)}"/></span>
                <form method="post" action="${ctx}/logout">
                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
                    <button type="submit" class="btn-rail">Log out</button>
                </form>
            </c:when>
            <c:otherwise>
                <a href="${ctx}/login">Staff login</a>
            </c:otherwise>
        </c:choose>
    </div>
</aside>
<main class="main">
<div class="page">
<c:if test="${not empty sessionScope.flash}">
    <div class="flash" role="status"><span><c:out value="${sessionScope.flash}"/></span></div>
    <c:remove var="flash" scope="session"/>
</c:if>
<c:if test="${not empty error}">
    <div class="alert" role="alert"><span><c:out value="${error}"/></span></div>
</c:if>
