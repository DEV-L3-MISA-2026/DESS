package com.dess.security.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Rôles utilisés dans DESS.
 *
 * <p>Ce catalogue centralise les codes des rôles et des permissions afin que la couche
 * web, le dépôt et les tests utilisent les mêmes valeurs.</p>
 */
public final class RoleCatalog
{
    /**
     * Ce soit les roles 3 roles
     */
    public static final String ADMIN = "ADMIN";
    public static final String PROFESSOR = "PROFESSOR";
    public static final String STUDENT = "STUDENT";

    /**
     * Permission
     */
    public static final String PERMISSION_ALL = "ALL";
    public static final String INSTITUTION_READ = "institution:read";
    public static final String INSTITUTION_WRITE = "institution:write";
    public static final String PEOPLE_READ = "people:read";
    public static final String PEOPLE_WRITE = "people:write";
    public static final String ACADEMIC_READ = "academic:read";
    public static final String ACADEMIC_WRITE = "academic:write";
    public static final String SCHEDULING_READ = "scheduling:read";
    public static final String SCHEDULING_WRITE = "scheduling:write";
    public static final String ASSESSMENT_READ = "assessment:read";
    public static final String ASSESSMENT_WRITE = "assessment:write";
    public static final String SECURITY_MANAGE = "security:manage";

    /** Modules that have a reader and an editor role. Security has only a manager role. */
    private static final List<String> MODULES =
            List.of("institution", "people", "academic", "scheduling", "assessment");

    private RoleCatalog()
    {
    }

    /**
     * @return le rôle administrateur, qui possède toutes les permissions
     */
    public static Role admin()
    {
        return new Role(ADMIN, "Administrator",Set.of(new Permission(PERMISSION_ALL, "All actions")));
    }

    /**
     * @return le rôle professeur, qui peut consulter l'institution, les personnes,
     *         les données académiques, les horaires, les évaluations et les résultats
     */
    public static Role professor()
    {
        return new Role(PROFESSOR, "Professor", Set.of(
                new Permission(INSTITUTION_READ, "View the institution structure"),
                new Permission(PEOPLE_READ, "View people"),
                new Permission(ACADEMIC_READ, "View academic data"),
                new Permission(SCHEDULING_READ, "View the timetable"),
                new Permission(ASSESSMENT_READ, "View assessments and results"),
                new Permission(ASSESSMENT_WRITE, "Create assessments and exam sessions")));
    }

    /**
     * @return le rôle étudiant, qui peut consulter l'institution, les données
     *         académiques, les horaires, les évaluations et les résultats
     */
    public static Role student()
    {
        return new Role(STUDENT, "Student", Set.of(
                new Permission(INSTITUTION_READ, "View the institution structure"),
                new Permission(ACADEMIC_READ, "View academic data"),
                new Permission(SCHEDULING_READ, "View the timetable"),
                new Permission(ASSESSMENT_READ, "View assessments and results")));
    }

    /**
     * Crée un rôle limité à un seul module.
     *
     * @param module nom du module ({@code institution}, {@code people}, {@code academic},
     *               {@code scheduling}, {@code assessment} ou {@code security})
     * @param canWrite indique si le rôle inclut le droit de modifier ou de gérer le module
     * @return un rôle limité au module demandé
     */
    public static Role forModule(String module, boolean canWrite)
    {
        if (module == null || module.isBlank())
        {
            throw new IllegalArgumentException("Module name is required");
        }

        String normalized = module.trim().toLowerCase(java.util.Locale.ROOT);
        Set<Permission> permissions = switch (normalized)
        {
            case "institution" -> canWrite
                    ? Set.of(new Permission(INSTITUTION_READ, "View the institution structure"),
                    new Permission(INSTITUTION_WRITE, "Edit the institution structure"))
                    : Set.of(new Permission(INSTITUTION_READ, "View the institution structure"));
            case "people" -> canWrite
                    ? Set.of(new Permission(PEOPLE_READ, "View people"),
                    new Permission(PEOPLE_WRITE, "Manage people"))
                    : Set.of(new Permission(PEOPLE_READ, "View people"));
            case "academic" -> canWrite
                    ? Set.of(new Permission(ACADEMIC_READ, "View academic data"),
                    new Permission(ACADEMIC_WRITE, "Manage academic data"))
                    : Set.of(new Permission(ACADEMIC_READ, "View academic data"));
            case "scheduling" -> canWrite
                    ? Set.of(new Permission(SCHEDULING_READ, "View the timetable"),
                    new Permission(SCHEDULING_WRITE, "Manage timetable bookings"))
                    : Set.of(new Permission(SCHEDULING_READ, "View the timetable"));
            case "assessment" -> canWrite
                    ? Set.of(new Permission(ASSESSMENT_READ, "View assessments and results"),
                    new Permission(ASSESSMENT_WRITE, "Manage assessments and results"))
                    : Set.of(new Permission(ASSESSMENT_READ, "View assessments and results"));
            case "security" -> Set.of(new Permission(SECURITY_MANAGE, "Manage security and accounts"));
            default -> throw new IllegalArgumentException("Unknown module: " + module);
        };

        String suffix = "security".equals(normalized) ? "MANAGER" : (canWrite ? "EDITOR" : "READER");
        String capitalized = Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
        return new Role(normalized.toUpperCase(java.util.Locale.ROOT) + "_" + suffix, capitalized + " "
                + ("security".equals(normalized) ? "Manager" : (canWrite ? "Editor" : "Reader")),
                permissions);
    }

