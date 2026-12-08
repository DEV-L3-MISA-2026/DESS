package com.dess.platform.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class CourseOfferingDetailViewTest
{
    @Test
    void exposesOfferingAndAssignedGroupsAndTeachers()
    {
        UUID offeringId = UUID.randomUUID();
        GroupAssignmentRow group = new GroupAssignmentRow(
                UUID.randomUUID(), "G1", "Group 1", "unit-1");
        TeacherAssignmentRow teacher = new TeacherAssignmentRow(
                7L, "Jane Doe", "jane@example.edu", "Associate Professor",
                Instant.now().toString());

        CourseOfferingDetailView view = new CourseOfferingDetailView(
                offeringId, "CS101", "Introduction to Computer Science", 5L,
                List.of(group), List.of(teacher), List.of(), true,
                Map.of(), Map.of(), Map.of(), Map.of(),
                Map.of(), Map.of());

        assertEquals(offeringId, view.getOfferingId());
        assertEquals("CS101", view.getCourseCode());
        assertEquals("Introduction to Computer Science", view.getCourseTitle());
        assertEquals(5L, view.getAcademicPeriodId());
        assertEquals(1, view.getGroups().size());
        assertEquals(group.getGroupId(), view.getGroups().get(0).getGroupId());
        assertEquals("G1", view.getGroups().get(0).getCode());
        assertEquals("Group 1", view.getGroups().get(0).getName());
        assertEquals("unit-1", view.getGroups().get(0).getOwningUnitId());
        assertEquals(List.of(teacher), view.getTeachers());
        assertEquals(1, view.getTeachers().size());
        assertEquals("1 teacher.", view.getTeacherCountLabel());
        assertEquals("1 group.", view.getGroupCountLabel());
        assertTrue(view.isCanWrite());    }

    @Test
    void emptyGroupsShowsEmptyState()
    {
        UUID offeringId = UUID.randomUUID();

        CourseOfferingDetailView view = new CourseOfferingDetailView(
                offeringId, "CS101", "Introduction to Computer Science", 5L,
                List.of(), List.of(), List.of(), true,
                Map.of(), Map.of(), Map.of(), Map.of(),
                Map.of(), Map.of());

        assertTrue(view.getGroups().isEmpty());
        assertEquals("0 groups.", view.getGroupCountLabel());
        assertEquals("No group assigned yet.", view.getGroupsEmpty().getTitle());
    }
}
