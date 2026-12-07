package com.dess.academic.application.impl;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.AddCoursePrerequisiteCommand;
import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CoursePrerequisiteView;
import com.dess.academic.application.spi.CoursePrerequisiteRepository;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CoursePrerequisite;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.CoursePrerequisiteCycleException;
import com.dess.academic.exception.CoursePrerequisiteNotFoundException;
import com.dess.academic.exception.DuplicateCoursePrerequisiteException;
import com.dess.academic.infrastructure.CourseRepository;

/**
 * @brief Application service for the prerequisite graph.
 *
 * <p>Every link points from a course to a course it requires. Before an insert
 * the service walks the existing graph from the required course; if the walk
 * reaches the dependent course, the new link would close a cycle and is
 * refused. The check and the insert share one transaction.</p>
 *
 * <p>The graph is small, so loading every edge is simpler and safer than a
 * recursive SQL query. Concurrent callers can still race on two opposite
 * inserts; a database trigger would be needed to close that window, and the
 * project has no such trigger yet.</p>
 */
@ApplicationScoped
@Transactional
public class CoursePrerequisiteServiceImpl implements CoursePrerequisiteService
{
    private final CoursePrerequisiteRepository prerequisites;
    private final CourseRepository courses;

    @Inject
    public CoursePrerequisiteServiceImpl(CoursePrerequisiteRepository prerequisites,
                                         CourseRepository courses)
    {
        this.prerequisites = prerequisites;
        this.courses = courses;
    }

    @Override
    public CoursePrerequisiteView add(AddCoursePrerequisiteCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }

        Course course = requireCourse(command.courseId(), "course");
        Course required = requireCourse(command.requiredCourseId(), "prerequisite course");

        if (course.id().equals(required.id()))
        {
            throw new IllegalArgumentException("a course cannot be its own prerequisite");
        }
        if (prerequisites.find(course.id(), required.id()).isPresent())
        {
            throw new DuplicateCoursePrerequisiteException(course.id(), required.id());
        }

        List<UUID> path = findPath(required.id(), course.id(), prerequisites.findAll());
        if (path != null)
        {
            List<UUID> cycle = new ArrayList<>();
            cycle.add(course.id());
            cycle.addAll(path);
            throw new CoursePrerequisiteCycleException(codes(cycle));
        }

        CoursePrerequisite saved = prerequisites.save(CoursePrerequisite.create(
                course.id(), required.id(), command.minimumGrade()));
        return view(saved, required);
    }

    @Override
    public void remove(UUID courseId, UUID requiredCourseId)
    {
        Course course = requireCourse(courseId, "course");
        if (requiredCourseId == null)
        {
            throw new IllegalArgumentException("requiredCourseId is required");
        }

        CoursePrerequisite prerequisite = prerequisites.find(course.id(), requiredCourseId)
                .orElseThrow(() -> new CoursePrerequisiteNotFoundException(
                        course.id(), requiredCourseId));
        prerequisites.delete(prerequisite);
    }

    @Override
    public List<CoursePrerequisiteView> listForCourse(UUID courseId)
    {
        Course course = requireCourse(courseId, "course");

        return prerequisites.findByCourse(course.id()).stream()
                .map(prerequisite -> view(prerequisite,
                        requireCourse(prerequisite.requiredCourseId(), "prerequisite course")))
                .sorted(Comparator.comparing(CoursePrerequisiteView::requiredCourseCode))
                .toList();
    }

    private Course requireCourse(UUID id, String label)
    {
        if (id == null)
        {
            throw new IllegalArgumentException(label + " id is required");
        }
        return courses.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(label + " not found: " + id));
    }

    private CoursePrerequisiteView view(CoursePrerequisite prerequisite, Course required)
    {
        return new CoursePrerequisiteView(prerequisite.courseId(),
                prerequisite.requiredCourseId(), required.code(), required.title(),
                prerequisite.minimumGrade());
    }

    /**
     * @return the path from {@code start} to {@code goal}, both included, or
     *         null when no path exists
     */
    private static List<UUID> findPath(UUID start, UUID goal, List<CoursePrerequisite> edges)
    {
        if (start.equals(goal))
        {
            return List.of(start);
        }

        Map<UUID, List<UUID>> graph = new HashMap<>();
        for (CoursePrerequisite edge : edges)
        {
            graph.computeIfAbsent(edge.courseId(), ignored -> new ArrayList<>())
                    .add(edge.requiredCourseId());
        }

        Map<UUID, UUID> parent = new HashMap<>();
        Set<UUID> seen = new HashSet<>();
        Deque<UUID> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);

        while (!queue.isEmpty())
        {
            UUID current = queue.remove();
            for (UUID next : graph.getOrDefault(current, List.of()))
            {
                if (!seen.add(next))
                {
                    continue;
                }
                parent.put(next, current);
                if (next.equals(goal))
                {
                    return rebuildPath(goal, parent);
                }
                queue.add(next);
            }
        }
        return null;
    }

    private static List<UUID> rebuildPath(UUID goal, Map<UUID, UUID> parent)
    {
        LinkedList<UUID> path = new LinkedList<>();
        for (UUID at = goal; at != null; at = parent.get(at))
        {
            path.addFirst(at);
        }
        return path;
    }

    private List<String> codes(List<UUID> ids)
    {
        return ids.stream()
                .map(id -> courses.findById(id)
                        .map(Course::code)
                        .orElse(id.toString()))
                .toList();
    }
}
