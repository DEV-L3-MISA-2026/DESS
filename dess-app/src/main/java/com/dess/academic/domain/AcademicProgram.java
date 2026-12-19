package com.dess.academic.domain;

import java.util.List;
import java.util.Objects;

/** Programme académique immuable. */
public record AcademicProgram(Long id, String code, String name,
                              AcademicProgramStatus status, List<Long> periodIds,
                              RetakeRule retakeRule) {
    public AcademicProgram {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(status, "status");
        if (code.isBlank()) throw new IllegalArgumentException("Le code du programme est obligatoire");
        if (name.isBlank()) throw new IllegalArgumentException("Le nom du programme est obligatoire");
        periodIds = periodIds == null ? List.of() : List.copyOf(periodIds);
        retakeRule = retakeRule == null ? RetakeRule.BEST : retakeRule;
    }

    public AcademicProgram(Long id, String code, String name, AcademicProgramStatus status,
                           List<Long> periodIds) {
        this(id, code, name, status, periodIds, RetakeRule.BEST);
    }

    public AcademicProgram(Long id, String code, String name, AcademicProgramStatus status) {
        this(id, code, name, status, List.of(), RetakeRule.BEST);
    }
}
