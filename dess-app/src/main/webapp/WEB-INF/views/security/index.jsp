<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<div id="security-i18n" hidden
    data-copied="<fmt:message key='security.copied'/>"
    data-nothing-to-copy="<fmt:message key='security.nothingToCopy'/>"
    data-copy-failed="<fmt:message key='security.copyFailed'/>"></div>

<p class="security-summary"><c:out value="${page.summaryLabel}"/></p>

<div class="security-actions-grid">
    <section class="panel" aria-labelledby="group-invite-title">
        <div class="panel-head">
            <h2 class="section-title" id="group-invite-title"><fmt:message key="security.groupInviteTitle"/></h2>
        </div>
        <p class="security-panel-description"><fmt:message key="security.groupInviteNote"/></p>
        <form method="post" action="${ctx}/app/security" class="grid">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="propagande">
            <div class="field">
                <label for="propaganda-group"><fmt:message key="security.group"/></label>
                <select id="propaganda-group" name="groupId" required>
                    <option value=""><fmt:message key="security.chooseGroup"/></option>
                    <c:forEach var="group" items="${page.groups}">
                        <option value="<c:out value='${group.id}'/>"><c:out value="${group.code}"/> - <c:out value="${group.name}"/></option>
                    </c:forEach>
                </select>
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
            <fieldset class="span-2">
                <legend><fmt:message key="security.permissionMode"/></legend>
                <div class="security-permission-modes">
                    <label><input type="radio" name="permissionMode" value="normal" checked> <span><fmt:message key="security.permissionNormal"/></span></label>
                    <label><input type="radio" name="permissionMode" value="custom"> <span><fmt:message key="security.permissionCustom"/></span></label>
                </div>
                <p class="panel-note"><fmt:message key="security.permissionCustomHint"/></p>
                <div class="security-permissions">
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="institution"> <span><fmt:message key="security.permissionInstitution"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="people"> <span><fmt:message key="security.permissionPeople"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="academic"> <span><fmt:message key="security.permissionAcademic"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="scheduling"> <span><fmt:message key="security.permissionScheduling"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="assessment"> <span><fmt:message key="security.permissionAssessment"/></span></label>
                </div>
            </fieldset>
            <div class="form-actions span-2">
                <button type="submit" class="btn"><fmt:message key="security.sendGroupInvites"/></button>
            </div>
        </form>
    </section>

    <section class="panel" aria-labelledby="invite-title">
        <div class="panel-head">
            <h2 class="section-title" id="invite-title"><fmt:message key="security.inviteTitle"/></h2>
        </div>
        <p class="security-panel-description"><fmt:message key="security.inviteNote"/></p>
        <c:if test="${not empty page.inviteErrors.form}">
            <div class="flash error" role="alert"><p><c:out value="${page.inviteErrors.form}"/></p></div>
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
            <fieldset class="span-2">
                <legend><fmt:message key="security.permissionMode"/></legend>
                <div class="security-permission-modes">
                    <label><input type="radio" name="permissionMode" value="normal" checked> <span><fmt:message key="security.permissionNormal"/></span></label>
                    <label><input type="radio" name="permissionMode" value="custom"> <span><fmt:message key="security.permissionCustom"/></span></label>
                </div>
                <p class="panel-note"><fmt:message key="security.permissionCustomHint"/></p>
                <div class="security-permissions">
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="institution"> <span><fmt:message key="security.permissionInstitution"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="people"> <span><fmt:message key="security.permissionPeople"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="academic"> <span><fmt:message key="security.permissionAcademic"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="scheduling"> <span><fmt:message key="security.permissionScheduling"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="assessment"> <span><fmt:message key="security.permissionAssessment"/></span></label>
                </div>
            </fieldset>
            <div class="form-actions span-2">
                <button type="submit" class="btn"><fmt:message key="security.createInvite"/></button>
            </div>
        </form>
    </section>
</div>

<c:if test="${not empty page.newInvite}">
    <section class="panel" aria-labelledby="invite-result-title">
        <div class="panel-head">
            <h2 class="section-title" id="invite-result-title"><fmt:message key="security.inviteReady"/></h2>
        </div>
        <div class="copy-control">
            <div class="field grow">
                <label for="invitation-link"><fmt:message key="security.inviteLinkFor"/> <c:out value="${page.newInvite.email}"/></label>
                <input id="invitation-link" type="text" readonly value="<c:out value='${page.newInvite.joinUrl}'/>">
            </div>
            <button type="button" class="btn" data-copy-target="invitation-link"><fmt:message key="security.copyLink"/></button>
            <span class="copy-feedback" role="status" aria-live="polite"></span>
        </div>
    </section>
