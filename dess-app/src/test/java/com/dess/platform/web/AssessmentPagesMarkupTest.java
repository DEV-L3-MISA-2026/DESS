package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Assessment, eligibility and result pages (ASM-3): no technical field is printed (R1), every
 * list table stacks on a phone (R4), and no English text is written in the page itself (R5).
 */
class AssessmentPagesMarkupTest
{
    private static final Path VIEWS = Path.of("src/main/webapp/WEB-INF/views");
    private static final String[] PAGES = {
            "assessments/index.jsp", "eligibility/index.jsp", "results/index.jsp",
            "results/detail.jsp", "results/entry.jsp"};

    @Test
    void noTechnicalFieldIsPrinted() throws IOException
    {
        String assessments = read("assessments/index.jsp");
        assertFalse(assessments.contains("${assessment.createdAt}"), "creation date printed");
        assertFalse(assessments.contains("key=\"assessments.created\""), "creation date column");
        for (String name : PAGES)
        {
            String page = read(name);
            assertFalse(Pattern.compile("<c:out value=\"\\$\\{[a-z]+\\.studentPersonId\\}\"")
                    .matcher(page).find(), name + " prints a person id");
            assertFalse(page.contains("results.entry.personLabel"), name + " prints a person id");
        }
    }

    @Test
    void everyListTableStacksWithACaptionPerCell() throws IOException
    {
        Pattern table = Pattern.compile("<table([^>]*)>(.*?)</table>", Pattern.DOTALL);
        for (String name : PAGES)
        {
            Matcher matcher = table.matcher(read(name));
            while (matcher.find())
            {
                String body = matcher.group(2);
                if (!body.contains("<thead>"))
                {
                    // A two-column table of row headers reads well on a phone as it is.
                    continue;
                }
                String attributes = matcher.group(1);
                assertTrue(attributes.contains("table-stack") || attributes.contains("result-entry-table"),
                        name + " has a list table that does not stack");
                String rows = body.substring(body.indexOf("<tbody>"), body.indexOf("</tbody>"));
                assertFalse(Pattern.compile("<td(?![^>]*data-label)[^>]*>").matcher(rows).find(),
                        name + " has a cell without data-label");
            }
        }
    }

    @Test
    void pagesHaveNoHardCodedEnglishText() throws IOException
    {
        List<String> found = new ArrayList<>();
        for (String name : PAGES)
        {
            found.addAll(JspText.hardCoded(name, read(name)));
        }
        assertEquals(List.of(), found);
    }

    @Test
    void theTextCheckFindsAWordBetweenTags()
    {
        assertEquals(List.of("x: Edit"), JspText.hardCoded("x", "<button>\n    Edit\n</button>"));
        assertEquals(List.of(), JspText.hardCoded("x", "<button><fmt:message key=\"a\"/></button>"));
    }

    @Test
    void theEditButtonFillsTheSearchSelectCourseField() throws IOException
    {
        // Editing moved to the exam detail: the list only opens the detail,
        // the detail form posts the correction with the course kept.
        String assessments = read("assessments/index.jsp");
        String detail = read("exam-sessions/exam-detail.jsp");

        assertFalse(assessments.contains("data-open-edit-dialog"));
        assertTrue(detail.contains("value=\"updateAssessment\""));
        assertTrue(detail.contains("name=\"courseId\""));
        assertTrue(detail.contains("value=\"exam\""));
    }

    @Test
    void adminAssessmentsHaveNoCreationOrRetakeDialog() throws IOException
    {
        String assessments = read("assessments/index.jsp");
        String hub = read("exam-sessions/index.jsp");
        String courses = read("professor/courses.jsp");

        assertFalse(assessments.contains("createAssessment"), assessments);
        assertFalse(assessments.contains("createRetake"), assessments);
        assertFalse(assessments.contains("create-assessment-dialog"), assessments);
        assertFalse(assessments.contains("retake-assessment-dialog"), assessments);
        assertTrue(assessments.contains("assessments.professorCreationNote"));
        assertFalse(assessments.contains("updateAssessment"));
        assertTrue(hub.contains("sessionRequests.pendingTitle"));
        assertTrue(hub.contains("/app/exam-sessions/requests"));
        assertFalse(hub.contains("page.pendingRequests"), hub);
        assertFalse(hub.contains("<table"), hub);
        String requests = read("exam-sessions/requests.jsp");
        assertTrue(requests.contains("pending-request-card"));
        assertFalse(requests.contains("<table"), requests);
        assertFalse(courses.contains("/app/professor/create-exam"), courses);
        assertFalse(courses.contains("/app/professor/request-session"), courses);
        assertFalse(courses.contains("retakeOf="), courses);
        String sidebar = read("components/sidebar.jsp");
        assertTrue(sidebar.contains("/app/professor/create-exam"));
        assertTrue(sidebar.contains("/app/professor/request-session"));
        String sessionDetail = read("exam-sessions/session-detail.jsp");
        assertFalse(sessionDetail.contains("section=summary"), sessionDetail);
        assertTrue(sessionDetail.contains("data-session-summary"));
        assertTrue(sessionDetail.contains("menu-card-icon"));
        String attendance = read("professor/attendance.jsp");
        assertTrue(attendance.contains("${page.started}"));
        assertTrue(attendance.contains("page.notStartedLabel"));
        assertFalse(courses.contains("professor-request-list"), courses);
        assertTrue(courses.contains("/app/professor/requests"));
        assertFalse(courses.contains("<table"), courses);
        assertTrue(courses.contains("professor-course-grid"));
        assertTrue(courses.contains("data-course-group"));
        assertTrue(courses.contains("professor-course-search"));
        String professorRequests = read("professor/requests.jsp");
        assertTrue(professorRequests.contains("professor.requests.title"));
        assertTrue(professorRequests.contains("professor-request-list"));
        assertTrue(professorRequests.contains("data-request-pagination"));
    }

    @Test
    void professorRequestChoosesCourseBeforeItsExams() throws IOException
    {
        String request = read("professor/request.jsp");
        assertTrue(request.indexOf("1. Cours") < request.indexOf("2. Examen"));
        assertTrue(request.contains("data-request-exam-hint"));
        assertTrue(request.contains("item.offeringId===offeringId"));
        assertTrue(request.contains("exam.value='';"));
        assertTrue(request.contains("assessment.value='';"));
        assertTrue(request.contains("exam.disabled=!offeringId"));
        assertTrue(request.contains("data-request-continue"));
        String admin = read("schedule/index.jsp");
        assertTrue(admin.indexOf("1. Cours") < admin.indexOf("2. Examen"));
        assertTrue(admin.contains("item.courseId===id"));
        assertTrue(admin.contains("exam.value='';"));
        assertTrue(admin.contains("exam.disabled=!id"));
    }

    private static String read(String name) throws IOException
    {
        return Files.readString(VIEWS.resolve(name), StandardCharsets.UTF_8);
    }
}
