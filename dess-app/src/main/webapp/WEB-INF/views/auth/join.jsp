<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="${empty uiLocale ? 'fr' : uiLocale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><fmt:message key="auth.joinDocumentTitle"/> · DESS</title>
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
    <section class="auth-card auth-card-wide" aria-labelledby="join-title">
        <div class="auth-brand">
            <span class="dess-brand-mark" aria-hidden="true">D</span>
            <div>
                <p class="auth-brand-name">DESS</p>
                <p class="auth-brand-sub"><fmt:message key="shell.brandSub"/></p>
            </div>
        </div>

        <c:choose>
            <c:when test="${page.valid}">
                <p class="auth-eyebrow"><fmt:message key="auth.invitation"/></p>
                <h1 class="auth-title" id="join-title"><fmt:message key="auth.joinTitle"/></h1>
                <p class="auth-description">
                    <fmt:message key="auth.invitedBy">
                        <fmt:param value="${page.invitedBy}"/>
                        <fmt:param value="${page.roleLabel}"/>
                    </fmt:message>
                </p>

                <dl class="join-identity">
                    <div>
                        <dt><fmt:message key="auth.email"/></dt>
                        <dd class="mono"><c:out value="${page.email}"/></dd>
                    </div>
                    <div>
                        <dt><fmt:message key="auth.role"/></dt>
                        <dd><c:out value="${page.roleLabel}"/></dd>
                    </div>
                    <div>
                        <dt><fmt:message key="auth.linkExpires"/></dt>
                        <dd><c:out value="${page.expiresAt}"/></dd>
                    </div>
                </dl>

                <c:if test="${not empty page.errors.form}">
                    <div class="flash error" role="alert"><c:out value="${page.errors.form}"/></div>
                </c:if>

                <c:set var="validationErrors" value="${page.errors}"/>
                <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

                <form method="post" action="${ctx}/join" class="stack">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <input type="hidden" name="token" value="<c:out value='${page.token}'/>">

                    <div class="field">
                        <label for="displayName"><fmt:message key="auth.displayName"/>
                            <span class="req" aria-hidden="true">*</span>
                            <span class="visually-hidden"> <fmt:message key="common.required"/></span>
                        </label>
                        <input id="displayName" name="displayName" type="text" required
                               autocomplete="name" autofocus
                               value="<c:out value='${page.form.displayName}'/>"
                               <c:if test="${not empty page.errors.displayName}">aria-invalid="true" aria-describedby="displayName-error"</c:if>>
                        <p class="hint"><fmt:message key="auth.displayNameHint"/></p>
                        <c:if test="${not empty page.errors.displayName}">
                            <p class="field-error" id="displayName-error"><c:out value="${page.errors.displayName}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="password"><fmt:message key="auth.password"/>
                            <span class="req" aria-hidden="true">*</span>
                            <span class="visually-hidden"> <fmt:message key="common.required"/></span>
                        </label>
                        <input id="password" name="password" type="password" required
                               minlength="6" autocomplete="new-password"
                               aria-describedby="password-hint"
                               <c:if test="${not empty page.errors.password}">aria-invalid="true" aria-describedby="password-hint password-error"</c:if>>
                        <p class="hint" id="password-hint"><fmt:message key="auth.passwordHint"/></p>
                        <c:if test="${not empty page.errors.password}">
                            <p class="field-error" id="password-error"><c:out value="${page.errors.password}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="confirmPassword"><fmt:message key="auth.confirmPassword"/>
                            <span class="req" aria-hidden="true">*</span>
                            <span class="visually-hidden"> <fmt:message key="common.required"/></span>
                        </label>
                        <input id="confirmPassword" name="confirmPassword" type="password" required
                               minlength="6" autocomplete="new-password"
                               <c:if test="${not empty page.errors.confirmPassword}">aria-invalid="true" aria-describedby="confirmPassword-error"</c:if>>
                        <c:if test="${not empty page.errors.confirmPassword}">
                            <p class="field-error" id="confirmPassword-error"><c:out value="${page.errors.confirmPassword}"/></p>
                        </c:if>
                    </div>

                    <div class="form-actions">
                        <button class="btn auth-submit" type="submit"><fmt:message key="auth.createAccount"/></button>
                    </div>
                </form>

                <p class="auth-note">
                    <fmt:message key="auth.alreadyHaveAccount"/>
                    <a href="${ctx}/login"><fmt:message key="auth.signInLink"/></a>.
                </p>
            </c:when>

            <c:otherwise>
                <h1 class="auth-title" id="join-title"><fmt:message key="auth.joinTitle"/></h1>
                <div class="flash error" role="alert">
                    <c:out value="${page.unavailableReason}"/>
                </div>
                <p class="auth-description">
                    <fmt:message key="auth.joinUnavailable"/>
                </p>
                <a class="btn auth-submit" href="${ctx}/login"><fmt:message key="auth.goToSignIn"/></a>
            </c:otherwise>
        </c:choose>

        <div class="auth-lang">
            <%@ include file="/WEB-INF/views/components/language-switch.jspf" %>
        </div>
    </section>
</main>
</body>
</html>
