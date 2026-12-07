package com.dess.academic.application;

import java.util.Objects;
import java.util.UUID;

/** Read model of one module attached to a program version. */
public record ProgramVersionModuleView(long programVersionId, UUID courseId, String courseCode,
                                       String courseTitle, int credits) {
    public ProgramVersionModuleView {
        Objects.requireNonNull(courseId, "courseId");
        Objects.requireNonNull(courseCode, "courseCode");
        Objects.requireNonNull(courseTitle, "courseTitle");
    }
}
