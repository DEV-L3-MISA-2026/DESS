package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.ArrayList;
import java.util.List;

/**
 * Overview page model: summary figures and the next active bookings.
 */
public final class DashboardView implements PageView
{
    private final PageChrome chrome;
    private final List<StatCard> stats;
    private final List<BookingRow> bookings;
    private final EmptyState bookingsEmpty;
    private final Identity institution;

    /**
     * Institution details available to the overview banner.
     *
     * <p>Only stored values are exposed. The banner hides the gold region when the
     * configuration has no code, so the page never shows placeholder identity.</p>
     */
    public static final class Identity
    {
        private final String name;
        private final String code;
        private final String description;

        /**
         * @param name        institution display name
         * @param code        institution business code, may be empty
         * @param description institution description, may be empty
         */
        public Identity(String name, String code, String description)
        {
            this.name = name == null ? "" : name;
            this.code = code == null ? "" : code;
            this.description = description == null ? "" : description;
        }

        public String getName()
        {
            return name;
        }

        public String getCode()
        {
            return code;
        }

        public String getDescription()
        {
            return description;
        }
    }

    /**
     * @param admin whether the signed-in account may see the account figure
     * @param studentCount number of students
     * @param courseCount number of courses
     * @param periodCount number of academic periods
     * @param programCount number of programs
     * @param roomCount number of rooms
     * @param bookingCount number of bookings
     * @param accountCount number of sign-in accounts
     * @param bookings next active bookings
     */
    public DashboardView(boolean admin, int studentCount, int courseCount, int periodCount,
                         int programCount, int roomCount, int bookingCount, int accountCount,
                         List<BookingRow> bookings)
    {
        this(admin, studentCount, courseCount, periodCount, programCount, roomCount,
                bookingCount, accountCount, bookings, null);
    }

    /**
     * @param admin whether the signed-in account may see the account figure
     * @param studentCount number of students
     * @param courseCount number of courses
     * @param periodCount number of academic periods
     * @param programCount number of programs
     * @param roomCount number of rooms
     * @param bookingCount number of bookings
     * @param accountCount number of sign-in accounts
     * @param bookings next active bookings
     * @param institution stored institution identity, or {@code null} when unavailable
     */
    public DashboardView(boolean admin, int studentCount, int courseCount, int periodCount,
                         int programCount, int roomCount, int bookingCount, int accountCount,
                         List<BookingRow> bookings, Identity institution)
    {
        this.chrome = PageChrome.builder(Messages.get("overview.title"),
                        Messages.get("overview.context"), "overview",
                        "/WEB-INF/views/dashboard/index.jsp")
                .description(Messages.get("overview.description"))
                .build();

        List<StatCard> cards = new ArrayList<>();
        cards.add(new StatCard(Messages.get("overview.students"), studentCount,
                Messages.get("overview.studentsNote"), "/app/people", "students"));
        cards.add(new StatCard(Messages.get("overview.courses"), courseCount,
                Messages.get("overview.coursesNote"), "/app/academic", "courses"));
        cards.add(new StatCard(Messages.get("overview.periods"), periodCount,
                Messages.get("overview.periodsNote"), "/app/academic", "periods"));
        cards.add(new StatCard(Messages.get("overview.programs"), programCount,
                Messages.get("overview.programsNote"), "/app/academic", "programs"));
        cards.add(new StatCard(Messages.get("overview.rooms"), roomCount,
                Messages.get("overview.roomsNote"), "/app/scheduling", "rooms"));
        cards.add(new StatCard(Messages.get("overview.bookings"), bookingCount,
                Messages.get("overview.bookingsNoteShort"), "/app/scheduling", "bookings"));

        if (admin)
        {
            cards.add(new StatCard(Messages.get("overview.accounts"), accountCount,
                    Messages.get("overview.accountsNote"), "/app/security", "accounts"));
        }

        this.stats = List.copyOf(cards);
        this.bookings = List.copyOf(bookings);
        this.bookingsEmpty = EmptyState.of(Messages.get("empty.bookings.title"),
                Messages.get("empty.bookings.message"));
        this.institution = institution;
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<StatCard> getStats()
    {
        return stats;
    }

    public List<BookingRow> getBookings()
    {
        return bookings;
    }

    public EmptyState getBookingsEmpty()
    {
        return bookingsEmpty;
    }

    /**
     * @return stored institution identity, or {@code null} when it is unavailable
     */
    public Identity getInstitution()
    {
        return institution;
    }
}
