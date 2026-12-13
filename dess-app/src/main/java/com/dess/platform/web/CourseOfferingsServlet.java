package com.dess.platform.web;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.scheduling.application.RoomService;
import com.dess.platform.web.view.CourseOfferingDetailView;
import com.dess.platform.web.view.TeachingSessionRow;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Course offering detail: one course, its groups and its teaching sessions.
 *
 * <p>The offering list lives with the group program page. This servlet only keeps the
 * detail view that the group program links to. Teachers may read only.</p>
 */
@WebServlet("/app/academic/offerings")
public class CourseOfferingsServlet extends HttpServlet
{
    @Inject
    private CourseOfferingService offeringService;

    @Inject
    private CourseService courseService;

    @Inject
    private TeachingSessionService sessionService;

    @Inject
    private RoomService roomService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ACADEMIC_READ))
        {
            return;
        }

        Web.exposeFlash(request);
        String action = Web.param(request, "action");

        if ("detail".equals(action))
        {
            renderDetail(request, response);
        }
        else
        {
            Web.redirect(request, response, "/app/academic/groups?action=offers");
        }
    }

    private void renderDetail(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID offeringId = Web.parseUuid(Web.param(request, "offeringId"), "offering",
                Web.errors(), "offeringId");
        if (offeringId == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing offering id.");
            return;
        }

        CourseOffering offering = offeringService.findById(offeringId)
                .orElseGet(() -> {
                    try
                    {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND,
                                "Offering not found.");
                    }
                    catch (IOException exception)
                    {
                        throw new RuntimeException(exception);
                    }
                    return null;
                });
        if (offering == null)
        {
            return;
        }

        Course course = courseService.get(offering.courseId());
        List<String> groupIds = offering.groupIds().stream()
                .map(UUID::toString)
                .toList();

        Map<UUID, String> roomLabels = new HashMap<>();
        List<TeachingSessionRow> sessions = sessionService.findByOffering(offeringId)
                .stream()
                .map(session -> {
                    String roomLabel = roomLabels.computeIfAbsent(session.roomId(),
                            this::resolveRoomLabel);
                    return new TeachingSessionRow(
                            session.id(), session.startsAt(), session.endsAt(),
                            session.roomId(), roomLabel,
                            session.isCancelled(), session.cancelledBy());
                })
                .toList();

        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        CourseOfferingDetailView view = new CourseOfferingDetailView(
                offering.id(), course.code(), course.title(), offering.academicPeriodId(),
                groupIds, sessions, canWrite,
                Web.form(), Web.errors()
        );

        Views.render(request, response, view);
    }

    private String resolveRoomLabel(UUID roomId)
    {
        return roomService.findById(roomId)
                .map(room -> room.code() + " - " + room.name())
                .orElseGet(roomId::toString);
    }
}
