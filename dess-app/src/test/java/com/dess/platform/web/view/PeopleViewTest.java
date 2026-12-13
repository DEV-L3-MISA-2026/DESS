package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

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
