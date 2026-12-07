package com.dess.academic.exception;

import java.util.List;
import java.util.Objects;

/**
 * @brief Thrown when a prerequisite edge would close a dependency cycle.
 *
 * <p>The path starts and ends with the same course code, for example
 * {@code A -> B -> C -> A}. It names every course on the cycle so a caller can
 * explain the refusal without loading the graph again.</p>
 */
public class CoursePrerequisiteCycleException extends AcademicException
{
    private final List<String> path;

    /**
     * @param path course codes on the cycle, first code repeated at the end
     */
    public CoursePrerequisiteCycleException(List<String> path)
    {
        super("course prerequisite cycle: " + String.join(" -> ", path));
        this.path = List.copyOf(Objects.requireNonNull(path, "path is required"));
    }

    /**
     * @return course codes on the cycle, first code repeated at the end
     */
    public List<String> path()
    {
        return path;
    }
}
