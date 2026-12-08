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
    void exposesOfferingAndAssignedTeachers()
    {
        UUID offeringId = UUID.randomUUID();
        TeacherAssignmentRow teacher = new TeacherAssignmentRow(
                7L, "Jane Doe", "jane@example.edu", "Associate Professor",
                Instant.now().toString());

        CourseOfferingDetailView view = new CourseOfferingDetailView(
                offeringId, "CS101", "Introduction to Computer Science", 5L,
                List.of("G1", "G2"), List.of(teacher), List.of(), true,
                Map.of(), Map.of(), Map.of(), Map.of());

        assertEquals(offeringId, view.getOfferingId());
        assertEquals("CS101", view.getCourseCode());
        assertEquals("Introduction to Computer Science", view.getCourseTitle());
        assertEquals(5L, view.getAcademicPeriodId());
        assertEquals(List.of("G1", "G2"), view.getGroupIds());
        assertEquals(List.of(teacher), view.getTeachers());
        assertEquals(1, view.getTeachers().size());
        assertEquals("1 teacher.", view.getTeacherCountLabel());
        assertTrue(view.isCanWrite());
    }

    @Test
    void emptyTeachersShowsEmptyState()
    {
        UUID offeringId = UUID.randomUUID();

        CourseOfferingDetailView view = new CourseOfferingDetailView(
                offeringId, "CS101", "Introduction to Computer Science", 5L,
                List.of(), List.of(), List.of(), true,
                Map.of(), Map.of(), Map.of(), Map.of());

        assertTrue(view.getTeachers().isEmpty());
        assertEquals("0 teachers.", view.getTeacherCountLabel());
        assertEquals("No teacher assigned yet.", view.getTeachersEmpty().getTitle());
    }
}
