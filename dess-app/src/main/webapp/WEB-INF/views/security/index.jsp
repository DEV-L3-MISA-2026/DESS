<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%-- Strings for security.js. The page still works without JavaScript: the links
     are readable inputs and the revoke forms post directly. --%>
<div id="security-i18n" hidden
     data-copied="<fmt:message key='security.copied'/>"
     data-nothing-to-copy="<fmt:message key='security.nothingToCopy'/>"
     data-copy-failed="<fmt:message key='security.copyFailed'/>"></div>

<p class="security-summary"><c:out value="${page.summaryLabel}"/></p>

<section class="panel" aria-labelledby="invite-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="invite-title"><fmt:message key="security.inviteTitle"/></h2>
            <p class="panel-note"><fmt:message key="security.inviteNote"/></p>
        </div>
    </div>

    <c:if test="${not empty page.inviteErrors.form}">
        <div class="flash error" role="alert">
            <p><c:out value="${page.inviteErrors.form}"/></p>
        </div>
    </c:if>
    <c:set var="validationErrors" value="${page.inviteErrors}"/>
    <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

    <form method="post" action="${ctx}/app/security" class="grid" autocomplete="off">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="invite">

        <div class="field">
            <label for="invite-email"><fmt:message key="security.email"/></label>
            <input id="invite-email" name="email" type="email" required maxlength="100"
                   value="<c:out value='${page.inviteForm.email}'/>"
                   <c:if test="${not empty page.inviteErrors['invite-email']}">aria-invalid="true" aria-describedby="invite-email-error"</c:if>>
            <p class="hint"><fmt:message key="security.emailHint"/></p>
            <c:if test="${not empty page.inviteErrors['invite-email']}">
                <p class="field-error" id="invite-email-error"><c:out value="${page.inviteErrors['invite-email']}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="invite-role"><fmt:message key="security.role"/></label>
            <select id="invite-role" name="role" required
                    <c:if test="${not empty page.inviteErrors['invite-role']}">aria-invalid="true" aria-describedby="invite-role-error"</c:if>>
                <option value=""><fmt:message key="security.chooseRole"/></option>
                <c:forEach var="role" items="${page.inviteRoles}">
                    <option value="<c:out value='${role.value}'/>" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
                </c:forEach>
            </select>
            <c:if test="${not empty page.inviteErrors['invite-role']}">
                <p class="field-error" id="invite-role-error"><c:out value="${page.inviteErrors['invite-role']}"/></p>
            </c:if>
        </div>

        <div class="form-actions span-2">
            <button type="submit" class="btn"><fmt:message key="security.createInvite"/></button>
        </div>
    </form>
</section>

<c:if test="${not empty page.newInvite}">
    <section class="panel" aria-labelledby="invite-result-title">
        <div class="invite-result">
            <h3 id="invite-result-title"><fmt:message key="security.inviteReady"/></h3>
            <p class="panel-note">
                <fmt:message key="security.inviteReadyNote">
                    <fmt:param value="${page.newInvite.email}"/>
                    <fmt:param value="${page.newInvite.expiresAt}"/>
                </fmt:message>
            </p>
            <div class="copy-control">
                <div class="field grow">
                    <label for="invitation-link"><fmt:message key="security.inviteLinkFor"/> <c:out value="${page.newInvite.email}"/></label>
                    <input id="invitation-link" type="text" readonly
                           value="<c:out value='${page.newInvite.joinUrl}'/>">
                </div>
                <button type="button" class="btn"
                        data-copy-target="invitation-link"><fmt:message key="security.copyLink"/></button>
                <span class="copy-feedback" role="status" aria-live="polite"></span>
            </div>
            <p class="hint"><fmt:message key="security.noEmailNote"/></p>
        </div>
    </section>
</c:if>

