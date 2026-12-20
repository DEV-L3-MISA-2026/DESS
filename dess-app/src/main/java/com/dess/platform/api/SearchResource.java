package com.dess.platform.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.CacheControl;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.domain.Assessment;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.platform.web.CatalogLabels;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.ApiError;
import com.dess.shared.i18n.Messages;

/**
 * @brief Suggestion lists for the reusable search-select form element.
 *
 * <p>A search-select shows nothing until the user types: the page never
 * preloads the catalogue. Each keystroke queries one scope here and the
 * element shows at most {@value #MAX_LIMIT} rows. Every scope is read-only
 * and requires a read permission; suggestions carry no operational data
 * beyond the id and the display label.</p>
 */
@Path("/search")
@Tag(name = "Search", description = "Suggestions de saisie pour les listes de sélection")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class SearchResource
{
    /** Default row count, small enough for a dropdown. */
    static final int DEFAULT_LIMIT = 20;

    /** Upper bound that keeps one response small and predictable. */
    static final int MAX_LIMIT = 50;

    @Inject
    private CourseService courseService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;
    @Inject
    private CourseOfferingService courseOfferingService;

    @Inject
    private PeriodService periodService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private AssessmentHierarchyService hierarchyService;

    @Inject
    private HierarchyService unitHierarchyService;

    @Inject
    private com.dess.scheduling.application.BookingService bookingService;

    @Context
    private HttpServletRequest httpRequest;

    /** No-arg constructor required by CDI and JAX-RS. */
    public SearchResource()
    {
    }

    /** Constructor for unit tests without a container. */
    SearchResource(CourseService courseService, AssessmentService assessmentService,
                   RoomService roomService, HttpServletRequest httpRequest)
    {
        this(courseService, assessmentService, roomService, null, httpRequest);
    }

    /** Constructor for unit tests that also search students. */
    SearchResource(CourseService courseService, AssessmentService assessmentService,
                   RoomService roomService, PeopleService peopleService,
                   HttpServletRequest httpRequest)
    {
        this.courseService = courseService;
        this.assessmentService = assessmentService;
        this.roomService = roomService;
        this.peopleService = peopleService;
        this.httpRequest = httpRequest;
    }

    /** Constructor for unit tests of the offering search. */
    SearchResource(CourseService courseService, CourseOfferingService courseOfferingService,
                   PeriodService periodService, StudentGroupService studentGroupService,
                   HttpServletRequest httpRequest)
    {
        this.courseService = courseService;
        this.courseOfferingService = courseOfferingService;
        this.periodService = periodService;
        this.studentGroupService = studentGroupService;
        this.httpRequest = httpRequest;
    }

    /** One selectable suggestion: the posted id and its display label. */
    @Schema(description = "Une suggestion sélectionnable : identifiant posté et libellé affiché")
    public record Suggestion(
            @Schema(description = "Identifiant posté par le formulaire", example = "00000000-0000-4000-8000-00000000e001")
            String id,
            @Schema(description = "Libellé affiché dans la liste", example = "CS101 - Algorithms")
            String label)
    {
    }

    /** Result of a suggestion search, before JAX-RS wrapping. */
    record SearchOutcome(int status, List<Suggestion> suggestions, ApiError error)
    {
    }

    /**
     * @param query typed text, matched against the code and the title
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @return up to {@code limit} courses, empty when nothing was typed
     */
    @GET
    @Path("/courses")
    @Operation(
        summary = "Suggest courses",
        description = "Returns the courses whose code or title contains the typed text. "
                + "An empty query returns no row so the page never preloads the catalogue."
    )
    @APIResponse(
        responseCode = "200",
        description = "Matching courses, at most the requested limit",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "401",
        description = "No signed-in user",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "403",
        description = "The account may neither read academic data nor assessments",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    public Response courses(@QueryParam("q") @DefaultValue("") String query,
                            @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchCourses(query, limit, currentUser()));
    }

    /** Courses that may carry an exam: only hierarchy-linked courses. */
    @GET
    @Path("/assessment-courses")
    public Response assessmentCourses(
            @QueryParam("q") @DefaultValue("") String query,
            @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchAssessmentCourses(query, limit, currentUser()));
    }

    /** One room tile of the server-paginated availability page. */
    public record RoomTile(String id, String code, String name, int capacity,
                           String layoutLabel, String stateLabel,
                           String stateClass, String reason,
                           int remainingPlaces, boolean selectable,
                           boolean selected, String unitLabel,
                           String placesLabel, java.util.List<String> dayList,
                           java.util.List<String> timeline,
                           String requestedLeft, String requestedWidth,
                           boolean requestedInWindow)
    {
    }

    /** One alternative slot, only when no room fits. */
    public record RoomProposal(String value, String dateLabel,
                               String timeLabel, String roomLabel,
                               String placesLabel, String reason,
                               boolean blocked, String blockedLabel)
    {
    }

    /** Server page of available rooms: total, page and page count. */
    public record RoomPage(int total, int page, int pageCount, int size,
                           boolean anySelectable,
                           java.util.List<RoomTile> rooms,
                           java.util.List<RoomProposal> proposals)
    {
    }

    /**
     * Available rooms, filtered and paginated on the server. The page
     * fetches this with GET when the search, a filter, the page or the
     * date and times change, without reloading the wizard step.
     */
    @GET
    @Path("/rooms-available")
    public Response roomsAvailable(
            @QueryParam("startsAt") @DefaultValue("") String startsAt,
            @QueryParam("endsAt") @DefaultValue("") String endsAt,
            @QueryParam("candidateCount") @DefaultValue("0") int candidateCount,
            @QueryParam("assessmentId") @DefaultValue("") String assessmentId,
            @QueryParam("q") @DefaultValue("") String query,
            @QueryParam("status") @DefaultValue("all") String status,
            @QueryParam("capacity") @DefaultValue("0") int capacity,
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("size") @DefaultValue("6") int size,
            @QueryParam("selectedRoomId") @DefaultValue("") String selectedRoomId,
            @QueryParam("onlyHierarchy") @DefaultValue("false") boolean onlyHierarchy,
            @QueryParam("excludingSessionId") @DefaultValue("") String excluding)
    {
        SessionUser user = currentUser();
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.SCHEDULING_READ, RoleCatalog.ASSESSMENT_READ);
        if (rejected != null)
        {
            return Response.status(rejected.status())
                    .entity(rejected.error()).build();
        }
        try
        {
            java.time.OffsetDateTime starts =
                    com.dess.platform.web.Web.parseLocal(startsAt);
            java.time.OffsetDateTime ends =
                    com.dess.platform.web.Web.parseLocal(endsAt);
            if (!starts.isBefore(ends))
            {
                return Response.status(400).entity(new ApiError(
                        "INVALID_RANGE", "endsAt must be after startsAt"))
                        .build();
            }
            Assessment assessment = null;
            if (!assessmentId.isBlank() && assessmentService != null)
            {
                assessment = assessmentService.list().stream()
                        .filter(item -> item.id().toString().equals(assessmentId))
                        .findFirst().orElse(null);
            }
            java.util.List<AssessmentHierarchyService.Path> paths =
                    assessment == null || hierarchyService == null
                            ? java.util.List.of()
                            : hierarchyService.pathsForAssessment(assessment);
            var scope = com.dess.platform.web.RoomHierarchyFilter.visible(
                    roomService.findAll(), paths, unitHierarchyService,
                    user.getScopeUnitId(), onlyHierarchy,
                    selectedRoomId.isBlank() ? null : selectedRoomId);
            java.util.UUID excludingId = excluding.isBlank() ? null
                    : java.util.UUID.fromString(excluding);
            var panel = com.dess.platform.web.RoomAvailabilityPresentation.panel(
                    bookingService, scope.rooms(), starts, ends,
                    candidateCount, excludingId,
                    selectedRoomId.isBlank() ? null : selectedRoomId,
                    java.util.List.of(), id -> "", false,
                    com.dess.platform.web.RoomHierarchyFilter.unitLabels(
                            scope.rooms(), unitHierarchyService),
                    scope.linkedRoomIds(),
                    new com.dess.platform.web.RoomAvailabilityPresentation
                            .PageRequest(query, status, capacity, page, size));
            java.util.List<RoomTile> tiles = panel.getRooms().stream()
                    .map(choice -> new RoomTile(choice.getRoomId(),
                            choice.getCode(), choice.getName(),
                            choice.getCapacity(), choice.getLayoutLabel(),
                            choice.getStateLabel(), choice.getStateClass(),
                            choice.getReason(), choice.getRemainingPlaces(),
                            choice.isSelectable(), choice.isSelected(),
                            choice.getUnitLabel(), choice.getPlacesLabel(),
                            choice.getDayList(),
                            choice.getTimeline().stream()
                                    .map(block -> block.getLeft() + ","
                                            + block.getWidth() + ","
                                            + block.getKindClass())
                                    .toList(),
                            choice.getRequestedLeft(),
                            choice.getRequestedWidth(),
                            choice.isRequestedInWindow()))
                    .toList();
            java.util.List<RoomProposal> proposals = panel.isAnySelectable()
                    ? java.util.List.of()
                    : panel.getProposals().stream()
                            .map(proposal -> new RoomProposal(
                                    proposal.getValue(),
                                    proposal.getDateLabel(),
                                    proposal.getTimeLabel(),
                                    proposal.getRoomLabel(),
                                    proposal.getPlacesLabel(),
                                    proposal.getReason(),
                                    proposal.isBlocked(),
                                    proposal.getBlockedLabel()))
                            .toList();
            return Response.ok(new RoomPage(panel.getRoomCount(),
                    panel.getPage(), panel.getPageCount(),
                    panel.getPageSize(), panel.isAnySelectable(), tiles,
                    proposals)).build();
        }
        catch (RuntimeException exception)
        {
            return Response.status(400).entity(new ApiError(
                    "INVALID_REQUEST", String.valueOf(exception.getMessage())))
                    .build();
        }
    }

    /**
     * @param query typed text, matched against the assessment title
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @return up to {@code limit} active assessments, empty when nothing was typed
     */
    @GET
    @Path("/assessments")
    @Operation(
        summary = "Suggest assessments",
        description = "Returns the active assessments whose title contains the typed text. "
                + "An empty query returns no row so the page never preloads the catalogue."
    )
    @APIResponse(
        responseCode = "200",
        description = "Matching assessments, at most the requested limit",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "401",
        description = "No signed-in user",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "403",
        description = "The account may not read assessments",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    public Response assessments(@QueryParam("q") @DefaultValue("") String query,
                                @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchAssessments(query, limit, currentUser()));
    }

    /**
     * @param query typed text, matched against the code and the name
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @return up to {@code limit} rooms, empty when nothing was typed
     */
    @GET
    @Path("/rooms")
    @Operation(
        summary = "Suggest rooms",
        description = "Returns the rooms whose code or name contains the typed text. "
                + "An empty query returns no row so the page never preloads the catalogue."
    )
    @APIResponse(
        responseCode = "200",
        description = "Matching rooms, at most the requested limit",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "401",
        description = "No signed-in user",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "403",
        description = "The account may neither read scheduling data nor assessments",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    public Response rooms(@QueryParam("q") @DefaultValue("") String query,
                          @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchRooms(query, limit, currentUser()));
    }

    /**
     * @param query typed text, matched against the name and the registration number
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @return up to {@code limit} active students, empty when nothing was typed
     */
    /**
     * @param query typed text, matched against the group code and name
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @return up to {@code limit} active class groups, empty when nothing
     *         was typed, so filter pages never preload every group
     */
    /**
     * @param query typed text, matched against the unit name and code
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @return up to {@code limit} institution units, empty when nothing
     *         was typed, so room forms never preload the whole tree
     */
    @GET
    @Path("/units")
    @Operation(
        summary = "Suggest institution units",
        description = "Returns the units whose name or code contains the typed "
                + "text, with their parent name. An empty query returns no row."
    )
    @APIResponse(
        responseCode = "200",
        description = "Matching units, at most the requested limit",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "401",
        description = "No signed-in user",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "403",
        description = "The account may neither read scheduling nor assessments",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    public Response units(@QueryParam("q") @DefaultValue("") String query,
                          @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchUnits(query, limit, currentUser()));
    }

    @GET
    @Path("/groups")
    @Operation(
        summary = "Suggest class groups",
        description = "Returns the active class groups whose code or name contains "
                + "the typed text. An empty query returns no row."
    )
    @APIResponse(
        responseCode = "200",
        description = "Matching class groups, at most the requested limit",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "401",
        description = "No signed-in user",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "403",
        description = "The account may neither read assessments nor academic data",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    public Response groups(@QueryParam("q") @DefaultValue("") String query,
                           @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchGroups(query, limit, currentUser()));
    }

    @GET
    @Path("/teaching-units")
    @Operation(summary = "Suggest teaching units, UE")
    public Response teachingUnits(@QueryParam("q") @DefaultValue("") String query,
                                  @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchTeachingUnits(query, limit, currentUser()));
    }

    @GET
    @Path("/students")
    @Operation(
        summary = "Suggest students",
        description = "Returns the active students whose name or registration number contains "
                + "the typed text. An empty query returns no row so the page never preloads "
                + "the list of students."
    )
    @APIResponse(
        responseCode = "200",
        description = "Matching students, at most the requested limit",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "401",
        description = "No signed-in user",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "403",
        description = "The account may neither read people nor manage academic data",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    public Response students(@QueryParam("q") @DefaultValue("") String query,
                             @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchStudents(query, limit, currentUser()));
    }

    /**
     * Runs the course search without touching JAX-RS, so unit tests cover
     * the matching, the limit and the permission rules.
     *
     * @param query typed text, matched against the code and the title
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @param user signed-in user, or {@code null} without a session
     * @return the status, the matches and the error when rejected
     */
    SearchOutcome searchCourses(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.ACADEMIC_READ, RoleCatalog.ASSESSMENT_READ);

        if (rejected != null)
        {
            return rejected;
        }

        String text = needle(query);

        if (text == null)
        {
            return ok();
        }

        int capped = cap(limit);
        List<Suggestion> matches = courseService.list().stream()
                .filter(course -> contains(course.code(), text)
                        || contains(course.title(), text))
                .sorted(Comparator.comparing(Course::code, String.CASE_INSENSITIVE_ORDER))
                .limit(capped)
                .map(course -> new Suggestion(course.id().toString(), courseLabel(course)))
                .toList();

        return ok(matches);
    }

    SearchOutcome searchAssessmentCourses(String query, int limit,
                                          SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.ASSESSMENT_READ, RoleCatalog.ACADEMIC_READ);
        if (rejected != null)
        {
            return rejected;
        }
        String text = needle(query);
        if (text == null || hierarchyService == null)
        {
            return ok();
        }
        List<Suggestion> matches = new ArrayList<>();
        for (Course course : courseService.list())
        {
            List<AssessmentHierarchyService.Path> paths =
                    hierarchyService.pathsForCourse(course.id(), null);
            if (paths.isEmpty())
            {
                continue;
            }
            String label = courseLabel(course) + " - " + paths.get(0).label();
            if (contains(course.code(), text) || contains(course.title(), text)
                    || contains(label, text))
            {
                matches.add(new Suggestion(course.id().toString(), label));
            }
        }
        return ok(matches.stream()
                .sorted(Comparator.comparing(Suggestion::label,
                        String.CASE_INSENSITIVE_ORDER))
                .limit(cap(limit)).toList());
    }

    /**
     * Runs the assessment search without touching JAX-RS, so unit tests
     * cover the matching, the limit and the permission rules.
     *
     * @param query typed text, matched against the assessment title
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @param user signed-in user, or {@code null} without a session
     * @return the status, the matches and the error when rejected
     */
    SearchOutcome searchAssessments(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user, RoleCatalog.ASSESSMENT_READ);

        if (rejected != null)
        {
            return rejected;
        }

        String text = needle(query);

        if (text == null)
        {
            return ok();
        }

        int capped = cap(limit);
        List<Suggestion> matches = assessmentService.list().stream()
                .filter(Assessment::active)
                .filter(assessment -> contains(assessment.title(), text))
                .limit(capped)
                .map(assessment -> new Suggestion(assessment.id().toString(),
                        assessment.title() + " (" + assessment.durationMinutes() + " min)"))
                .toList();

        return ok(matches);
    }

    /**
     * @param query typed words, each matched against the course title, the class names
     *              or the period
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @return up to {@code limit} course offerings, empty when nothing was typed
     */
    @GET
    @Path("/offerings")
    @Operation(
        summary = "Suggest course offerings",
        description = "Returns the course offerings whose course title, class names or period "
                + "contain every typed word. An empty query returns no row."
    )
    @APIResponse(
        responseCode = "200",
        description = "Matching offerings, at most the requested limit",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "401",
        description = "No signed-in user",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "403",
        description = "The account may read neither scheduling nor academic data",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    public Response offerings(@QueryParam("q") @DefaultValue("") String query,
                              @QueryParam("limit") @DefaultValue("20") int limit)
    {
        return answer(searchOfferings(query, limit, currentUser()));
    }

    /**
     * Runs the offering search without touching JAX-RS.
     *
     * @param query typed words; every word must appear in the label
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @param user signed-in user, or {@code null} without a session
     * @return the status, the matches and the error when rejected
     */
    SearchOutcome searchOfferings(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.SCHEDULING_READ, RoleCatalog.ACADEMIC_READ);

        if (rejected != null)
        {
            return rejected;
        }

        String text = needle(query);

        if (text == null)
        {
            return ok();
        }

        List<String> words = Arrays.stream(text.split("\\s+")).filter(word -> !word.isBlank()).toList();
        Map<Long, String> periodLabels = CatalogLabels.periodLabels(periodService.listAll());
        List<Suggestion> all = new ArrayList<>();
        for (Long periodId : periodLabels.keySet())
        {
            for (CourseOffering offering : courseOfferingService.findByPeriod(periodId))
            {
                String label = offeringLabel(offering, periodLabels);
                if (label != null && words.stream().allMatch(word -> contains(label, word)))
                {
                    all.add(new Suggestion(offering.id().toString(), label));
                }
            }
        }

        return ok(all.stream()
                .sorted(Comparator.comparing(Suggestion::label, String.CASE_INSENSITIVE_ORDER))
                .limit(cap(limit))
                .toList());
    }

    /** @return the offering label, or null when its course no longer exists */
    private String offeringLabel(CourseOffering offering, Map<Long, String> periodLabels)
    {
        Course course;
        try
        {
            course = courseService.get(offering.courseId());
        }
        catch (RuntimeException missing)
        {
            return null;
        }
        if (course == null)
        {
            return null;
        }
        List<String> groupNames = offering.groupIds().stream()
                .map(studentGroupService::findById)
                .flatMap(Optional::stream)
                .map(StudentGroup::name)
                .toList();
        return CatalogLabels.offering(course.title(), groupNames,
                periodLabels.get(offering.academicPeriodId()));
    }

    /**
     * Runs the room search without touching JAX-RS, so unit tests cover the
     * matching, the limit and the permission rules.
     *
     * @param query typed text, matched against the code and the name
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @param user signed-in user, or {@code null} without a session
     * @return the status, the matches and the error when rejected
     */
    SearchOutcome searchRooms(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.SCHEDULING_READ, RoleCatalog.ASSESSMENT_READ);

        if (rejected != null)
        {
            return rejected;
        }

        String text = needle(query);

        if (text == null)
        {
            return ok();
        }

        int capped = cap(limit);
        // An inactive room cannot be booked, so it is never suggested.
        List<Suggestion> matches = roomService.findAll().stream()
                .filter(Room::active)
                .filter(room -> contains(room.code(), text)
                        || contains(room.name(), text))
                .sorted(Comparator.comparing(Room::code, String.CASE_INSENSITIVE_ORDER))
                .limit(capped)
                .map(room -> new Suggestion(room.id().toString(),
                        room.code() + " - " + room.name() + " (" + room.capacity() + ")"))
                .toList();

        return ok(matches);
    }

    /**
     * Runs the student search without touching JAX-RS, so unit tests cover the
     * matching, the limit and the permission rules.
     *
     * <p>Student names are personal data: a student account, which can read
     * academic data, must not list the other students. The scope therefore needs
     * {@code people:read}, or {@code academic:write} for the staff who enroll
     * students in groups.</p>
     *
     * @param query typed text, matched against the name and the registration number
     * @param limit wanted row count, clamped to {@value #MAX_LIMIT}
     * @param user signed-in user, or {@code null} without a session
     * @return the status, the matches and the error when rejected
     */
    SearchOutcome searchUnits(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.SCHEDULING_READ, RoleCatalog.ASSESSMENT_READ,
                RoleCatalog.ACADEMIC_READ);

        if (rejected != null)
        {
            return rejected;
        }

        String text = needle(query);

        if (text == null || unitHierarchyService == null)
        {
            return ok();
        }

        List<OrganizationalUnit> units = new ArrayList<>();
        try
        {
            for (OrganizationalUnit rootUnit : unitHierarchyService.getRoots())
            {
                units.addAll(unitHierarchyService.getSubtree(rootUnit.id()));
            }
        }
        catch (RuntimeException exception)
        {
            return ok();
        }

        int capped = cap(limit);
        List<Suggestion> matches = units.stream()
                .filter(unit -> contains(unit.name(), text)
                        || contains(unit.code(), text))
                .sorted(Comparator.comparing(OrganizationalUnit::name,
                        String.CASE_INSENSITIVE_ORDER))
                .limit(capped)
                .map(unit -> new Suggestion(unit.id(), unitLabel(unit)))
                .toList();

        return ok(matches);
    }

    private String unitLabel(OrganizationalUnit unit)
    {
        if (unit.parentId() == null)
        {
            return unit.name();
        }
        return unitHierarchyService.getById(unit.parentId())
                .map(parent -> parent.name() + " / " + unit.name())
                .orElse(unit.name());
    }

    SearchOutcome searchGroups(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.ASSESSMENT_READ, RoleCatalog.ACADEMIC_READ);

        if (rejected != null)
        {
            return rejected;
        }

        String text = needle(query);

        if (text == null || studentGroupService == null)
        {
            return ok();
        }

        int capped = cap(limit);
        List<Suggestion> matches = studentGroupService.listAll().stream()
                .filter(StudentGroup::active)
                .filter(group -> contains(group.code(), text)
                        || contains(group.name(), text))
                .sorted(Comparator.comparing(StudentGroup::name,
                        String.CASE_INSENSITIVE_ORDER))
                .limit(capped)
                .map(group -> new Suggestion(group.id().toString(),
                        group.name()))
                .toList();

        return ok(matches);
    }

    SearchOutcome searchTeachingUnits(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.ASSESSMENT_READ, RoleCatalog.ACADEMIC_READ);
        if (rejected != null)
        {
            return rejected;
        }
        String text = needle(query);
        if (text == null || courseService == null)
        {
            return ok();
        }
        int capped = cap(limit);
        return ok(courseService.listTeachingUnits().stream()
                .filter(unit -> unit.active())
                .filter(unit -> contains(unit.code(), text)
                        || contains(unit.title(), text))
                .sorted(Comparator.comparing(
                        com.dess.academic.domain.TeachingUnit::code))
                .limit(capped)
                .map(unit -> new Suggestion(unit.id().toString(),
                        unit.label()))
                .toList());
    }

    SearchOutcome searchStudents(String query, int limit, SessionUser user)
    {
        SearchOutcome rejected = rejectUnless(user,
                RoleCatalog.PEOPLE_READ, RoleCatalog.ACADEMIC_WRITE);

        if (rejected != null)
        {
            return rejected;
        }

        String text = needle(query);

        if (text == null)
        {
            return ok();
        }

        int capped = cap(limit);
        List<Suggestion> matches = peopleService.listStudents().stream()
                .map(this::studentSuggestion)
                .flatMap(Optional::stream)
                .filter(suggestion -> containsEveryWord(suggestion.label(), text))
                .sorted(Comparator.comparing(Suggestion::label, String.CASE_INSENSITIVE_ORDER))
                .limit(capped)
                .toList();

        return ok(matches);
    }

    /**
     * @param profile one student profile
     * @return the suggestion "Last First — registration number", or empty when the
     *         person behind the profile is missing or inactive
     */
    private Optional<Suggestion> studentSuggestion(StudentProfile profile)
    {
        return peopleService.findById(profile.personId())
                .filter(Person::active)
                .map(person -> new Suggestion(String.valueOf(person.id()),
                        person.lastName() + " " + person.firstName()
                                + " — " + profile.registrationNumber()));
    }

    /**
     * @param user signed-in user, or {@code null} without a session
     * @param permissions accepted read permissions, at least one
     * @return the rejection outcome, or {@code null} when allowed
     */
    private static SearchOutcome rejectUnless(SessionUser user, String... permissions)
    {
        if (user == null)
        {
            return new SearchOutcome(Response.Status.UNAUTHORIZED.getStatusCode(),
                    List.of(), new ApiError("UNAUTHORIZED",
                            Messages.get("login.required")));
        }

        for (String permission : permissions)
        {
            if (user.isPermitted(permission))
            {
                return null;
            }
        }

        return new SearchOutcome(Response.Status.FORBIDDEN.getStatusCode(),
                List.of(), new ApiError("FORBIDDEN",
                        Messages.get("error.forbiddenAction")));
    }

    /**
     * @param query raw typed text
     * @return the trimmed needle, or {@code null} when nothing was typed
     */
    private static String needle(String query)
    {
        String text = query == null ? "" : query.trim();

        return text.isEmpty() ? null : text;
    }

    private static int cap(int limit)
    {
        return Math.min(Math.max(limit, 1), MAX_LIMIT);
    }

    private static boolean contains(String value, String needle)
    {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    /**
     * People type a name in either order ("Ada Lovelace" or "Lovelace Ada"), so
     * each typed word is matched on its own.
     */
    private static boolean containsEveryWord(String value, String needle)
    {
        for (String word : needle.split("\\s+"))
        {
            if (!contains(value, word))
            {
                return false;
            }
        }

        return true;
    }

    private static SearchOutcome ok()
    {
        return new SearchOutcome(Response.Status.OK.getStatusCode(), List.of(), null);
    }

    private static SearchOutcome ok(List<Suggestion> matches)
    {
        return new SearchOutcome(Response.Status.OK.getStatusCode(), matches, null);
    }

    private static Response answer(SearchOutcome outcome)
    {
        if (outcome.status() != Response.Status.OK.getStatusCode())
        {
            return Response.status(outcome.status()).entity(outcome.error()).build();
        }

        CacheControl noStore = new CacheControl();
        noStore.setNoStore(true);

        return Response.ok(outcome.suggestions()).cacheControl(noStore).build();
    }

    private static String courseLabel(Course course)
    {
        // The course code is generated by the server, so people see the title only.
        return course.active() ? course.title()
                : course.title() + Messages.get("academic.inactiveSuffix");
    }

    private SessionUser currentUser()
    {
        if (httpRequest == null)
        {
            return null;
        }

        HttpSession session = httpRequest.getSession(false);

        return session == null
                ? null
                : (SessionUser) session.getAttribute(SessionUser.SESSION_ATTRIBUTE);
    }
}
