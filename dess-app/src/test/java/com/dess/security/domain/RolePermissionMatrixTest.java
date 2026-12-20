package com.dess.security.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.dess.security.application.AuthorizationService;
import com.dess.security.application.impl.AuthorizationServiceImpl;

/**
 * Tests de la matrice des rôles et des permissions (Issue #67).
 *
 * <p>Vérifie que chaque rôle possède exactement les permissions attendues
 * et qu'aucune permission non autorisée n'est accessible.</p>
 */
class RolePermissionMatrixTest
{
    private AuthorizationService authzService;
    private UserAccount adminUser;
    private UserAccount professorUser;
    private UserAccount studentUser;
    private UserAccount guestUser;

    @BeforeEach
    void setUp()
    {
        authzService = new AuthorizationServiceImpl();

        adminUser = new UserAccount(
                "u-admin",
                "admin",
                "Administrateur",
                "hash",
                true,
                Set.of(RoleCatalog.admin())
        );

        professorUser = new UserAccount(
                "u-prof",
                "prof.dupont",
                "Professeur Dupont",
                "hash",
                true,
                Set.of(RoleCatalog.professor())
        );

        studentUser = new UserAccount(
                "u-student",
                "etudiant.martin",
                "Étudiant Martin",
                "hash",
                true,
                Set.of(RoleCatalog.student())
        );

        guestUser = new UserAccount(
                "u-guest",
                "invite",
                "Invité",
                "hash",
                true,
                Set.of() // aucun rôle
        );
    }

    // =========================================================================
    // 1. Matrice pour le rôle ADMIN (doit tout pouvoir faire grâce à "ALL")
    // =========================================================================

    @ParameterizedTest(name = "ADMIN doit avoir la permission {0}")
    @ValueSource(strings = {
            RoleCatalog.INSTITUTION_READ,
            RoleCatalog.INSTITUTION_WRITE,
            RoleCatalog.PEOPLE_READ,
            RoleCatalog.PEOPLE_WRITE,
            RoleCatalog.ACADEMIC_READ,
            RoleCatalog.ACADEMIC_WRITE,
            RoleCatalog.SCHEDULING_READ,
            RoleCatalog.SCHEDULING_WRITE,
            RoleCatalog.ASSESSMENT_READ,
            RoleCatalog.ASSESSMENT_WRITE,
            RoleCatalog.SECURITY_MANAGE,
            "nimporte:quelle:action"
    })
    void admin_a_toutes_les_permissions(String permissionCode)
    {
        assertTrue(authzService.isPermitted(adminUser, permissionCode),
                "L'administrateur doit posséder la permission : " + permissionCode);
    }

    // =========================================================================
    // 2. Matrice pour le rôle PROFESSOR : Lecture autorisée
    // =========================================================================

    @ParameterizedTest(name = "PROFESSOR doit pouvoir lire {0}")
    @ValueSource(strings = {
            RoleCatalog.INSTITUTION_READ,
            RoleCatalog.PEOPLE_READ,
            RoleCatalog.ACADEMIC_READ,
            RoleCatalog.SCHEDULING_READ,
            RoleCatalog.ASSESSMENT_READ
    })
    void professeur_a_les_permissions_de_lecture(String permissionCode)
    {
        assertTrue(authzService.isPermitted(professorUser, permissionCode),
                "Le professeur doit avoir accès en lecture à : " + permissionCode);
    }

    @Test
    @DisplayName("DEC-4 : le professeur gère les évaluations et les sessions d'examen")
    void professeur_gere_les_evaluations()
    {
        assertTrue(authzService.isPermitted(professorUser, RoleCatalog.ASSESSMENT_WRITE));
        assertFalse(authzService.isPermitted(studentUser, RoleCatalog.ASSESSMENT_WRITE));
    }

    // =========================================================================
    // 3. Matrice pour le rôle PROFESSOR : Écriture et administration INTERDITES
    // =========================================================================

