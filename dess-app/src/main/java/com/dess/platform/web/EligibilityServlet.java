package com.dess.platform.web;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.Course;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.presentation.EligibilityPresentation;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.EligibilityRow;
import com.dess.platform.web.view.EligibilityView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * @brief Candidate eligibility for one assessment definition.
 *
 * <p>The page lists every student and checks each one through
 * {@link EligibilityService}. The candidate source is all students, not
 * an exam session candidate list: sessions usually have no linked
 * candidates yet, so a session-only source would make the page useless.
 * A student is shown eligible only when the service declares it, and an
 * ineligible student carries the reason sentence from
 * {@link EligibilityPresentation}, the single wording of each reason
 * code. Prerequisites are shown as information only; the service does
 * not reject a student on a prerequisite yet.</p>
 *
 * <p>The page is read-only: reading needs {@code assessment:read}, and
 * there is no POST. Professors and students may view it.</p>
 */
@WebServlet("/app/eligibility")
public class EligibilityServlet extends HttpServlet
{

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private EligibilityService eligibilityService;

    @Inject
    private CourseService courseService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Renders the eligibility page of one assessment after the assessment read check, listing eligible and ineligible students.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_READ))
        {
            return;
        }

        String rawId = Web.param(request, "assessment");
        if (rawId.isEmpty())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("eligibility.missingAssessment"));
            return;
        }

        UUID assessmentId;
        try
        {
            assessmentId = UUID.fromString(rawId);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("eligibility.invalidAssessment"));
            return;
        }

        Assessment assessment;
        try
        {
            assessment = assessmentService.get(assessmentId);
        }
        catch (AssessmentNotFoundException exception)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("eligibility.assessmentNotFound"));
            return;
        }
        if (assessment == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("eligibility.assessmentNotFound"));
            return;
        }

        StudentGroup studentGroup = assessment.studentGroupId() == null
                || studentGroupService == null ? null
                : studentGroupService.findById(assessment.studentGroupId())
                        .orElse(null);
        Set<Long> classGroupMembers = studentGroup == null
                || groupEnrollmentService == null ? Set.of()
                : groupEnrollmentService.listByGroupAndPeriod(studentGroup.id(),
                                studentGroup.academicPeriodId()).stream()
                        .map(GroupEnrollment::studentId)
                        .collect(Collectors.toSet());

        List<EligibilityRow> eligible = new ArrayList<>();
        List<EligibilityRow> ineligible = new ArrayList<>();

        List<StudentProfile> students = new ArrayList<>(peopleService.listStudents());
        students.sort(Comparator.comparingLong(StudentProfile::personId));

        for (StudentProfile student : students)
        {
            EligibilityService.Eligibility outcome =
                    eligibilityService.check(assessmentId, student.personId());
            EligibilityRow row = new EligibilityRow(
                    student.personId(),
                    studentName(student.personId()),
                    student.registrationNumber(),
                    outcome.eligible(),
                    EligibilityPresentation.reasonMessages(outcome,
                            student.personId()),
                    assessment.studentGroupId() == null ? "\u2014"
                            : classGroupMembers.contains(student.personId())
                                    ? Messages.get("eligibility.inClassGroup")
                                    : Messages.get("eligibility.notInClassGroup"));
            if (outcome.eligible())
            {
                eligible.add(row);
            }
            else
            {
                ineligible.add(row);
            }
        }

        List<String> prerequisites = eligibilityService
                .prerequisitesOf(assessmentId).stream()
                .map(prerequisite -> Messages.get("eligibility.prerequisite",
                        prerequisite.requiredCourseTitle(),
                        prerequisite.minimumGrade().toPlainString()))
                .toList();

        EligibilityView view = new EligibilityView(
                assessment.title(),
                courseLabel(assessment.courseId()),
                assessment.studentGroupId() == null ? Messages.get("assessments.noGroup")
                        : studentGroup == null ? Messages.get("assessments.unknownGroup")
                                : CatalogLabels.group(studentGroup),
                AssessmentPresentation.typeLabel(assessment.type()),
                assessment.maximumScore().toPlainString(),
                Messages.get("assessments.durationValue", assessment.durationMinutes()),
                assessment.active(),
                backHref(request),
                eligible,
                ineligible,
                prerequisites);

        Views.render(request, response, view);
    }

    /**
     * @brief Returns the label of a course, or the unknown-course message.
     * @param courseId id of the course
     * @return the course label, or the unknown-course message when not found
     */
    private String courseLabel(UUID courseId)
    {
        try
        {
            Course course = courseService.get(courseId);
            if (course == null)
            {
                return Messages.get("assessments.unknownCourse");
            }
            return CatalogLabels.course(course);
        }
        catch (CourseNotFoundException exception)
        {
            return Messages.get("assessments.unknownCourse");
        }
    }

    /**
     * @brief Returns the full name of a student person.
     * @param studentPersonId id of the student person
     * @return the person's name, or a fallback label with the id when unknown
     */
    private String studentName(long studentPersonId)
    {
        return peopleService.findById(studentPersonId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isEmpty())
                .orElse(Messages.get("results.entry.person", studentPersonId));
    }

    /**
     * @brief Builds the assessments path keeping the return filters.
     * @param request current request
     * @return the assessments path with type, course and group filters when present
     */
    private static String backHref(HttpServletRequest request)
    {
        String filterType = Web.param(request, "returnType");
        String filterCourse = Web.param(request, "returnCourse");
        String filterGroup = Web.param(request, "returnGroup");
        StringBuilder path = new StringBuilder("/app/assessments");
        String separator = "?";
        if (!filterType.isBlank())
        {
            path.append(separator).append("type=")
                    .append(URLEncoder.encode(filterType, StandardCharsets.UTF_8));
            separator = "&";
        }
        if (!filterCourse.isBlank())
        {
            path.append(separator).append("course=")
                    .append(URLEncoder.encode(filterCourse, StandardCharsets.UTF_8));
            separator = "&";
        }
        if (!filterGroup.isBlank())
        {
            path.append(separator).append("group=")
                    .append(URLEncoder.encode(filterGroup, StandardCharsets.UTF_8));
        }
        return path.toString();
    }
}
