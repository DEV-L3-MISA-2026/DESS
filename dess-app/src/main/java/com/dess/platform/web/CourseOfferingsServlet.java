package com.dess.platform.web;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.scheduling.application.RoomService;
import com.dess.platform.web.view.CourseOfferingDetailView;
import com.dess.platform.web.view.CourseOfferingRow;
import com.dess.platform.web.view.CourseOfferingsView;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.PeriodRow;
import com.dess.platform.web.view.TeachingSessionRow;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Course offerings list and detail view.
 *
 * <p>Lists offerings across all periods or for one selected period, and links each
 * offering to its teaching sessions detail view and to the group program page.</p>
 */
@WebServlet("/app/academic/offerings")
public class CourseOfferingsServlet extends HttpServlet
{
    @Inject
    private CourseOfferingService offeringService;

    @Inject
    private CourseService courseService;

    @Inject
    private PeriodService periodService;

    @Inject
    private TeachingSessionService sessionService;

    @Inject
    private RoomService roomService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Handles GET on the offerings page after the academic read check, rendering the detail or the list view.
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
            renderList(request, response);
        }
    }

    /**
     * @brief Renders the offerings list of the selected period, or a 400 error when the period id is invalid.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void renderList(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        String rawPeriodId = Web.param(request, "periodId");
        long selectedPeriodId = 0;
        if (!rawPeriodId.isBlank())
        {
            try
            {
                selectedPeriodId = Long.parseLong(rawPeriodId.trim());
            }
            catch (NumberFormatException exception)
            {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid period id.");
                return;
            }
            if (selectedPeriodId <= 0)
            {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid period id.");
                return;
            }
        }

        List<AcademicPeriod> periods = periodService.listAll();
        Map<Long, String> periodLabels = new LinkedHashMap<>();
        List<Option> periodOptions = new ArrayList<>();
        periodOptions.add(Option.of("", Messages.get("academic.allPeriods"),
                selectedPeriodId <= 0));

        for (AcademicPeriod period : periods)
        {
            String label = period.academicYear() + " · "
                    + PeriodRow.termLabel(period.type(), period.term(), period.label());
            periodLabels.put(period.id(), label);
            periodOptions.add(Option.of(String.valueOf(period.id()), label,
                    period.id() == selectedPeriodId));
        }

        List<CourseOffering> matchedOfferings = new ArrayList<>();
        if (selectedPeriodId > 0)
        {
            matchedOfferings.addAll(offeringService.findByPeriod(selectedPeriodId));
        }
        else
        {
            for (AcademicPeriod period : periods)
            {
                matchedOfferings.addAll(offeringService.findByPeriod(period.id()));
            }
        }

        Map<UUID, Course> courseCache = new HashMap<>();
        List<CourseOfferingRow> rows = new ArrayList<>();
        for (CourseOffering offering : matchedOfferings)
        {
            Course course = courseCache.computeIfAbsent(offering.courseId(), courseService::get);
            int sessionCount = sessionService.findByOffering(offering.id()).size();
            rows.add(new CourseOfferingRow(
                    offering.id(), course.code(), course.title(),
                    offering.academicPeriodId(), offering.groupIds().size(), sessionCount));
        }

        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        CourseOfferingsView view = new CourseOfferingsView(
                rows, periodLabels, periodOptions, selectedPeriodId, canWrite);
        Views.render(request, response, view);
    }

    /**
     * @brief Renders the detail view of one offering with its teaching sessions, or a 400 or 404 error.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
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

    /**
     * @brief Resolves a room id to its code and name label.
     * @param roomId id of the room
     * @return code and name of the room, or the id when unknown
     */
    private String resolveRoomLabel(UUID roomId)
    {
        return roomService.findById(roomId)
                .map(room -> room.code() + " - " + room.name())
                .orElseGet(roomId::toString);
    }
}