    @ParameterizedTest(name = "PROFESSOR ne doit PAS avoir {0}")
    @ValueSource(strings = {
            RoleCatalog.INSTITUTION_WRITE,
            RoleCatalog.PEOPLE_WRITE,
            RoleCatalog.ACADEMIC_WRITE,
            RoleCatalog.SCHEDULING_WRITE,
            RoleCatalog.SECURITY_MANAGE,
            "action:inconnue"
    })
    void professeur_n_a_pas_les_permissions_d_ecriture_ni_admin(String permissionCode)
    {
        assertFalse(authzService.isPermitted(professorUser, permissionCode),
                "Le professeur ne doit PAS avoir accès à : " + permissionCode);
    }

    @Test
    void professeur_peut_creer_des_examens()
    {
        assertTrue(authzService.isPermitted(professorUser, RoleCatalog.ASSESSMENT_WRITE));
    }

    // =========================================================================
    // 3b. Matrice pour le rôle STUDENT : lecture seule, pas de données people
    // =========================================================================

    @ParameterizedTest(name = "STUDENT doit pouvoir lire {0}")
    @ValueSource(strings = {
            RoleCatalog.INSTITUTION_READ,
            RoleCatalog.ACADEMIC_READ,
            RoleCatalog.SCHEDULING_READ,
            RoleCatalog.ASSESSMENT_READ
    })
    void etudiant_a_les_permissions_de_lecture(String permissionCode)
    {
        assertTrue(authzService.isPermitted(studentUser, permissionCode),
                "L'étudiant doit avoir accès en lecture à : " + permissionCode);
    }

    @ParameterizedTest(name = "STUDENT ne doit PAS avoir {0}")
    @ValueSource(strings = {
            RoleCatalog.PEOPLE_READ,
            RoleCatalog.INSTITUTION_WRITE,
            RoleCatalog.PEOPLE_WRITE,
            RoleCatalog.ACADEMIC_WRITE,
            RoleCatalog.SCHEDULING_WRITE,
            RoleCatalog.ASSESSMENT_WRITE,
            RoleCatalog.SECURITY_MANAGE,
            "action:inconnue"
    })
    void etudiant_n_a_pas_les_permissions_d_ecriture_ni_admin(String permissionCode)
    {
        assertFalse(authzService.isPermitted(studentUser, permissionCode),
                "L'étudiant ne doit PAS avoir accès à : " + permissionCode);
    }

    // =========================================================================
    // 4. Utilisateur sans rôle (GUEST) : Tout est refusé
    // =========================================================================

    @ParameterizedTest(name = "GUEST ne doit avoir aucune permission : {0}")
    @ValueSource(strings = {
            RoleCatalog.INSTITUTION_READ,
            RoleCatalog.INSTITUTION_WRITE,
            RoleCatalog.PEOPLE_READ,
            RoleCatalog.PEOPLE_WRITE,
            RoleCatalog.ACADEMIC_READ,
            RoleCatalog.SECURITY_MANAGE
    })
    void utilisateur_sans_role_n_a_aucune_permission(String permissionCode)
    {
        assertFalse(authzService.isPermitted(guestUser, permissionCode));
        assertTrue(authzService.permissionsOf(guestUser).isEmpty());
    }

    // =========================================================================
    // 5. Cumul de plusieurs rôles
    // =========================================================================

    @Test
    @DisplayName("Un utilisateur avec plusieurs rôles cumule les permissions")
    void utilisateur_multi_roles_cumule_les_permissions()
    {
        // Rôle sur mesure : peut écrire les personnes
        Role customRole = new Role("RH", "Ressources Humaines", Set.of(
                new Permission(RoleCatalog.PEOPLE_WRITE, "Modifier les personnes")
        ));

        // Utilisateur qui est PROFESSOR + RH
        UserAccount multiRoleUser = new UserAccount(
                "u-multi",
                "prof.rh",
                "Prof & RH",
                "hash",
                true,
                Set.of(RoleCatalog.professor(), customRole)
        );

        // Permissions du professeur (lecture)
        assertTrue(authzService.isPermitted(multiRoleUser, RoleCatalog.INSTITUTION_READ));
        assertTrue(authzService.isPermitted(multiRoleUser, RoleCatalog.PEOPLE_READ));

        // Permission ajoutée par le rôle RH (écriture des personnes)
        assertTrue(authzService.isPermitted(multiRoleUser, RoleCatalog.PEOPLE_WRITE));

        // Permissions qu'il n'a toujours pas
        assertFalse(authzService.isPermitted(multiRoleUser, RoleCatalog.INSTITUTION_WRITE));
        assertFalse(authzService.isPermitted(multiRoleUser, RoleCatalog.SECURITY_MANAGE));
    }

