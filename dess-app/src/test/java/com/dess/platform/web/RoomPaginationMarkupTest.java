package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.dess.platform.web.view.RoomAvailabilityPanel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Room list pagination: the shared room availability component shows six
 * rooms per page with previous, next, page numbers, a page status and the
 * total count. The requested session detail, the reschedule form, the
 * creation wizard and the professor request all include that one
 * component, so they all paginate the same way.
 */
class RoomPaginationMarkupTest
{
    private static final Path COMPONENT = Path.of(
            "src/main/webapp/WEB-INF/views/components/room-availability.jspf");
    private static final Path SCRIPT = Path.of(
            "src/main/webapp/assets/js/room-pagination.js");

    @Test
    void theSharedComponentPaginatesSixRoomsPerPage() throws IOException
    {
        String component = read(COMPONENT);

        assertTrue(component.contains("data-room-list data-page-size=\"6\""),
                "six rooms per page");
        assertTrue(component.contains("data-room-pagination"),
                "pagination nav is in the shared component");
        assertTrue(component.contains("common.pagination.previous"),
                "previous button label comes from the bundle");
        assertTrue(component.contains("common.pagination.next"),
                "next button label comes from the bundle");
        assertTrue(component.contains("roomAvailability.pageOf"),
                "page x of y status");
        assertTrue(component.contains("data-room-pages"),
                "numbered page buttons have a home");
        assertTrue(component.contains("availabilityPanel.roomCount"),
                "total room counter");
        assertTrue(component.contains("roomAvailability.total"),
                "total label comes from the bundle");
    }

    @Test
    void paginationButtonsNeverSubmitTheForm() throws IOException
    {
        String component = read(COMPONENT);
        String script = read(SCRIPT);

        assertTrue(component.contains("type=\"button\" data-room-prev"),
                "previous is a plain button, not a submit");
        assertTrue(component.contains("type=\"button\" data-room-next"),
                "next is a plain button, not a submit");
        assertTrue(script.contains("button.type = 'button'"),
                "numbered buttons are plain buttons too");
        assertFalse(component.contains("name=\"action\" value=\"roomPage"),
                "paging must not post a form action");
    }

    @Test
    void serverRendersOnePageAndFetchLoadsTheRest() throws IOException
    {
        String component = read(COMPONENT);
        String script = read(SCRIPT);

        assertTrue(component.contains("data-room-pagination hidden"),
                "nav stays hidden until the script shows it");
        assertTrue(component.contains("/api/search/rooms-available"),
                "the component points at the server paginated endpoint");
        assertTrue(component.contains("availabilityPanel.pageCount"),
                "server page count is rendered");
        assertTrue(script.contains("method: 'GET'"),
                "pages load with fetch GET, no step reload");
        assertTrue(script.contains("data-room-hidden-selection"),
                "selection survives leaving its page");
        assertTrue(script.contains("data-room-retry"),
                "a load error offers a retry");
        assertFalse(component.contains("availabilityCheckAction"),
                "no check button, rooms are already shown");
        assertFalse(component.contains("availabilityProposeAction"),
                "no propose button, proposals only when no room fits");
        assertTrue(component.contains("not availabilityPanel.anySelectable"),
                "proposals render only when no room fits");
    }

    @Test
    void theChosenRoomPageOpensFirst() throws IOException
    {
        String script = read(SCRIPT);

        assertTrue(script.contains("selectedRoomId"),
                "the chosen room is sent to the server page request");
        assertTrue(read(Path.of(
                        "src/main/java/com/dess/platform/web/"
                                + "RoomAvailabilityPresentation.java"))
                        .contains("page = index / size + 1"),
                "the server opens the page holding the chosen room");
        assertTrue(script.contains("selectedOtherPage")
                        || script.contains("data-selected-template"),
                "a chosen room on another page is named in words");
    }

    @Test
    void everyRoomListUsesTheSameComponent() throws IOException
    {
        List<String> pages = List.of(
                "src/main/webapp/WEB-INF/views/exam-sessions/requested-session-detail.jsp",
                "src/main/webapp/WEB-INF/views/exam-sessions/session-detail.jsp",
                "src/main/webapp/WEB-INF/views/schedule/index.jsp",
                "src/main/webapp/WEB-INF/views/professor/request.jsp");
        for (String page : pages)
        {
            assertTrue(read(Path.of(page)).contains(
                            "components/room-availability.jspf"),
                    page + " reuses the paginated room component");
        }
        assertTrue(read(Path.of(
                        "src/main/webapp/WEB-INF/views/components/head.jspf"))
                        .contains("assets/js/room-pagination.js"),
                "the script loads on every page using the component");
    }

    @Test
    void touchTargetsAndHiddenStatesAreStyled() throws IOException
    {
        String css = read(Path.of("src/main/webapp/assets/css/dess-exam.css"));

        assertTrue(css.contains(".dess-exam .room-pagination[hidden] { display: none; }"),
                "the flex nav still honours the hidden attribute");
        assertTrue(css.contains(".dess-exam .room-pagination-btn, .dess-exam .room-pagination-page "
                        + "{ min-height: var(--dess-touch-target); "
                        + "min-width: var(--dess-touch-target);"),
                "44px touch targets for every pagination control");
        assertTrue(css.contains(".dess-exam .room-choice-list > li[hidden]"),
                "rooms off the current page are not displayed");
    }

    @Test
    void thePanelCountsItsRoomsForTheTotal()
    {
        RoomAvailabilityPanel.RoomChoice room = new RoomAvailabilityPanel.RoomChoice(
                "id", "A1", "Salle A1", 40, "", "Libre", "free", "", 40,
                true, false, List.of(), List.of(), "0", "0", false, "", "");
        RoomAvailabilityPanel panel = new RoomAvailabilityPanel(true, false, 0,
                "", "", List.of(room, room), List.of(), false);

        assertEquals(2, panel.getRoomCount());
        assertEquals(0, RoomAvailabilityPanel.waiting(false, 0).getRoomCount());
    }

    private static String read(Path path) throws IOException
    {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
