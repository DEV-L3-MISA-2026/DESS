package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardViewTest
{
    private static final Path PAGE = Path.of("src/main/webapp/WEB-INF/views/dashboard/index.jsp");

    @Test
    void anAdministratorSeesTheAccountFigure()
    {
        DashboardView view = view(true);

        assertEquals(7, view.getStats().size());
        assertEquals("Accounts", view.getStats().get(6).getLabel());
    }

    @Test
    void aProfessorDoesNotSeeTheAccountFigure()
    {
        DashboardView view = view(false);

        assertEquals(6, view.getStats().size());
    }

    @Test
    void theBookingCountStaysAFigureOfTheOverview()
    {
        DashboardView view = view(false);

        assertEquals("Bookings", view.getStats().get(5).getLabel());
        assertEquals(6, view.getStats().get(5).getValue());
    }

    /**
     * SH-4: the overview no longer lists upcoming bookings nor quick actions.
     */
    @Test
    void theOverviewHasNoUpcomingBookingsNorQuickActionsPanel() throws IOException
    {
        String page = Files.readString(PAGE);

        assertTrue(page.contains("overview.currentData"), "the figures stay on the overview");
        assertFalse(page.contains("overview.upcomingBookings"), "upcoming bookings panel is back");
        assertFalse(page.contains("overview.quickActions"), "quick actions panel is back");
        assertFalse(page.contains("page.bookings"), "the page reads bookings again");
    }

    @Test
    void theDescriptionNoLongerPromisesBookings()
    {
        String description = view(false).getChrome().description();

        assertFalse(description.toLowerCase().contains("booking"), description);
    }

    private static DashboardView view(boolean admin)
    {
        return new DashboardView(admin, 1, 2, 3, 4, 5, 6, 7);
    }
}