    // =========================================================================
    // 6. Résolution des rôles dans RoleCatalog (par code)
    // =========================================================================

    @Test
    void role_catalog_resout_les_roles_par_code_insensible_a_la_casse()
    {
        Optional<Role> admin = RoleCatalog.byCode("admin");
        Optional<Role> adminUpper = RoleCatalog.byCode("ADMIN");
        Optional<Role> adminSpaced = RoleCatalog.byCode("  Admin  ");

        assertTrue(admin.isPresent());
        assertTrue(adminUpper.isPresent());
        assertTrue(adminSpaced.isPresent());
        assertEquals("ADMIN", admin.get().code());

        Optional<Role> prof = RoleCatalog.byCode("professor");
        assertTrue(prof.isPresent());
        assertEquals("PROFESSOR", prof.get().code());

        Optional<Role> student = RoleCatalog.byCode("student");
        assertTrue(student.isPresent());
        assertEquals("STUDENT", student.get().code());

        // Inconnu ou null
        assertTrue(RoleCatalog.byCode("INCONNU").isEmpty());
        assertTrue(RoleCatalog.byCode(null).isEmpty());
        assertTrue(RoleCatalog.byCode("").isEmpty());
    }

    // =========================================================================
    // 7. Validation des types du domaine Role et Permission
    // =========================================================================

    @Test
    void permission_rejette_code_vide_ou_null()
    {
        assertThrows(NullPointerException.class, () -> new Permission(null, "Description"));
        assertThrows(NullPointerException.class, () -> new Permission("code", null));
        assertThrows(IllegalArgumentException.class, () -> new Permission("  ", "Description"));
    }

