package com.dess.platform.web;

import java.util.List;
import java.util.stream.Collectors;

import com.dess.academic.application.CourseService;
import com.dess.academic.domain.Course;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.Badge;
import com.dess.platform.web.view.SessionRequestRow;
import com.dess.scheduling.application.RoomService;
import com.dess.shared.i18n.Messages;

/** Shared row building for professor and administrator request lists. */
final class SessionRequestPresentation
{
    private SessionRequestPresentation()
    {
    }

    static SessionRequestRow row(ExamSessionRequest request, PeopleService people,
                                 AssessmentService assessments, CourseService courses,
                                 AssessmentHierarchyService hierarchy, RoomService rooms)
    {
        Assessment assessment = null;
        try
        {
            assessment = assessments.get(request.assessmentId());
        }
        catch (RuntimeException ignored)
        {
            assessment = null;
        }
        String course = "";
        String path = "";
        if (assessment != null)
        {
            Assessment found = assessment;
            course = courses.list().stream()
                    .filter(item -> item.id().equals(found.courseId()))
                    .map(SessionRequestPresentation::courseLabel)
                    .findFirst().orElse("");
            path = hierarchy.pathsForAssessment(assessment).stream()
                    .map(AssessmentHierarchyService.Path::label)
                    .distinct().collect(Collectors.joining(" ; "));
        }
        String room = rooms.findById(request.roomId())
                .map(item -> item.code() + " - " + item.name())
                .orElse(request.roomId().toString());
        Badge status = switch (request.status())
        {
            case PENDING -> Badge.of("warn", Messages.get("sessionRequest.status.pending"));
            case APPROVED -> Badge.of("ok", Messages.get("sessionRequest.status.approved"));
            case REJECTED -> Badge.of("danger", Messages.get("sessionRequest.status.rejected"));
        };
        return new SessionRequestRow(request.id().toString(),
                personName(people, request.professorPersonId()), course,
                assessment == null ? request.assessmentId().toString() : assessment.title(),
                path, room, Web.moment(request.startsAt()), Web.moment(request.endsAt()),
                request.candidatePersonIds().size(),
                names(people, request.candidatePersonIds()),
                names(people, request.invigilatorPersonIds()), status,
                request.decisionReason(),
                request.createdSessionId() == null ? "" : request.createdSessionId().toString(),
                request.status().name().equals("PENDING"));
    }

    static String courseLabel(Course course)
    {
        return course.code() + " - " + course.title();
    }

    static String personName(PeopleService people, long personId)
    {
        return people.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .orElse("#" + personId);
    }

    static String names(PeopleService people, List<Long> personIds)
    {
        return personIds.stream().map(id -> personName(people, id))
                .collect(Collectors.joining(", "));
    }
}
