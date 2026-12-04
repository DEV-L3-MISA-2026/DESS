<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>

<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:if test="${not empty page.newInvite}">
    <section class="panel" aria-labelledby="invite-ready-title">
        <div class="panel-head">
            <div>
                <h2 class="section-title" id="invite-ready-title">Invitation ready</h2>
                <p class="panel-note">
                    Send this link to <c:out value="${page.newInvite.email}"/>.
                    It expires on <c:out value="${page.newInvite.expiresAt}"/>.
                </p>
            </div>
            <span class="badge info">Link active</span>
        </div>

        <div class="flash ok">
            <strong>The invitation is saved.</strong>
            The application does not send email. Copy the link and share it through your usual channel.
        </div>

        <div class="copy-control">
            <label class="visually-hidden" for="new-invite-link">
                Invitation link for <c:out value="${page.newInvite.email}"/>
            </label>
            <input id="new-invite-link" class="mono" type="text" readonly
                   value="<c:out value='${page.newInvite.joinUrl}'/>">
            <button class="btn" type="button" data-copy-target="new-invite-link">Copy link</button>
            <span class="copy-feedback" role="status" aria-live="polite"></span>
        </div>
    </section>
</c:if>

<section class="panel" id="invite" aria-labelledby="invite-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="invite-title">Invite by email</h2>
            <p class="panel-note">
                The person opens the link, chooses a password, and signs in with this email address.
            </p>
        </div>
    </div>

    <c:if test="${not empty page.inviteErrors.form}">
        <div class="flash error" role="alert"><c:out value="${page.inviteErrors.form}"/></div>
    </c:if>
    <c:set var="validationErrors" value="${page.inviteErrors}"/>
    <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

    <form method="post" action="${ctx}/app/security" class="form-row">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="invite">

        <div class="field grow">
            <label for="invite-email">Email address
                <span class="req" aria-hidden="true">*</span>
                <span class="visually-hidden"> (required)</span>
            </label>
            <input id="invite-email" name="email" type="email" required
                   autocomplete="off" spellcheck="false"
                   value="<c:out value='${page.inviteForm.email}'/>"
                   <c:if test="${not empty page.inviteErrors['invite-email']}">aria-invalid="true" aria-describedby="invite-email-error"</c:if>>
            <p class="hint">Use the address the person can access; it becomes their username.</p>
            <c:if test="${not empty page.inviteErrors['invite-email']}">
                <p class="field-error" id="invite-email-error"><c:out value="${page.inviteErrors['invite-email']}"/></p>
            </c:if>
        </div>

        <div class="field">
            <label for="invite-role">Role
                <span class="req" aria-hidden="true">*</span>
                <span class="visually-hidden"> (required)</span>
            </label>
            <select id="invite-role" name="role" required
                    <c:if test="${not empty page.inviteErrors['invite-role']}">aria-invalid="true" aria-describedby="invite-role-error"</c:if>>
                <c:forEach var="role" items="${page.inviteRoles}">
                    <option value="${role.value}" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
                </c:forEach>
            </select>
            <c:if test="${not empty page.inviteErrors['invite-role']}">
                <p class="field-error" id="invite-role-error"><c:out value="${page.inviteErrors['invite-role']}"/></p>
            </c:if>
        </div>

        <div class="form-actions compact">
            <button class="btn" type="submit">Create invite link</button>
        </div>
    </form>
</section>

<section class="panel" aria-labelledby="accounts-title">
    <div class="panel-head">
        <div>
            <h2 class="section-title" id="accounts-title">People with access</h2>
            <p class="panel-note"><c:out value="${page.summaryLabel}"/></p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.accounts}">
            <c:set var="emptyState" value="${page.accountsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="User accounts">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Account</th>
                        <th scope="col">Roles</th>
                        <th scope="col">Status</th>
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
            <h2 class="section-title" id="invitations-title">Invitations</h2>
            <p class="panel-note">
                Pending, accepted and revoked links. Revoking a link stops it immediately.
            </p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty page.invitations}">
            <c:set var="emptyState" value="${page.invitationsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="Invitations">
                <table class="table-wide">
                    <thead>
                    <tr>
                        <th scope="col">Email</th>
                        <th scope="col">Role</th>
                        <th scope="col">Created</th>
                        <th scope="col">Expires</th>
                        <th scope="col">Status</th>
                        <th scope="col">Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="invitation" items="${page.invitations}">
                        <tr>
                            <td>
                                <span class="identity">
                                    <strong class="mono"><c:out value="${invitation.email}"/></strong>
                                    <span>Invited by <c:out value="${invitation.invitedBy}"/></span>
                                </span>
                            </td>
                            <td><c:out value="${invitation.roleLabel}"/></td>
                            <td class="muted"><c:out value="${invitation.createdAt}"/></td>
                            <td class="muted"><c:out value="${invitation.expiresAt}"/></td>
                            <td>
                                <c:set var="badge" value="${invitation.badge}"/>
                                <%@ include file="/WEB-INF/views/components/status-badge.jspf" %>
                            </td>
                            <td class="actions">
                                <c:choose>
                                    <c:when test="${invitation.pending}">
                                        <span class="row-actions">
                                            <span class="copy-control">
                                                <button class="btn btn-ghost btn-sm" type="button"
                                                        data-copy-text="<c:out value='${invitation.joinUrl}'/>">Copy link</button>
                                                <span class="copy-feedback" role="status" aria-live="polite"></span>
                                            </span>
                                            <button class="btn btn-danger btn-sm" type="button"
                                                    data-revoke-id="<c:out value='${invitation.id}'/>"
                                                    data-revoke-email="<c:out value='${invitation.email}'/>">Revoke</button>
                                        </span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="muted">&mdash;</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%-- Keep the section open when it has errors; otherwise the summary and the
     field messages would be hidden inside a closed disclosure. --%>
