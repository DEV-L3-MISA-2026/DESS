package com.dess.security.web;

import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.shared.i18n.Messages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * The part of an account that is safe to keep in the HTTP session.
 *
 * <p>It deliberately carries no password hash. The JSP layer reads the JavaBean
 * properties (for example {@code ${sessionUser.displayName}}), and the servlets use
 * {@link #isPermitted(String)} for access checks.</p>
 */
public final class SessionUser
{
    /** Session attribute that holds the signed-in user. */
    public static final String SESSION_ATTRIBUTE = "sessionUser";

    private final String id;
    private final String username;
    private final String displayName;
    private final Set<Role> roles;
    private final String scopeUnitId;

    private SessionUser(String id, String username, String displayName, Set<Role> roles,
                        String scopeUnitId)
    {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.roles = Set.copyOf(roles);
        this.scopeUnitId = scopeUnitId;
    }

    /**
     * Builds the session view of an authenticated account.
     *
     * @param account authenticated account
     * @return the session-safe user
     */
    public static SessionUser from(UserAccount account)
    {
        return new SessionUser(account.id(), account.username(), account.displayName(),
                account.roles(), account.scopeUnitId());
    }

    public String getId()
    {
        return id;
    }

    public String getUsername()
    {
        return username;
    }

    public String getDisplayName()
    {
        return displayName;
    }

    public Set<String> getRoleCodes()
    {
        return roles.stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * @return the unit this account is limited to (task PPL-4), or null for the whole
     *         institution
     */
    public String getScopeUnitId()
    {
        return scopeUnitId;
    }

    /**
     * @return true when the account sees and creates only the people of one unit
     */
    public boolean isScoped()
    {
        return scopeUnitId != null;
    }

    public boolean isAdmin()
    {
        return hasRole("ADMIN");
    }

    public boolean hasRole(String roleCode)
    {
        return roleCode != null && roles.stream().anyMatch(role -> roleCode.equals(role.code()));
    }

    public boolean isPermitted(String permissionCode)
    {
        if (permissionCode == null)
        {
            return false;
        }

        return roles.stream()
                .flatMap(role -> role.permissions().stream())
                .anyMatch(permission -> "ALL".equals(permission.code())
                        || permissionCode.equals(permission.code()));
    }

    /**
     * @return the human label of the strongest role, for the account chip
     */
    public String getRoleLabel()
    {
        if (hasRole(RoleCatalog.ADMIN))
        {
            return Messages.get("role.admin");
        }
        if (hasRole(RoleCatalog.PROFESSOR))
        {
            return Messages.get("role.professor");
        }
        if (hasRole(RoleCatalog.STUDENT))
        {
            return Messages.get("role.student");
        }
        // An account with module roles only shows its first one in the usual order.
        for (String code : RoleCatalog.assignableCodes())
        {
            if (hasRole(code))
            {
                return RoleLabels.of(code);
            }
        }

        return Messages.get("role.member");
    }

    /**
     * @return initials for the account chip
     */
    public String getInitials()
    {
        String[] parts = displayName.trim().split("\\s+");

        if (parts.length == 1)
        {
            return parts[0].substring(0, 1).toUpperCase();
        }

        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase();
    }

    /**
     * Stores the signed-in account in a fresh session identifier.
     *
     * <p>Rotating the identifier after login prevents session fixation. Both the
     * sign-in page and the login endpoint call this method, so they cannot drift.</p>
     *
     * @param request current request
     * @param account authenticated account
     */
    public static void establish(HttpServletRequest request, UserAccount account)
    {
        HttpSession session = request.getSession(true);

        // Prevent session fixation: the identifier issued before login must not stay.
        request.changeSessionId();
        session.setAttribute(SESSION_ATTRIBUTE, from(account));
    }

    /**
     * Rebuilds an account view for authorization checks. The password hash is absent on
     * purpose.
     *
     * @return the account without a password hash
     */
    public UserAccount toAccount()
    {
        return new UserAccount(id, username, displayName, null, true, roles, scopeUnitId);
    }
}
