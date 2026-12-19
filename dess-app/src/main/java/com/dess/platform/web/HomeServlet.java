package com.dess.platform.web;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramService;
import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.InstitutionInfo;
import com.dess.institution.application.InstitutionService;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.BookingRow;
import com.dess.platform.web.view.DashboardView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.security.application.UserManagementService;
import com.dess.security.domain.RoleCatalog;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Overview page.
 *
 * <p>The numbers come from the module services, not from placeholder data. Each card
 * links to the list it summarises.</p>
 */
@WebServlet({"/app", "/app/"})
public class HomeServlet extends HttpServlet
{
    @Inject
    private PeopleService peopleService;

    @Inject
    private CourseService courseService;

    @Inject
    private PeriodService periodService;

    @Inject
    private ProgramService programService;

    @Inject
    private RoomService roomService;

    @Inject
    private BookingService bookingService;

    @Inject
    private UserManagementService userManagementService;

    @Inject
    private InstitutionService institutionService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Web.exposeFlash(request);

        var user = Web.currentUser(request);

        // Professors have their own exam space, limited to the sessions
        // they invigilate. The administrative overview is never rendered
        // for a professor without the administrator role.
        if (Web.isProfessorOnly(user))
        {
            Web.redirect(request, response, "/app/professor");
            return;
        }

        // Students have their own space. The administrative overview and its
        // figures are never rendered for them.
        if (Web.isStudentOnly(user))
        {
            Web.redirect(request, response, "/app/student");
            return;
        }

        // First run: an administrator who has not finished the institution setup
        // lands there instead of an empty overview.
        if (user != null && user.isPermitted(RoleCatalog.INSTITUTION_WRITE)
                && institutionService.getStatus() != ConfigurationStatus.READY)
        {
            Web.redirect(request, response, "/app/institution/setup");
            return;
        }

        var allBookings = bookingService.findAll();
        Map<UUID, String> roomCodes = roomService.findAll().stream()
                .collect(Collectors.toMap(room -> room.id(), room -> room.code()));
        List<BookingRow> upcoming = BookingPresentation
                .upcoming(allBookings, OffsetDateTime.now(ZoneOffset.UTC), 6)
                .stream()
                .map(booking -> new BookingRow(
                        BookingPresentation.ownerLabel(booking.ownerType()),
                        BookingPresentation.resources(
                                bookingService.findSlotsByBookingId(booking.id()), roomCodes),
                        Web.moment(booking.startsAt()),
                        Web.moment(booking.endsAt()),
                        booking.status() == BookingStatus.ACTIVE))
                .toList();

        DashboardView view = new DashboardView(
                user != null && user.isAdmin(),
                peopleService.listStudents().size(),
                courseService.list().size(),
                periodService.listAll().size(),
                programService.listAll().size(),
                roomService.findAll().size(),
                allBookings.size(),
                userManagementService.findAll().size(),
                upcoming,
                institutionIdentity());

        Views.render(request, response, view);
    }

    /**
     * Reads the stored institution identity for the overview banner.
     *
     * <p>The overview must still render when the configuration is missing or
     * degraded, so a failed read hides the banner instead of the page.</p>
     *
     * @return identity, or {@code null} when no configuration is loaded
     */
    private DashboardView.Identity institutionIdentity()
    {
        if (institutionService.getStatus() != ConfigurationStatus.READY)
        {
            return null;
        }

        try
        {
            InstitutionInfo info = institutionService.getInfo();
            return new DashboardView.Identity(info.name(), info.code(), info.description());
        }
        catch (RuntimeException exception)
        {
            return null;
        }
    }
}
