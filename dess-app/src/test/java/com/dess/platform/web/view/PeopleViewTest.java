package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeopleViewTest
{
    @Test
    void countLabelUsesTheSingularForOneStudent()
    {
        PeopleView view = new PeopleView(
                List.of(new PersonRow("Ada Lovelace", "ada@example.test", "S-1", true)),
                "", false, Map.of(), Map.of());

        assertEquals("1 record shown.", view.getCountLabel());
    }

    @Test
    void aWritablePageOffersTheCreateAction()
    {
        PeopleView view = new PeopleView(List.of(), "", true, Map.of(), Map.of());

        assertEquals("Add student", view.getChrome().headerActionLabel());
        assertEquals("#create-student", view.getChrome().headerActionHref());
        assertTrue(view.getChrome().writable());
    }

    @Test
    void aReadOnlyPageHasNoHeaderAction()
    {
        PeopleView view = new PeopleView(List.of(), "", false, Map.of(), Map.of());

        assertEquals("", view.getChrome().headerActionLabel());
        assertEquals("", view.getChrome().headerActionHref());
    }

    @Test
    void anEmptyWritableDirectoryLinksToTheCreateForm()
    {
        PeopleView view = new PeopleView(List.of(), "", true, Map.of(), Map.of());

        assertEquals("Add student", view.getStudentsEmpty().getActionLabel());
        assertEquals("/app/people#create-student", view.getStudentsEmpty().getActionHref());
    }

    @Test
    void aSearchWithNoMatchDoesNotOfferTheCreateAction()
    {
        PeopleView view = new PeopleView(List.of(), "zzz", true, Map.of(), Map.of());

        assertEquals("", view.getStudentsEmpty().getActionLabel());
        assertEquals("Try a shorter search or clear the filter.",
                view.getStudentsEmpty().getMessage());
    }

    @Test
    void paginationLinksKeepTheSearchAndSection()
    {
        List<PersonRow> rows = IntStream.range(0, 25)
                .mapToObj(index -> new PersonRow("Student " + index,
                        "s" + index + "@example.test", "S-" + index, true))
                .toList();
        PeopleView view = new PeopleView(rows, List.of(), "ada lovelace", "students", true,
                false, Map.of(), Map.of(), Map.of(), List.of(), 2, 25, 26);

        assertEquals(2, view.getPageNumber());
        assertEquals(2, view.getTotalPages());
        assertEquals("Page 2 of 2", view.getPageLabel());
        assertTrue(view.isHasPrevious());
        assertEquals(false, view.isHasNext());
        assertEquals("/app/people?section=students&q=ada+lovelace&includeInactive=true&p=1",
                view.getPreviousUrl());
        assertEquals("26 records shown.", view.getCountLabel());
        assertTrue(view.isShowPagination());
    }

    @Test
    void aPageAfterTheEndOffersTheFirstPage()
    {
        PeopleView view = new PeopleView(List.of(), List.of(), "", "students", false,
                false, Map.of(), Map.of(), Map.of(), List.of(), 3, 25, 26);

        assertTrue(view.isBeyondEnd());
        assertTrue(view.isShowPagination());
        assertEquals("No records on this page.", view.getPageEmpty().getTitle());
        assertEquals("Back to the first page", view.getPageEmpty().getActionLabel());
        assertEquals("/app/people?section=students&p=1",
                view.getPageEmpty().getActionHref());
    }

    @Test
    void classGroupsAndEnrollmentOptionsAreExposed()
    {
        PeopleView view = new PeopleView(List.of(), List.of(), "", "students", false, true,
                Map.of(), Map.of(), Map.of(1L, "GL-L1-G1, GL-L1-G2"),
                List.of(Option.of("group-1", "GL-L1-G1 - Licence 1")));

        assertEquals("GL-L1-G1, GL-L1-G2", view.getStudentGroups().get(1L));
        assertEquals(1, view.getGroupOptions().size());
        assertEquals("GL-L1-G1 - Licence 1", view.getGroupOptions().get(0).getLabel());
    }
}