<section class="panel" aria-labelledby="accounts-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="accounts-title"><fmt:message key="security.accountsTitle"/></h2>
            <p class="panel-note"><c:out value="${page.accountCountLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.accounts}">
            <c:set var="emptyState" value="${page.accountsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region"
                 aria-label="<fmt:message key='security.accountsLabel'/>">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="security.account"/></th>
                        <th scope="col"><fmt:message key="security.roles"/></th>
                        <th scope="col"><fmt:message key="security.status"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="account" items="${page.accounts}">
                        <tr>
                            <td>
                                <span class="identity">
                                    <strong><c:out value="${account.displayName}"/></strong>
                                    <span class="mono"><c:out value="${account.username}"/></span>
                                </span>
                            </td>
                            <td><c:out value="${account.roles}"/></td>
                            <td>
                                <c:set var="badge" value="${account.status}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="panel" aria-labelledby="invitations-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="invitations-title"><fmt:message key="security.invitationsTitle"/></h2>
            <p class="panel-note"><fmt:message key="security.invitationsNote"/></p>
        </div>
        <p class="panel-note"><c:out value="${page.pendingCountLabel}"/></p>
    </div>

    <c:choose>
        <c:when test="${empty page.invitations}">
            <c:set var="emptyState" value="${page.invitationsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region"
                 aria-label="<fmt:message key='security.invitationsTitle'/>">
                <table class="table-wide">
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="security.email"/></th>
                        <th scope="col"><fmt:message key="security.role"/></th>
                        <th scope="col"><fmt:message key="security.invitedBy"/></th>
                        <th scope="col"><fmt:message key="security.created"/></th>
                        <th scope="col"><fmt:message key="security.expires"/></th>
                        <th scope="col"><fmt:message key="security.status"/></th>
                        <th scope="col"><fmt:message key="security.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="invitation" items="${page.invitations}">
                        <tr>
                            <td><c:out value="${invitation.email}"/></td>
                            <td><c:out value="${invitation.roleLabel}"/></td>
                            <td><c:out value="${invitation.invitedBy}"/></td>
                            <td><c:out value="${invitation.createdAt}"/></td>
                            <td><c:out value="${invitation.expiresAt}"/></td>
                            <td>
                                <c:set var="badge" value="${invitation.badge}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td>
                                <div class="row-actions">
                                    <c:if test="${invitation.pending}">
                                        <span class="copy-control">
                                            <button type="button" class="btn btn-ghost btn-sm"
                                                    data-copy-text="<c:out value='${invitation.joinUrl}'/>"><fmt:message key="security.copyLink"/></button>
                                            <span class="copy-feedback" role="status" aria-live="polite"></span>
                                        </span>
                                        <form method="post" action="${ctx}/app/security">
                                            <input type="hidden" name="csrfToken" value="${csrfToken}">
                                            <input type="hidden" name="action" value="revoke">
                                            <input type="hidden" name="invitationId"
                                                   value="<c:out value='${invitation.id}'/>">
                                            <button type="submit" class="btn btn-ghost btn-sm"
                                                    data-confirm="<fmt:message key='security.revokeConfirmLong'/>"><fmt:message key="security.revoke"/></button>
                                        </form>
                                    </c:if>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="panel" aria-labelledby="create-account-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="create-account-title"><fmt:message key="security.createAccountTitle"/></h2>
            <p class="panel-note"><fmt:message key="security.createAccountNote"/></p>
        </div>
    </div>

    <c:if test="${not empty page.accountErrors.form}">
        <div class="flash error" role="alert">
            <p><c:out value="${page.accountErrors.form}"/></p>
        </div>
    </c:if>
    <c:set var="validationErrors" value="${page.accountErrors}"/>
    <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

    <form method="post" action="${ctx}/app/security" class="grid" autocomplete="off">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="createAccount">

        <div class="field">
            <label for="account-username"><fmt:message key="security.username"/></label>
            <input id="account-username" name="username" type="text" required maxlength="100"
                   value="<c:out value='${page.accountForm.username}'/>"
                   <c:if test="${not empty page.accountErrors['account-username']}">aria-invalid="true" aria-describedby="account-username-error"</c:if>>
            <c:if test="${not empty page.accountErrors['account-username']}">
                <p class="field-error" id="account-username-error"><c:out value="${page.accountErrors['account-username']}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="account-displayName"><fmt:message key="security.displayName"/></label>
            <input id="account-displayName" name="displayName" type="text" required maxlength="255"
                   value="<c:out value='${page.accountForm.displayName}'/>"
                   <c:if test="${not empty page.accountErrors['account-displayName']}">aria-invalid="true" aria-describedby="account-displayName-error"</c:if>>
            <c:if test="${not empty page.accountErrors['account-displayName']}">
                <p class="field-error" id="account-displayName-error"><c:out value="${page.accountErrors['account-displayName']}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="account-role"><fmt:message key="security.role"/></label>
            <select id="account-role" name="role" required
                    <c:if test="${not empty page.accountErrors['account-role']}">aria-invalid="true" aria-describedby="account-role-error"</c:if>>
                <option value=""><fmt:message key="security.chooseRole"/></option>
                <c:forEach var="role" items="${page.accountRoles}">
                    <option value="<c:out value='${role.value}'/>" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
                </c:forEach>
            </select>
            <c:if test="${not empty page.accountErrors['account-role']}">
                <p class="field-error" id="account-role-error"><c:out value="${page.accountErrors['account-role']}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="account-password"><fmt:message key="security.initialPassword"/></label>
            <input id="account-password" name="password" type="password" required minlength="6"
                   <c:if test="${not empty page.accountErrors['account-password']}">aria-invalid="true" aria-describedby="account-password-error"</c:if>>
            <p class="hint"><fmt:message key="security.passwordHint"/></p>
            <c:if test="${not empty page.accountErrors['account-password']}">
                <p class="field-error" id="account-password-error"><c:out value="${page.accountErrors['account-password']}"/></p>
            </c:if>
        </div>

        <div class="form-actions span-2">
            <button type="submit" class="btn"><fmt:message key="security.createAccount"/></button>
        </div>
    </form>
</section>

<script src="${ctx}/assets/js/security.js?v=${applicationScope.assetVersion}" defer></script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