</c:if>

<section class="panel" aria-labelledby="accounts-title">
    <div class="panel-head">
        <h2 class="section-title" id="accounts-title"><fmt:message key="security.accountsTitle"/></h2>
        <p class="panel-note"><c:out value="${page.accountCountLabel}"/></p>
    </div>
    <c:choose>
        <c:when test="${empty page.accounts}">
            <c:set var="emptyState" value="${page.accountsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='security.accountsLabel'/>">
                <table>
                    <thead>
                    <tr>
                        <th scope="col"><fmt:message key="security.account"/></th>
                        <th scope="col"><fmt:message key="security.roles"/></th>
                        <th scope="col"><fmt:message key="security.status"/></th>
                        <th scope="col"><fmt:message key="security.actions"/></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="account" items="${page.accounts}">
                        <tr>
                            <td><span class="identity"><strong><c:out value="${account.displayName}"/></strong><span class="mono"><c:out value="${account.username}"/></span></span></td>
                            <td><c:out value="${account.roles}"/></td>
                            <td><c:set var="badge" value="${account.status}"/><%@ include file="/WEB-INF/views/components/status-badge.jspf" %></td>
                            <td>
                                <div class="security-account-actions">
                                    <form method="post" action="${ctx}/app/security">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="accountId" value="<c:out value='${account.id}'/>">
                                        <input type="hidden" name="action" value="${account.active ? 'deactivateAccount' : 'activateAccount'}">
                                        <button type="submit" class="btn btn-ghost btn-sm"><c:choose><c:when test="${account.active}"><fmt:message key="security.deactivate"/></c:when><c:otherwise><fmt:message key="security.activate"/></c:otherwise></c:choose></button>
                                    </form>
                                    <form method="post" action="${ctx}/app/security" class="security-role-form">
                                        <input type="hidden" name="csrfToken" value="${csrfToken}">
                                        <input type="hidden" name="action" value="assignRoles">
                                        <input type="hidden" name="accountId" value="<c:out value='${account.id}'/>">
                                        <input type="hidden" name="permissionMode" value="normal">
                                        <select name="role" aria-label="<fmt:message key='security.role'/>">
                                            <c:forEach var="role" items="${page.accountRoles}"><option value="<c:out value='${role.value}'/>" ${role.selectedAttribute}><c:out value="${role.label}"/></option></c:forEach>
                                        </select>
                                        <button type="submit" class="btn btn-ghost btn-sm"><fmt:message key="security.updateRoles"/></button>
                                    </form>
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

<section class="panel" aria-labelledby="invitations-title">
    <div class="panel-head">
        <h2 class="section-title" id="invitations-title"><fmt:message key="security.invitationsTitle"/></h2>
        <p class="panel-note"><c:out value="${page.pendingCountLabel}"/></p>
    </div>
    <c:choose>
        <c:when test="${empty page.invitations}">
            <c:set var="emptyState" value="${page.invitationsEmpty}"/>
            <%@ include file="/WEB-INF/views/components/empty-state.jspf" %>
        </c:when>
        <c:otherwise>
            <div class="table-wrap" tabindex="0" role="region" aria-label="<fmt:message key='security.invitationsTitle'/>">
                <table class="table-wide">
                    <thead>
                    <tr>
                        <th scope="col"><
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
                            <td><c:set var="badge" value="${invitation.badge}"/><%@ include file="/WEB-INF/views/components/status-badge.jspf" %></td>
                            <td>
                                <div class="row-actions">
                                    <c:choose>
                                        <c:when test="${invitation.pending}">
                                            <span class="copy-control">
                                                <button type="button" class="btn btn-ghost btn-sm" data-copy-text="<c:out value='${invitation.joinUrl}'/>"><fmt:message key="security.copyLink"/></button>
                                                <span class="copy-feedback" role="status" aria-live="polite"></span>
                                            </span>
                                            <form method="post" action="${ctx}/app/security">
                                                <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                <input type="hidden" name="action" value="revoke">
                                                <input type="hidden" name="invitationId" value="<c:out value='${invitation.id}'/>">
                                                <button type="submit" class="btn btn-ghost btn-sm" data-confirm="<fmt:message key='security.revokeConfirmLong'/>"><fmt:message key="security.revoke"/></button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <form method="post" action="${ctx}/app/security">
                                                <input type="hidden" name="csrfToken" value="${csrfToken}">
                                                <input type="hidden" name="action" value="delete">
                                                <input type="hidden" name="invitationId" value="<c:out value='${invitation.id}'/>">
                                                <button type="submit" class="btn btn-ghost btn-sm" data-confirm="<fmt:message key='security.deleteConfirmLong'/>"><fmt:message key="security.delete"/></button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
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

