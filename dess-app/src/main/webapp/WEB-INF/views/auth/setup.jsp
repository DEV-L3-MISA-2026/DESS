<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="${empty uiLocale ? 'fr' : uiLocale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><fmt:message key="auth.setupDocumentTitle"/> · DESS</title>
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
    <section class="auth-card auth-card-wide" aria-labelledby="setup-title">
        <div class="auth-brand">
            <span class="dess-brand-mark" aria-hidden="true">D</span>
            <div>
                <p class="auth-brand-name">DESS</p>
                <p class="auth-brand-sub"><fmt:message key="shell.brandSub"/></p>
            </div>
        </div>

        <p class="auth-eyebrow"><fmt:message key="auth.setupStepAccount"/></p>
        <h1 class="auth-title" id="setup-title"><fmt:message key="auth.setupTitle"/></h1>
        <p class="auth-description">
            <fmt:message key="auth.setupDescription"/>
        </p>

        <c:if test="${not empty errors.form}">
            <div class="flash error" role="alert"><c:out value="${errors.form}"/></div>
        </c:if>

        <c:set var="validationErrors" value="${errors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

        <form method="post" action="${ctx}/setup" class="stack">
            <input type="hidden" name="csrfToken" value="${csrfToken}">

            <div class="field">
                <label for="username"><fmt:message key="auth.username"/>
                    <span class="req" aria-hidden="true">*</span>
                    <span class="visually-hidden"> <fmt:message key="common.required"/></span>
                </label>
                <input id="username" name="username" type="text" required autofocus
                       autocomplete="username" value="<c:out value='${form.username}'/>"
                       aria-describedby="username-hint<c:if test="${not empty errors.username}"> username-error</c:if>"
                       <c:if test="${not empty errors.username}">aria-invalid="true"</c:if>>
                <p class="hint" id="username-hint"><fmt:message key="auth.setupUsernameHint"/></p>
                <c:if test="${not empty errors.username}">
                    <p class="field-error" id="username-error"><c:out value="${errors.username}"/></p>
                </c:if>
            </div>

            <div class="field">
                <label for="displayName"><fmt:message key="auth.displayName"/>
                    <span class="req" aria-hidden="true">*</span>
                    <span class="visually-hidden"> <fmt:message key="common.required"/></span>
                </label>
                <input id="displayName" name="displayName" type="text" required
                       autocomplete="name" value="<c:out value='${form.displayName}'/>"
                       aria-describedby="displayName-hint<c:if test="${not empty errors.displayName}"> displayName-error</c:if>"
                       <c:if test="${not empty errors.displayName}">aria-invalid="true"</c:if>>
                <p class="hint" id="displayName-hint"><fmt:message key="auth.displayNameHint"/></p>
                <c:if test="${not empty errors.displayName}">
                    <p class="field-error" id="displayName-error"><c:out value="${errors.displayName}"/></p>
                </c:if>
            </div>

            <div class="field">
                <label for="password"><fmt:message key="auth.password"/>
                    <span class="req" aria-hidden="true">*</span>
                    <span class="visually-hidden"> <fmt:message key="common.required"/></span>
                </label>
                <input id="password" name="password" type="password" required
                       minlength="6" autocomplete="new-password"
                       aria-describedby="password-hint<c:if test="${not empty errors.password}"> password-error</c:if>"
                       <c:if test="${not empty errors.password}">aria-invalid="true"</c:if>>
                <p class="hint" id="password-hint"><fmt:message key="auth.passwordHint"/></p>
                <c:if test="${not empty errors.password}">
                    <p class="field-error" id="password-error"><c:out value="${errors.password}"/></p>
                </c:if>
            </div>

            <div class="field">
                <label for="confirmPassword"><fmt:message key="auth.confirmPassword"/>
                    <span class="req" aria-hidden="true">*</span>
                    <span class="visually-hidden"> <fmt:message key="common.required"/></span>
                </label>
                <input id="confirmPassword" name="confirmPassword" type="password" required
                       minlength="6" autocomplete="new-password"
                       <c:if test="${not empty errors.confirmPassword}">aria-invalid="true" aria-describedby="confirmPassword-error"</c:if>>
                <c:if test="${not empty errors.confirmPassword}">
                    <p class="field-error" id="confirmPassword-error"><c:out value="${errors.confirmPassword}"/></p>
                </c:if>
            </div>

            <div class="form-actions">
                <button class="btn auth-submit" type="submit"><fmt:message key="auth.setupAction"/></button>
            </div>
        </form>

        <p class="auth-note">
            <fmt:message key="auth.setupNext"/>
        </p>

        <div class="auth-lang">
            <%@ include file="/WEB-INF/views/components/language-switch.jspf" %>
        </div>
    </section>
</main>
</body>
</html>
