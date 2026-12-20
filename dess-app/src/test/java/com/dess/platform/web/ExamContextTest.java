package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.institution.application.CreateUnitCommand;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.application.UpdateUnitCommand;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.platform.web.view.HierarchyContextView;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Generic hierarchy context: the same selector and filtering work for a
 * university, a lycee under a CISCO and a college, with long names and
 * deep trees. No level name is fixed in the logic, labels come from the
 * configured unit types.
 */
class ExamContextTest
{
    @Test
    void lyceeUnderCiscoFiltersExamsAndScope()
    {
        FakeTree tree = new FakeTree(List.of(
                unit("dren", "DREN Analamanga", "DREN", null),
                unit("cisco-a", "CISCO Antananarivo Renivohitra", "CISCO", "dren"),
                unit("cisco-b", "CISCO Atsimondrano", "CISCO", "dren"),
                unit("lycee-a", "Lycée Jean Joseph Rabearivelo", "LYCEE", "cisco-a"),
                unit("terminale", "Terminale", "NIVEAU", "lycee-a"),
                unit("serie-d", "Série D", "SERIE", "terminale"),
                unit("lycee-b", "Lycée Moderne Ampefiloha", "LYCEE", "cisco-b")));
        Assessment exam = exam("Mathématiques Terminale D");
        AssessmentHierarchyService hierarchy = paths(tree,
                List.of("dren", "cisco-a", "lycee-a", "terminale", "serie-d"));

        assertTrue(ExamContext.assessmentVisible(exam, "cisco-a", "cisco-a",
                hierarchy), "exam of the chosen CISCO is visible");
        assertTrue(ExamContext.assessmentVisible(exam, "lycee-a", null,
                hierarchy), "exam of the chosen lycee is visible");
        assertFalse(ExamContext.assessmentVisible(exam, "cisco-b", null,
                hierarchy), "exam of another CISCO is hidden");
        assertFalse(ExamContext.assessmentVisible(exam, null, "cisco-b",
                hierarchy), "limited admin never sees outside the scope");
        assertTrue(ExamContext.allowed(tree, "serie-d", "cisco-a"),
                "admin CISCO may choose below the CISCO");
        assertFalse(ExamContext.allowed(tree, "lycee-b", "cisco-a"),
                "admin CISCO may not choose another CISCO lycee");
        assertFalse(ExamContext.allowed(tree, "inconnu", null),
                "unknown unit is refused");

        HierarchyContextView view = ExamContext.view(tree, "cisco-a", "lycee-a",
                ExamContextTest::typeLabel, Map.of());
        assertEquals("DREN Analamanga / CISCO Antananarivo Renivohitra"
                + " / Lycée Jean Joseph Rabearivelo", view.getLabel());
        assertTrue(view.getOptions().stream().anyMatch(option ->
                        option.getLabel().contains("Série : Série D")),
                "real type labels in the selector");
        assertTrue(view.getOptions().stream().noneMatch(option ->
                        option.getValue().equals("lycee-b")),
                "selector only offers the admin perimeter");
    }

    @Test
    void collegeLevelsFilterTheSameWay()
    {
        FakeTree tree = new FakeTree(List.of(
                unit("cisco", "CISCO Fianarantsoa", "CISCO", null),
                unit("college", "Collège Saint Joseph", "COLLEGE", "cisco"),
                unit("sixieme", "6e", "NIVEAU", "college"),
                unit("troisieme", "3e", "NIVEAU", "college"),
                unit("classe-3a", "Classe 3e A", "CLASSE", "troisieme")));
        Assessment exam = exam("Français 3e, épreuve très longue de fin de trimestre");
        AssessmentHierarchyService hierarchy = paths(tree,
                List.of("cisco", "college", "troisieme", "classe-3a"));

        assertTrue(ExamContext.assessmentVisible(exam, "college", "college",
                hierarchy));
        assertTrue(ExamContext.assessmentVisible(exam, "troisieme", null,
                hierarchy));
        assertFalse(ExamContext.assessmentVisible(exam, "sixieme", null,
                hierarchy), "another level hides the exam");
        HierarchyContextView view = ExamContext.view(tree, null, "classe-3a",
                ExamContextTest::typeLabel, Map.of());
        assertTrue(view.getOptions().stream().anyMatch(option ->
                option.getLabel().startsWith("            Classe : Classe 3e A")),
                "deep options are indented by depth");
    }