    /**
     * Recherche un rôle à partir de son code.
     *
     * @param code code du rôle, sans distinction entre majuscules et minuscules
     * @return le rôle correspondant, ou un résultat vide si le code est inconnu
     */
    public static Optional<Role> byCode(String code)
    {
        if (code == null)
        {
            return Optional.empty();
        }

        String normalized = code.trim().toUpperCase(java.util.Locale.ROOT);
        return switch (normalized)
        {
            case ADMIN -> Optional.of(admin());
            case PROFESSOR -> Optional.of(professor());
            case STUDENT -> Optional.of(student());
            default -> moduleRole(normalized);
        };
    }

    /**
     * @return every standard or module-scoped role that an administrator may grant
     */
    public static List<Role> assignableRoles()
    {
        return List.of(
                admin(), professor(), student(),
                forModule("institution", false), forModule("institution", true),
                forModule("people", false), forModule("people", true),
                forModule("academic", false), forModule("academic", true),
                forModule("scheduling", false), forModule("scheduling", true),
                forModule("assessment", false), forModule("assessment", true),
                forModule("security", true));
    }

    private static Optional<Role> resolveModuleRole(String code)
    {
        if (code.endsWith("_EDITOR") || code.endsWith("_READER")
                || code.endsWith("_MANAGER"))
        {
            String module;
            boolean canWrite;

            if (code.endsWith("_MANAGER") && code.startsWith("SECURITY_"))
            {
                module = "security";
                canWrite = true;
            }
            else if (code.endsWith("_EDITOR"))
            {
                module = code.substring(0, code.length() - "_EDITOR".length()).toLowerCase(java.util.Locale.ROOT);
                canWrite = true;
            }
            else
            {
                module = code.substring(0, code.length() - "_READER".length()).toLowerCase(java.util.Locale.ROOT);
                canWrite = false;
            }

            try
            {
                return Optional.of(forModule(module, canWrite));
            }
            catch (IllegalArgumentException exception)
            {
                return Optional.empty();
            }
        }

        return Optional.empty();
    }

    /**
     * Codes that an administrator may give to an account or an invitation: the three main
     * roles, then a reader and an editor role for each module, then the security manager.
     *
     * @return every assignable role code, in display order
     */
    public static List<String> assignableCodes()
    {
        List<String> codes = new ArrayList<>(List.of(STUDENT, PROFESSOR, ADMIN));
        for (String module : MODULES)
        {
            codes.add(forModule(module, false).code());
            codes.add(forModule(module, true).code());
        }
        codes.add(forModule("security", true).code());
        return List.copyOf(codes);
    }

    /**
     * Reads a module role code such as {@code ACADEMIC_EDITOR}. Only the exact codes that
     * {@link #forModule(String, boolean)} produces are accepted, so {@code SECURITY_READER}
     * or {@code ACADEMIC_ADMIN} stay unknown.
     */
    private static Optional<Role> moduleRole(String code)
    {
        int separator = code.lastIndexOf('_');
        if (separator <= 0)
        {
            return Optional.empty();
        }
        String module = code.substring(0, separator).toLowerCase(java.util.Locale.ROOT);
        if (!MODULES.contains(module) && !"security".equals(module))
        {
            return Optional.empty();
        }
        boolean canWrite = !code.endsWith("_READER");
        Role role = forModule(module, canWrite);
        return role.code().equals(code) ? Optional.of(role) : Optional.empty();
    }
}
