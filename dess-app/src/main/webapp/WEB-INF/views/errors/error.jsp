<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:set var="message" value="${requestScope['jakarta.servlet.error.message']}"/>
<c:choose>
    <c:when test="${status == 400}">
        <fmt:message key="error.invalidTitle" var="title"/>
        <fmt:message key="error.invalidDescription" var="description"/>
    </c:when>
    <c:when test="${status == 403}">
        <fmt:message key="error.forbiddenTitle" var="title"/>
        <fmt:message key="error.forbiddenDescription" var="description"/>
    </c:when>
    <c:when test="${status == 404}">
        <fmt:message key="error.notFoundTitle" var="title"/>
        <fmt:message key="error.notFoundDescription" var="description"/>
    </c:when>
    <c:otherwise>
        <fmt:message key="error.genericTitle" var="title"/>
        <fmt:message key="error.genericDescription" var="description"/>
    </c:otherwise>
</c:choose>
<!DOCTYPE html>
<html lang="${empty uiLocale ? 'fr' : uiLocale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${title}"/> · DESS</title>
    <link rel="icon" href="${ctx}/favicon.ico?v=${applicationScope.assetVersion}" sizes="any">
    <link rel="icon" type="image/png" href="${ctx}/assets/img/app-icon-192.png?v=${applicationScope.assetVersion}">
    <link rel="apple-touch-icon" href="${ctx}/assets/img/app-icon-192.png?v=${applicationScope.assetVersion}">
    <link rel="stylesheet" href="${ctx}/assets/css/tokens.css?v=${applicationScope.assetVersion}">
    <link rel="stylesheet" href="${ctx}/assets/css/layout.css?v=${applicationScope.assetVersion}">
    <link rel="stylesheet" href="${ctx}/assets/css/components.css?v=${applicationScope.assetVersion}">
    <link rel="stylesheet" href="${ctx}/assets/css/pages.css?v=${applicationScope.assetVersion}">
</head>
<body class="auth-body">
<main class="auth-main" id="main-content">
    <section class="auth-card" aria-labelledby="error-title">
        <div class="auth-brand">
            <span class="dess-brand-mark" aria-hidden="true">D</span>
            <div>
                <p class="auth-brand-name">DESS</p>
                <p class="auth-brand-sub"><fmt:message key="shell.brandSub"/></p>
            </div>
        </div>

        <p class="error-code"><fmt:message key="error.status"/> <c:out value="${status}"/></p>
        <h1 class="auth-title" id="error-title"><c:out value="${title}"/></h1>
        <p class="auth-description"><c:out value="${description}"/></p>

        <c:if test="${not empty message and status != 500}">
            <p class="auth-note"><c:out value="${message}"/></p>
        </c:if>

        <div class="form-actions">
            <c:choose>
                <c:when test="${not empty sessionScope.sessionUser}">
                    <a class="btn" href="${ctx}/app"><fmt:message key="error.backOverview"/></a>
                </c:when>
                <c:otherwise>
                    <a class="btn" href="${ctx}/login"><fmt:message key="auth.signInAction"/></a>
                </c:otherwise>
            </c:choose>
        </div>

        <div class="auth-lang">
            <%@ include file="/WEB-INF/views/components/language-switch.jspf" %>
        </div>
    </section>
</main>
</body>
</html>
