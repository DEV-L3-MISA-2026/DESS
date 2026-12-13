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

    .security-simple .invite-form {
        display: grid;
        grid-template-columns: minmax(220px, 1fr) minmax(180px, 220px) auto;
        align-items: end;
        gap: 12px;
    }

    .security-simple .form-field {
        min-width: 0;
    }

    .security-simple .form-field label,
    .security-simple .form-field input,
    .security-simple .form-field select {
        width: 100%;
        box-sizing: border-box;
    }

    .security-simple .form-actions {
        margin: 0;
    }

    .security-simple .form-actions button {
        margin: 0;
    }

    @media (max-width: 700px) {
        .security-simple .invite-form {
            grid-template-columns: 1fr;
        }

        .security-simple .form-actions,
        .security-simple .form-actions button {
            width: 100%;
        }

        .security-simple .form-actions button {
            margin: 0;
        }
    }
    .create-account-form {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 12px;
    }
</style>

<div class="security-simple">

    <!-- Petit dashboard -->
    <div class="dashboard">
        
        <!-- Nombre d'utilisateurs -->
        <div class="people_and_access">
            <h2>People and access</h2>
            <table>
                <thead>
                <tr>
                    <th> Nom </th>
                    <th> Role </th>
                    <th> Status </th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="account" items="${page.accounts}">
                    <tr>
                        <td><c:out value="${account.displayName}"/></td>
                        <td><c:out value="${account.roles}"/></td>
                        <td><c:out value="${account.status.label}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            <p>Total users: <c:out value="${page.accountCountLabel}"/></p>
        </div>

        <!-- Nombre d'invitations -->
        <div class="invitations">
            <h2>Invitations</h2>
            <table>
                <thead>
                <tr>
                    <th> Email </th>
                    <th> Role </th>
                    <th> Status </th>
                    <th> Action </th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="invitation" items="${page.invitations}">
                    <tr>
                        <td><c:out value="${invitation.email}"/></td>
                        <td><c:out value="${invitation.roleLabel}"/></td>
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
            <p>Total invitations: <c:out value="${page.pendingCountLabel}"/></p>
        </div>
    </div>

    <!-- Creation d'un compte -->
    <div class="user_creation">

        <!-- Creation d'un compte manuel -->
        <div class="create_manual_account">
            <h2> Creation d'une compte </h2>
            <form method="post" action="${ctx}/app/security" class="create-account-form">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="createAccount">

                <label for="account-username">Nom d'utilisateur</label>
                <input id="account-username" name="username" type="text" required value="${page.accountForm.username}">

                <label for="account-displayName">Nom affiché</label>
                <input id="account-displayName" name="displayName" type="text" required value="${page.accountForm.displayName}">

                <label for="account-role">Role</label>
                <select id="account-role" name="role" required>
                    <c:forEach var="role" items="${page.accountRoles}">
                        <option value="${role.value}" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
                    </c:forEach>
                </select>

                <label for="account-password">Mot de passe : </label>
                <input id="account-password" name="password" type="password" required minlength="6">

                <button type="submit">Creer</button>
            </form>
        </div>

        <!-- Creation d'un compte via invitation -->
        <div class="create_account_by_invitation">
            <h2>Creation d'un compte via invitation</h2>
            <form class="invite-form" method="post" action="${ctx}/app/security">
                <input type="hidden" name="csrfToken" value="${csrfToken}">
                <input type="hidden" name="action" value="invite">

                <div class="form-field">
                    <label for="invite-email">Email address</label>
                    <input id="invite-email" name="email" type="email" required value="${page.inviteForm.email}">
                </div>

                <div class="form-field">
                    <label for="invite-role">Role</label>
                    <select id="invite-role" name="role" required>
                        <c:forEach var="role" items="${page.inviteRoles}">
                            <option value="${role.value}" ${role.selectedAttribute}><c:out value="${role.label}"/></option>
                        </c:forEach>
                    </select>
                </div>

                <div class="form-actions">
                    <button type="submit">Create invite link</button>
                </div>
            </form>
            <c:if test="${not empty page.newInvite}">
                <p>Lien a copier : <c:out value="${page.newInvite.joinUrl}"/></p>
            </c:if>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/components/foot.jspf" %>