    @Test
    void role_rejette_code_ou_nom_vide_ou_null()
    {
        assertThrows(NullPointerException.class, () -> new Role(null, "Nom", Set.of()));
        assertThrows(NullPointerException.class, () -> new Role("CODE", null, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new Role("  ", "Nom", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new Role("CODE", "  ", Set.of()));

        // null pour permissions est accepté et converti en Set vide
        Role roleSansPerms = new Role("CODE", "Nom", null);
        assertNotNull(roleSansPerms.permissions());
        assertTrue(roleSansPerms.permissions().isEmpty());
    }

    // =========================================================================
    // 8. Rôles limités à un seul module (Issue #72)
    // =========================================================================

    @Test
    @DisplayName("Un rôle limité au module scheduling n'accorde aucune autre permission")
    void role_limite_a_un_module_n_accorde_que_ce_module()
    {
        Role schedulingOnly = RoleCatalog.forModule("scheduling", true);
        UserAccount scheduler = new UserAccount(
                "u-sched",
                "scheduler",
                "Planificateur",
                "hash",
                true,
                Set.of(schedulingOnly)
        );

        assertTrue(authzService.isPermitted(scheduler, RoleCatalog.SCHEDULING_READ));
        assertTrue(authzService.isPermitted(scheduler, RoleCatalog.SCHEDULING_WRITE));

        assertFalse(authzService.isPermitted(scheduler, RoleCatalog.INSTITUTION_READ));
        assertFalse(authzService.isPermitted(scheduler, RoleCatalog.PEOPLE_READ));
        assertFalse(authzService.isPermitted(scheduler, RoleCatalog.ACADEMIC_READ));
        assertFalse(authzService.isPermitted(scheduler, RoleCatalog.ASSESSMENT_READ));
        assertFalse(authzService.isPermitted(scheduler, RoleCatalog.SECURITY_MANAGE));
    }

    @Test
    @DisplayName("Un rôle lecture seule sur un module refuse l'écriture")
    void role_module_lecture_seule_refuse_ecriture()
    {
        Role assessmentReader = RoleCatalog.forModule("assessment", false);
        UserAccount reader = new UserAccount(
                "u-assess",
                "assess.reader",
                "Lecteur Examens",
                "hash",
                true,
                Set.of(assessmentReader)
        );

        assertTrue(authzService.isPermitted(reader, RoleCatalog.ASSESSMENT_READ));
        assertFalse(authzService.isPermitted(reader, RoleCatalog.ASSESSMENT_WRITE));
        assertFalse(authzService.isPermitted(reader, RoleCatalog.ACADEMIC_READ));
    }

    @Test
    @DisplayName("byCode lit les rôles par module, sans distinction de casse")
    void byCode_lit_les_roles_par_module()
    {
        Role editor = RoleCatalog.byCode("academic_editor").orElseThrow();
        UserAccount account = new UserAccount("u-acad", "acad", "Acad", "hash", true, Set.of(editor));

        assertEquals("ACADEMIC_EDITOR", editor.code());
        assertTrue(authzService.isPermitted(account, RoleCatalog.ACADEMIC_WRITE));
        assertFalse(authzService.isPermitted(account, RoleCatalog.PEOPLE_READ));
        assertEquals("SCHEDULING_READER", RoleCatalog.byCode(" Scheduling_Reader ").orElseThrow().code());
        assertTrue(RoleCatalog.byCode("SECURITY_MANAGER").orElseThrow().permissions().stream()
                .anyMatch(permission -> RoleCatalog.SECURITY_MANAGE.equals(permission.code())));
    }

    @ParameterizedTest(name = "byCode refuse le code inventé {0}")
    @ValueSource(strings = {"ACADEMIC_ADMIN", "SECURITY_READER", "SECURITY_EDITOR", "_EDITOR",
            "PEOPLE", "FINANCE_EDITOR", "ACADEMIC_EDITOR_EXTRA"})
    void byCode_refuse_un_role_de_module_invente(String code)
    {
        assertTrue(RoleCatalog.byCode(code).isEmpty());
    }

    @Test
    @DisplayName("Chaque code attribuable se relit en un rôle du même code")
    void chaque_code_attribuable_se_relit()
    {
        List<String> codes = RoleCatalog.assignableCodes();

        assertEquals(3, codes.size());
        for (String code : codes)
        {
            assertEquals(code, RoleCatalog.byCode(code).orElseThrow().code());
        }
    }

    @Test
    @DisplayName("forModule rejette un nom de module inconnu ou vide")
    void for_module_rejette_module_invalide()
    {
        assertThrows(IllegalArgumentException.class, () -> RoleCatalog.forModule(null, false));
        assertThrows(IllegalArgumentException.class, () -> RoleCatalog.forModule("  ", true));
        assertThrows(IllegalArgumentException.class, () -> RoleCatalog.forModule("unknown", false));
    }

    @Test
    void role_module_personnalise_resout_les_permissions_d_ecriture()
    {
        Role academicEditor = RoleCatalog.byCode("ACADEMIC_EDITOR")
                .orElseThrow();

        assertTrue(authzService.isPermitted(
                new UserAccount("u-custom", "custom", "Compte personnalisé", "hash", true,
                        Set.of(academicEditor)),
                RoleCatalog.ACADEMIC_WRITE));
    }

    @Test
    void assignableRolesAreOnlyTheThreeMainRoles()
    {
        Set<String> codes = RoleCatalog.assignableRoles().stream()
                .map(Role::code)
                .collect(java.util.stream.Collectors.toSet());

        assertEquals(Set.of("STUDENT", "PROFESSOR", "ADMIN"), codes);
    }

    @Test
    void existingModuleRolesStillResolveForStoredAccounts()
    {
        // Accounts already carrying a module role keep working: byCode is unchanged.
        assertTrue(RoleCatalog.byCode("ACADEMIC_EDITOR").isPresent());
        assertTrue(RoleCatalog.byCode("SECURITY_MANAGER").isPresent());
        assertTrue(authzService.isPermitted(
                new UserAccount("u-legacy", "legacy", "Legacy", "hash", true,
                        Set.of(RoleCatalog.student(), RoleCatalog.forModule("academic", true))),
                RoleCatalog.ACADEMIC_WRITE));
    }
}
