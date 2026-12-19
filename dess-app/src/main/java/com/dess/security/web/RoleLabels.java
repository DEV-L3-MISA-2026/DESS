package com.dess.security.web;

import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

import java.util.Locale;

/**
 * @brief Names a role code in the reader's language.
 *
 * <p>The role names in {@link RoleCatalog} are English and meant for logs. Pages show these
 * labels instead, so a module role reads "Académique (modification)" and not
 * "ACADEMIC_EDITOR".</p>
 */
public final class RoleLabels
{
    private RoleLabels()
    {
    }

    /**
     * @param code a role code, in any case
     * @return the translated label, or the code itself when the role is unknown
     */
    public static String of(String code)
    {
        if (code == null || code.isBlank())
        {
            return "";
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        switch (normalized)
        {
            case RoleCatalog.ADMIN:
                return Messages.get("role.admin");
            case RoleCatalog.PROFESSOR:
                return Messages.get("role.professor");
            case RoleCatalog.STUDENT:
                return Messages.get("role.student");
            case "SECURITY_MANAGER":
                return Messages.get("role.securityManager");
            default:
                break;
        }
        if (RoleCatalog.byCode(normalized).isEmpty())
        {
            return code;
        }
        String module = normalized.substring(0, normalized.lastIndexOf('_'))
                .toLowerCase(Locale.ROOT);
        String moduleName = Messages.get("role.module." + module);
        return normalized.endsWith("_READER")
                ? Messages.get("role.moduleReader", moduleName)
                : Messages.get("role.moduleEditor", moduleName);
    }
}