    @Test
    void longUniversityNamesStayWholeInTheContextLabel()
    {
        String longName = "Université d'Antananarivo, Faculté des Sciences "
                + "et Technologies, Mention Informatique et Mathématiques";
        FakeTree tree = new FakeTree(List.of(
                unit("univ", longName, "UNIVERSITE", null),
                unit("fac", "Faculté des Sciences", "FACULTE", "univ"),
                unit("mention", "Mention Informatique", "MENTION", "fac"),
                unit("parcours", "Parcours Génie Logiciel", "PARCOURS", "mention"),
                unit("l3", "Licence 3", "NIVEAU", "parcours")));
        HierarchyContextView view = ExamContext.view(tree, null, "l3",
                ExamContextTest::typeLabel, Map.of());

        assertTrue(view.getLabel().startsWith(longName),
                "full long name kept, the page clamps it visually");
        assertTrue(view.getLabel().endsWith("Licence 3"));
        assertEquals(5, view.getOptions().size());
    }

    @Test
    void listsHaveNoActionButtonsAndOpenTheDetail() throws IOException
    {
        String sessions = read(
                "src/main/webapp/WEB-INF/views/exam-sessions/sessions.jsp");
        assertFalse(sessions.contains("session-actions"),
                "no actions column in the sessions list");
        assertFalse(sessions.contains("data-cancel-session"),
                "no cancel button in the sessions list");
        assertFalse(sessions.contains("examSessions.seatingPlan"),
                "no seating button in the sessions list");
        assertTrue(sessions.contains(
                "/app/exam-sessions/detail?sessionId=${session.id}"),
                "clicking the session opens its detail");
        assertTrue(sessions.contains("compact-filters"),
                "compact session filters");

        String exams = read("src/main/webapp/WEB-INF/views/assessments/index.jsp");
        assertFalse(exams.contains("data-open-edit-dialog"),
                "no edit button in the exams list");
        assertFalse(exams.contains("data-open-confirm-dialog"),
                "no deactivate button in the exams list");
        assertTrue(exams.contains("exam-group-title"),
                "hierarchy shown once per group");
        assertTrue(exams.contains("page.hasNextPage"),
                "exams list is paginated");
        assertTrue(exams.contains("title=\"<c:out value='${assessment.title}'/>\""),
                "full exam name in the title attribute");
        assertTrue(exams.contains("exam-card-code"),
                "course code apart from the title");

        String detail = read(
                "src/main/webapp/WEB-INF/views/exam-sessions/exam-detail.jsp");
        assertTrue(detail.contains("/app/eligibility?assessment="),
                "eligibility lives in the exam detail");
        assertTrue(detail.contains("value=\"updateAssessment\""),
                "edit lives in the exam detail");
        assertTrue(detail.contains("deactivateAssessment"),
                "deactivate lives in the exam detail");

        String sessionDetail = read(
                "src/main/webapp/WEB-INF/views/exam-sessions/session-detail.jsp");
        assertTrue(sessionDetail.contains("examSessions.seatingPlan"));
        assertTrue(sessionDetail.contains("examSessions.results"));
        assertTrue(sessionDetail.contains("value=\"cancelSession\""),
                "cancel lives in the session detail");
    }

    @Test
    void contextSelectorAndBarAreOnEveryExamPage() throws IOException
    {
        String hub = read("src/main/webapp/WEB-INF/views/exam-sessions/index.jsp");
        assertTrue(hub.contains("contextSelector"),
                "hub shows the hierarchy selector");
        for (String page : List.of(
                "src/main/webapp/WEB-INF/views/assessments/index.jsp",
                "src/main/webapp/WEB-INF/views/exam-sessions/sessions.jsp",
                "src/main/webapp/WEB-INF/views/exam-sessions/requests.jsp",
                "src/main/webapp/WEB-INF/views/results/index.jsp",
                "src/main/webapp/WEB-INF/views/schedule/index.jsp"))
        {
            assertTrue(read(page).contains("hierarchy-context.jspf"),
                    page + " shows the chosen context");
        }
        String css = read("src/main/webapp/assets/css/pages.css");
        assertTrue(css.contains("-webkit-line-clamp: 2"),
                "long titles clamp to two lines");
        assertTrue(css.contains(".compact-filters input"),
                "compact filter controls");
    }

    private static String typeLabel(String typeCode)
    {
        return switch (typeCode)
        {
            case "DREN" -> "DREN";
            case "CISCO" -> "CISCO";
            case "LYCEE" -> "Lycée";
            case "COLLEGE" -> "Collège";
            case "NIVEAU" -> "Niveau";
            case "SERIE" -> "Série";
            case "CLASSE" -> "Classe";
            case "UNIVERSITE" -> "Université";
            case "FACULTE" -> "Faculté";
            case "MENTION" -> "Mention";
            case "PARCOURS" -> "Parcours";
            default -> "";
        };
    }

    private static OrganizationalUnit unit(String id, String name, String type,
                                           String parent)
    {
        return new OrganizationalUnit(id, id, name, null, type, parent, Map.of());
    }

