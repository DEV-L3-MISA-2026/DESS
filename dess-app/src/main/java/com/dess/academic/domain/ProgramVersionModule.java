package com.dess.academic.domain;

import java.util.Objects;
import java.util.UUID;

/** One course (module) attached to a program version, with its credit value. */
public record ProgramVersionModule(long programVersionId, UUID courseId, int credits) {
    public ProgramVersionModule {
        Objects.requireNonNull(courseId, "courseId");
        if (credits <= 0) {
            throw new IllegalArgumentException("Les crédits d'un module doivent être positifs");
        }
    }
}
