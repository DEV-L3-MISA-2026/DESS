<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/views/components/head.jspf" %>
<%@ include file="/WEB-INF/views/components/page-header.jspf" %>

<style>
    .security-simple {
        max-width: 1100px;
    }

    .security-simple h2 {
        margin: 24px 0 10px;
    }

    .security-simple form p,
    .security-simple form label {
        display: block;
        margin: 8px 0 4px;
    }

    .security-simple input,
    .security-simple select,
    .security-simple button {
        min-height: 36px;
        margin-right: 6px;
    }

    .security-simple table {
        width: 100%;
        border-collapse: collapse;
        margin: 10px 0 20px;
    }

    .security-simple th,
    .security-simple td {
        border: 1px solid #ccc;
        padding: 8px;
        text-align: left;
    }

    .security-simple .error {
        color: #900;
    }

    @media (max-width: 700px) {
        .security-simple {
            overflow-x: auto;
        }

        .security-simple input,
        .security-simple select,
        .security-simple button {
            width: 100%;
            margin: 4px 0;
        }
    }
</style>

<div class="security-simple">
    <h2>Invite by email</h2>

    <c:if test="${not empty page.inviteErrors.form}">
        <p class="error"><c:out value="${page.inviteErrors.form}"/></p>
    </c:if>

    <form method="post" action="${ctx}/app/security">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="invite">

        <label for="invite-email">Email address</label>
        <input id="invite-email" name="email" type="email" required
               value="<c:out value='${page.inviteForm.email}'/>">

        <label for="invite-role">Role</label>
        <select id="invite-role" name="role" required>
            <c:forEach var="role" items="${page.inviteRoles}">
                <option value="${role.value}" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
            </c:forEach>
        </select>

        <button type="submit">Create invite link</button>
    </form>

    <c:if test="${not empty page.newInvite}">
        <h2>Invitation link</h2>
        <p>Email: <c:out value="${page.newInvite.email}"/></p>
        <label for="invitation-link">Invitation link</label>
        <input id="invitation-link" type="text" readonly
               value="<c:out value='${page.newInvite.joinUrl}'/>" size="70">
    </c:if>

    <h2>People with access</h2>
    <c:choose>
        <c:when test="${empty page.accounts}">
            <p>No account exists.</p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                <tr>
                    <th>Account</th>
                    <th>Roles</th>
                    <th>Status</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="account" items="${page.accounts}">
                    <tr>
                        <td>
                            <c:out value="${account.displayName}"/><br>
                            <c:out value="${account.username}"/>
                        </td>
                        <td><c:out value="${account.roles}"/></td>
                        <td><c:out value="${account.status.label}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>

    <h2>Invitations</h2>
    <c:choose>
        <c:when test="${empty page.invitations}">
            <p>No invitation yet.</p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                <tr>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Created</th>
                    <th>Expires</th>
                    <th>Status</th>
                    <th>Action</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="invitation" items="${page.invitations}">
                    <tr>
                        <td><c:out value="${invitation.email}"/></td>
                        <td><c:out value="${invitation.roleLabel}"/></td>
                        <td><c:out value="${invitation.createdAt}"/></td>
                        <td><c:out value="${invitation.expiresAt}"/></td>
                        <td><c:out value="${invitation.badge.label}"/></td>
                        <td>
                            <c:if test="${invitation.pending}">
                                <form method="post" action="${ctx}/app/security">
                                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                                    <input type="hidden" name="action" value="revoke">
                                    <input type="hidden" name="invitationId"
                                           value="<c:out value='${invitation.id}'/>">
                                    <button type="submit">Revoke</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>

    <h2>Create an account</h2>

    <c:if test="${not empty page.accountErrors.form}">
        <p class="error"><c:out value="${page.accountErrors.form}"/></p>
    </c:if>

    <form method="post" action="${ctx}/app/security">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <input type="hidden" name="action" value="createAccount">

        <label for="account-username">Username</label>
        <input id="account-username" name="username" type="text" required
               value="<c:out value='${page.accountForm.username}'/>">

        <label for="account-displayName">Display name</label>
        <input id="account-displayName" name="displayName" type="text" required
               value="<c:out value='${page.accountForm.displayName}'/>">

        <label for="account-role">Role</label>
        <select id="account-role" name="role" required>
            <c:forEach var="role" items="${page.accountRoles}">
                <option value="${role.value}" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
            </c:forEach>
        </select>

        <label for="account-password">Initial password</label>
        <input id="account-password" name="password" type="password" required minlength="6">

        <button type="submit">Create account</button>
    </form>
</div>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>