<details class="card security-details" id="create-account"
         <c:if test="${not empty page.accountErrors}">open</c:if>>
    <summary>
        <strong>Create an account with a password</strong>
        <span class="panel-note">Use this when the person cannot open the invite link.</span>
    </summary>

    <div class="card-body">
        <c:if test="${not empty page.accountErrors.form}">
            <div class="flash error" role="alert"><c:out value="${page.accountErrors.form}"/></div>
        </c:if>
        <c:set var="validationErrors" value="${page.accountErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>

        <form method="post" action="${ctx}/app/security" class="stack">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createAccount">

            <div class="field-grid">
                <div class="field">
                    <label for="account-username">Username
                        <span class="req" aria-hidden="true">*</span>
                        <span class="visually-hidden"> (required)</span>
                    </label>
                    <input id="account-username" name="username" type="text" required
                           autocomplete="off"
                           value="<c:out value='${page.accountForm.username}'/>"
                           <c:if test="${not empty page.accountErrors['account-username']}">aria-invalid="true" aria-describedby="account-username-error"</c:if>>
                    <c:if test="${not empty page.accountErrors['account-username']}">
                        <p class="field-error" id="account-username-error"><c:out value="${page.accountErrors['account-username']}"/></p>
                    </c:if>
                </div>

                <div class="field">
                    <label for="account-displayName">Display name
                        <span class="req" aria-hidden="true">*</span>
                        <span class="visually-hidden"> (required)</span>
                    </label>
                    <input id="account-displayName" name="displayName" type="text" required
                           value="<c:out value='${page.accountForm.displayName}'/>"
                           <c:if test="${not empty page.accountErrors['account-displayName']}">aria-invalid="true" aria-describedby="account-displayName-error"</c:if>>
                    <c:if test="${not empty page.accountErrors['account-displayName']}">
                        <p class="field-error" id="account-displayName-error"><c:out value="${page.accountErrors['account-displayName']}"/></p>
                    </c:if>
                </div>

                <div class="field">
                    <label for="account-role">Role
                        <span class="req" aria-hidden="true">*</span>
                        <span class="visually-hidden"> (required)</span>
                    </label>
                    <select id="account-role" name="role" required
                            <c:if test="${not empty page.accountErrors['account-role']}">aria-invalid="true" aria-describedby="account-role-error"</c:if>>
                        <c:forEach var="role" items="${page.accountRoles}">
                            <option value="${role.value}" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty page.accountErrors['account-role']}">
                        <p class="field-error" id="account-role-error"><c:out value="${page.accountErrors['account-role']}"/></p>
                    </c:if>
                </div>

                <div class="field">
                    <label for="account-password">Initial password
                        <span class="req" aria-hidden="true">*</span>
                        <span class="visually-hidden"> (required)</span>
                    </label>
                    <input id="account-password" name="password" type="password" required
                           minlength="6" autocomplete="new-password"
                           <c:if test="${not empty page.accountErrors['account-password']}">aria-invalid="true" aria-describedby="account-password-error"</c:if>>
                    <p class="hint">At least 6 characters. Share it with the person privately.</p>
                    <c:if test="${not empty page.accountErrors['account-password']}">
                        <p class="field-error" id="account-password-error"><c:out value="${page.accountErrors['account-password']}"/></p>
                    </c:if>
                </div>
            </div>

            <p class="hint">All fields are required.</p>

            <div class="form-actions">
                <button class="btn" type="submit">Create account</button>
            </div>
        </form>
    </div>
</details>

<form id="revoke-form" method="post" action="${ctx}/app/security" hidden>
    <input type="hidden" name="csrfToken" value="${csrfToken}">
    <input type="hidden" name="action" value="revoke">
    <input type="hidden" name="invitationId" id="revoke-invitation-id" value="">
</form>

<dialog id="revoke-dialog" aria-labelledby="revoke-title" aria-describedby="revoke-description">
    <div class="dialog-form">
        <div class="dialog-head">
            <div>
                <h2 id="revoke-title">Revoke this invitation?</h2>
                <p class="muted">The link stops working immediately.</p>
            </div>
            <button class="icon-btn" type="button" data-dialog-close
                    aria-label="Close dialog">&times;</button>
        </div>
        <div class="dialog-body">
            <p id="revoke-description">
                The invitation for <strong data-revoke-email></strong> will be revoked.
                You can send a new invitation later.
            </p>
        </div>
        <div class="dialog-foot">
            <button class="btn btn-ghost" type="button" data-dialog-close>Cancel</button>
            <button class="btn btn-danger" type="submit" form="revoke-form">Revoke invitation</button>
        </div>
    </div>
</dialog>

<script src="${ctx}/assets/js/security.js" defer></script>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
