<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="${empty uiLocale ? 'fr' : uiLocale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><fmt:message key="auth.loginDocumentTitle"/> · DESS</title>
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
    <section class="auth-card auth-card-centered" aria-labelledby="login-title">
        <div class="auth-brand">
            <span class="dess-brand-mark" aria-hidden="true">D</span>
            <div>
                <p class="auth-brand-name">DESS</p>
                <p class="auth-brand-sub"><fmt:message key="shell.brandSub"/></p>
            </div>
        </div>

        <h1 class="auth-title" id="login-title"><fmt:message key="auth.signInTitle"/></h1>
        <p class="auth-description">
            <fmt:message key="auth.description"/>
        </p>

        <c:if test="${joined}">
            <div class="flash ok" role="status">
                <fmt:message key="auth.joined"/>
            </div>
        </c:if>

        <c:if test="${logout}">
            <div class="flash info" role="status"><fmt:message key="auth.loggedOut"/></div>
        </c:if>

        <c:if test="${not empty error}">
            <div class="flash error" role="alert"><c:out value="${error}"/></div>
        </c:if>

        <form method="post" action="${ctx}/login" class="stack">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="next" value="<c:out value='${next}'/>">

            <div class="field">
                <label for="username"><fmt:message key="auth.username"/></label>
                <input id="username" name="username" type="text" required autofocus
                       autocomplete="username" value="<c:out value='${username}'/>">
            </div>

            <div class="field">
                <label for="password"><fmt:message key="auth.password"/></label>
                <input id="password" name="password" type="password" required
                       autocomplete="current-password">
            </div>

            <div class="form-actions">
                <button class="btn auth-submit" type="submit"><fmt:message key="auth.signInAction"/></button>
            </div>
        </form>

        <p class="auth-note">
            <fmt:message key="auth.sessionNote"/>
        </p>

        <div class="auth-lang">
            <%@ include file="/WEB-INF/views/components/language-switch.jspf" %>
        </div>
    </section>
</main>
</body>
</html>