<details class="security-details">
    <summary class="section-title"><fmt:message key="security.createAccountTitle"/></summary>
    <section class="panel" aria-labelledby="create-account-title">
        <c:if test="${not empty page.accountErrors.form}">
            <div class="flash error" role="alert"><p><c:out value="${page.accountErrors.form}"/></p></div>
        </c:if>
        <c:set var="validationErrors" value="${page.accountErrors}"/>
        <%@ include file="/WEB-INF/views/components/validation-summary.jspf" %>
        <form method="post" action="${ctx}/app/security" class="grid" autocomplete="off">
            <input type="hidden" name="csrfToken" value="${csrfToken}">
            <input type="hidden" name="action" value="createAccount">
            <div class="field">
                <label for="account-username"><fmt:message key="security.username"/></label>
                <input id="account-username" name="username" type="text" required maxlength="100" value="<c:out value='${page.accountForm.username}'/>"
                       <c:if test="${not empty page.accountErrors['account-username']}">aria-invalid="true" aria-describedby="account-username-error"</c:if>>
                <c:if test="${not empty page.accountErrors['account-username']}"><p class="field-error" id="account-username-error"><c:out value="${page.accountErrors['account-username']}"/></p></c:if>
            </div>
            <div class="field">
                <label for="account-displayName"><fmt:message key="security.displayName"/></label>
                <input id="account-displayName" name="displayName" type="text" required maxlength="255" value="<c:out value='${page.accountForm.displayName}'/>"
                       <c:if test="${not empty page.accountErrors['account-displayName']}">aria-invalid="true" aria-describedby="account-displayName-error"</c:if>>
                <c:if test="${not empty page.accountErrors['account-displayName']}"><p class="field-error" id="account-displayName-error"><c:out value="${page.accountErrors['account-displayName']}"/></p></c:if>
            </div>
            <div class="field">
                <label for="account-role"><fmt:message key="security.role"/></label>
                <select id="account-role" name="role" required
                        <c:if test="${not empty page.accountErrors['account-role']}">aria-invalid="true" aria-describedby="account-role-error"</c:if>>
                    <option value=""><fmt:message key="security.chooseRole"/></option>
                    <c:forEach var="role" items="${page.accountRoles}"><option value="<c:out value='${role.value}'/>" ${role.selectedAttribute}><c:out value="${role.label}"/></option></c:forEach>
                </select>
                <c:if test="${not empty page.accountErrors['account-role']}"><p class="field-error" id="account-role-error"><c:out value="${page.accountErrors['account-role']}"/></p></c:if>
            </div>
            <fieldset class="span-2">
                <legend><fmt:message key="security.permissionMode"/></legend>
                <div class="security-permission-modes">
                    <label><input type="radio" name="permissionMode" value="normal" checked> <span><fmt:message key="security.permissionNormal"/></span></label>
                    <label><input type="radio" name="permissionMode" value="custom"> <span><fmt:message key="security.permissionCustom"/></span></label>
                </div>
                <p class="panel-note"><fmt:message key="security.permissionCustomHint"/></p>
                <div class="security-permissions">
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="institution"> <span><fmt:message key="security.permissionInstitution"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="people"> <span><fmt:message key="security.permissionPeople"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="academic"> <span><fmt:message key="security.permissionAcademic"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="scheduling"> <span><fmt:message key="security.permissionScheduling"/></span></label>
                    <label class="security-permission-option"><input type="checkbox" name="permission" value="assessment"> <span><fmt:message key="security.permissionAssessment"/></span></label>
                </div>
            </fieldset>
            <div class="field">
                <label for="account-password"><fmt:message key="security.initialPassword"/></label>
                <input id="account-password" name="password" type="password" required minlength="6"
                       <c:if test="${not empty page.accountErrors['account-password']}">aria-invalid="true" aria-describedby="account-password-error"</c:if>>
                <c:if test="${not empty page.accountErrors['account-password']}"><p class="field-error" id="account-password-error"><c:out value="${page.accountErrors['account-password']}"/></p></c:if>
            </div>
            <div class="form-actions span-2">
                <button type="submit" class="btn"><fmt:message key="security.createAccount"/></button>
            </div>
        </form>
    </section>
</details>

<script src="${ctx}/assets/js/security.js?v=${applicationScope.assetVersion}" defer></script>
<%@ include file="/WEB-INF/views/components/foot.jspf" %>
