package com.dess.security.domain;

import java.util.Optional;
import java.util.Set;

/**
 * The roles used by DESS.
 *
 * <p>The catalog keeps role and permission codes in one place so the web layer, the
 * repository and the tests do not drift apart.</p>
 */
public final class RoleCatalog
{
    public static final String ADMIN = "ADMIN";
    public static final String PROFESSOR = "PROFESSOR";
    public static final String STUDENT = "STUDENT";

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

    private RoleCatalog()
    {
    }

    /**
     * @return the administrator role, which may do everything
     */
    public static Role admin()
    {
        return new Role(ADMIN, "Administrator",
                Set.of(new Permission(PERMISSION_ALL, "All actions")));
    }

    /**
     * @return the professor role, which may read the institution, people, academic, scheduling and assessment data
     */
    public static Role professor()
    {
        return new Role(PROFESSOR, "Professor", Set.of(
                new Permission(INSTITUTION_READ, "View the institution structure"),
                new Permission(PEOPLE_READ, "View people"),
                new Permission(ACADEMIC_READ, "View academic data"),
                new Permission(SCHEDULING_READ, "View the timetable"),
                new Permission(ASSESSMENT_READ, "View assessments and results")));
    }

    /**
     * @return the student role, which may read the institution, academic, scheduling and assessment data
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
     * Builds a role limited to a single module.
     *
     * @param module module name ({@code institution}, {@code people}, {@code academic},
     *               {@code scheduling}, {@code assessment} or {@code security})
     * @param canWrite whether write (or manage) permission is included
     * @return a role scoped to that module only
     */
    public static Role forModule(String module, boolean canWrite)
    {
        if (module == null || module.isBlank())
        {
            throw new IllegalArgumentException("Module name is required");
        }

        String normalized = module.trim().toLowerCase();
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

        String upper = normalized.toUpperCase();
        String suffix = "security".equals(normalized) ? "MANAGER" : (canWrite ? "EDITOR" : "READER");
        String labelSuffix = "security".equals(normalized) ? "Manager" : (canWrite ? "Editor" : "Reader");
        String capitalized = Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
        return new Role(upper + "_" + suffix, capitalized + " " + labelSuffix, permissions);
    }

    /**
     * Resolves a role code.
     *
     * @param code role code, case-insensitive
     * @return the matching role, or an empty result for an unknown code
     */
    public static Optional<Role> byCode(String code)
    {
        if (code == null)
        {
            return Optional.empty();
        }

        return switch (code.trim().toUpperCase())
        {
            case ADMIN -> Optional.of(admin());
            case PROFESSOR -> Optional.of(professor());
            case STUDENT -> Optional.of(student());
            default -> Optional.empty();
        };
    }
}
