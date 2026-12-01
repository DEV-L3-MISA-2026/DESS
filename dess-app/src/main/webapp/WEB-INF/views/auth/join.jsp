<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Join DESS · DESS</title>
    <link rel="icon" href="${ctx}/favicon.ico" sizes="any">
    <link rel="icon" type="image/png" href="${ctx}/assets/img/app-icon-192.png">
    <link rel="apple-touch-icon" href="${ctx}/assets/img/app-icon-192.png">
    <link rel="stylesheet" href="${ctx}/assets/css/tokens.css">
    <link rel="stylesheet" href="${ctx}/assets/css/layout.css">
    <link rel="stylesheet" href="${ctx}/assets/css/components.css">
    <link rel="stylesheet" href="${ctx}/assets/css/pages.css">
</head>
<body class="auth-body">
<main class="auth-main" id="main-content">
    <section class="auth-card auth-card-wide" aria-labelledby="join-title">
        <div class="auth-brand">
            <span class="dess-brand-mark" aria-hidden="true">D</span>
            <div>
                <p class="auth-brand-name">DESS</p>
                <p class="auth-brand-sub">Department Exam and Schedule System</p>
            </div>
        </div>

        <c:choose>
            <c:when test="${page.valid}">
                <p class="auth-eyebrow">Invitation</p>
                <h1 class="auth-title" id="join-title">Join DESS</h1>
                <p class="auth-description">
                    You were invited by <c:out value="${page.invitedBy}"/> as a
                    <c:out value="${page.roleLabel}"/>. Choose a password to create your account.
                </p>

                <dl class="join-identity">
                    <div>
                        <dt>Email</dt>
                        <dd class="mono"><c:out value="${page.email}"/></dd>
                    </div>
                    <div>
                        <dt>Role</dt>
                        <dd><c:out value="${page.roleLabel}"/></dd>
                    </div>
                    <div>
                        <dt>Link expires</dt>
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
                        <label for="displayName">Display name
                            <span class="req" aria-hidden="true">*</span>
                            <span class="visually-hidden"> (required)</span>
                        </label>
                        <input id="displayName" name="displayName" type="text" required
                               autocomplete="name" autofocus
                               value="<c:out value='${page.form.displayName}'/>"
                               <c:if test="${not empty page.errors.displayName}">aria-invalid="true" aria-describedby="displayName-error"</c:if>>
                        <p class="hint">This is the name your teachers and classmates will see.</p>
                        <c:if test="${not empty page.errors.displayName}">
                            <p class="field-error" id="displayName-error"><c:out value="${page.errors.displayName}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="password">Password
                            <span class="req" aria-hidden="true">*</span>
                            <span class="visually-hidden"> (required)</span>
                        </label>
                        <input id="password" name="password" type="password" required
                               minlength="6" autocomplete="new-password"
                               aria-describedby="password-hint"
                               <c:if test="${not empty page.errors.password}">aria-invalid="true" aria-describedby="password-hint password-error"</c:if>>
                        <p class="hint" id="password-hint">At least 6 characters. You will use it to sign in.</p>
                        <c:if test="${not empty page.errors.password}">
                            <p class="field-error" id="password-error"><c:out value="${page.errors.password}"/></p>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="confirmPassword">Confirm password
                            <span class="req" aria-hidden="true">*</span>
                            <span class="visually-hidden"> (required)</span>
                        </label>
                        <input id="confirmPassword" name="confirmPassword" type="password" required
                               minlength="6" autocomplete="new-password"
                               <c:if test="${not empty page.errors.confirmPassword}">aria-invalid="true" aria-describedby="confirmPassword-error"</c:if>>
                        <c:if test="${not empty page.errors.confirmPassword}">
                            <p class="field-error" id="confirmPassword-error"><c:out value="${page.errors.confirmPassword}"/></p>
                        </c:if>
                    </div>

                    <div class="form-actions">
                        <button class="btn auth-submit" type="submit">Create my account</button>
                    </div>
                </form>

                <p class="auth-note">
                    Already have an account? <a href="${ctx}/login">Sign in</a>.
                </p>
            </c:when>

            <c:otherwise>
                <h1 class="auth-title" id="join-title">Join DESS</h1>
                <div class="flash error" role="alert">
                    <c:out value="${page.unavailableReason}"/>
                </div>
                <p class="auth-description">
                    Invitation links expire after seven days. An administrator can send a new one.
                </p>
                <a class="btn auth-submit" href="${ctx}/login">Go to sign in</a>
            </c:otherwise>
        </c:choose>
    </section>
</main>
</body>
</html>