    private static Assessment exam(String title)
    {
        return new Assessment(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), title, AssessmentType.EXAM,
                new BigDecimal("20"), 120, true, OffsetDateTime.now());
    }

    private static AssessmentHierarchyService paths(FakeTree tree,
                                                    List<String> unitIds)
    {
        List<OrganizationalUnit> units = unitIds.stream()
                .map(id -> tree.getById(id).orElseThrow()).toList();
        AssessmentHierarchyService.Path path =
                new AssessmentHierarchyService.Path(UUID.randomUUID(),
                        UUID.randomUUID(), "GRP", "Groupe", units);
        return new AssessmentHierarchyService()
        {
            @Override public List<Path> pathsForCourse(UUID courseId,
                                                       UUID groupId)
            {
                return List.of(path);
            }

            @Override public List<Path> requireLinked(UUID courseId,
                                                      UUID groupId)
            {
                return List.of(path);
            }
        };
    }

    private static String read(String path) throws IOException
    {
        return Files.readString(Path.of(path), StandardCharsets.UTF_8);
    }

    /** In-memory institution tree, whatever its shape. */
    private static final class FakeTree implements HierarchyService
    {
        private final List<OrganizationalUnit> units;

        FakeTree(List<OrganizationalUnit> units)
        {
            this.units = units;
        }

        @Override public Optional<OrganizationalUnit> getById(String id)
        {
            return units.stream().filter(unit -> unit.id().equals(id))
                    .findFirst();
        }

        @Override public Optional<OrganizationalUnit> getByCode(String code)
        {
            return units.stream().filter(unit -> unit.code().equals(code))
                    .findFirst();
        }

        @Override public List<OrganizationalUnit> getRoots()
        {
            return units.stream().filter(OrganizationalUnit::isRoot).toList();
        }

        @Override public List<OrganizationalUnit> getChildren(String id)
        {
            return units.stream().filter(unit -> id.equals(unit.parentId()))
                    .toList();
        }

        @Override public Optional<OrganizationalUnit> getParent(String id)
        {
            return getById(id).flatMap(unit -> unit.parentId() == null
                    ? Optional.empty() : getById(unit.parentId()));
        }

        @Override public List<OrganizationalUnit> getDescendants(String id)
        {
            List<OrganizationalUnit> found = new ArrayList<>();
            for (OrganizationalUnit child : getChildren(id))
            {
                found.add(child);
                found.addAll(getDescendants(child.id()));
            }
            return found;
        }

        @Override public List<OrganizationalUnit> getAncestors(String id)
        {
            List<OrganizationalUnit> found = new ArrayList<>();
            Optional<OrganizationalUnit> parent = getParent(id);
            while (parent.isPresent())
            {
                found.add(parent.get());
                parent = getParent(parent.get().id());
            }
            return found;
        }

        @Override public List<OrganizationalUnit> getPath(String id)
        {
            List<OrganizationalUnit> path = new ArrayList<>(getAncestors(id));
            java.util.Collections.reverse(path);
            getById(id).ifPresent(path::add);
            return path;
        }

        @Override public List<OrganizationalUnit> getByType(String typeCode)
        {
            return units.stream()
                    .filter(unit -> unit.typeCode().equals(typeCode)).toList();
        }

        @Override public List<OrganizationalUnit> getSubtree(String id)
        {
            List<OrganizationalUnit> found = new ArrayList<>();
            getById(id).ifPresent(found::add);
            found.addAll(getDescendants(id));
            return found;
        }

        @Override public boolean isDescendantOf(String candidateId,
                                                String ancestorId)
        {
            return getAncestors(candidateId).stream()
                    .anyMatch(unit -> unit.id().equals(ancestorId));
        }

        @Override public boolean areInSameBranch(String idA, String idB)
        {
            return idA.equals(idB) || isDescendantOf(idA, idB)
                    || isDescendantOf(idB, idA);
        }

        @Override public Optional<OrganizationalUnit> getNearestCommonAncestor(
                String idA, String idB)
        {
            return getPath(idA).stream()
                    .filter(unit -> areInSameBranch(unit.id(), idB))
                    .reduce((first, second) -> second);
        }

        @Override public OrganizationalUnit createUnit(CreateUnitCommand command)
        {
            throw new UnsupportedOperationException();
        }

        @Override public OrganizationalUnit updateUnit(String id,
                                                       UpdateUnitCommand command)
        {
            throw new UnsupportedOperationException();
        }

        @Override public OrganizationalUnit moveUnit(String id, String newParentId)
        {
            throw new UnsupportedOperationException();
        }

        @Override public void deleteUnit(String id)
        {
            throw new UnsupportedOperationException();
        }
    }
}
