package com.dess.platform.web.view;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** One program version in the academic hierarchy. */
public final class ProgramVersionRow {
    private final long id;
    private final String code;
    private final LocalDate effectiveFrom;
    private final LocalDate effectiveTo;
    private final Badge status;
    private final int minCredits;
    private final Integer maxCredits;
    private final long totalCredits;
    private final List<ProgramVersionModuleRow> modules;
    private final List<CourseRow> availableCourses;

    public ProgramVersionRow(long id, String code, LocalDate effectiveFrom, LocalDate effectiveTo,
                             String status, int minCredits, Integer maxCredits,
                             long totalCredits, List<ProgramVersionModuleRow> modules, List<CourseRow> availableCourses) {
        this.id = id;
        this.code = Objects.requireNonNull(code, "code is required");
        this.effectiveFrom = Objects.requireNonNull(effectiveFrom, "effectiveFrom is required");
        this.effectiveTo = effectiveTo;
        String tone = "DRAFT".equals(status) ? "warn" : "ARCHIVED".equals(status) ? "off" : "ok";
        this.status = Badge.of(tone, status);
        this.minCredits = minCredits;
        this.maxCredits = maxCredits;
        this.totalCredits = totalCredits;
        this.modules = List.copyOf(modules);
        this.availableCourses = List.copyOf(availableCourses);
    }

    public long getId() { return id; }
    public String getCode() { return code; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public Badge getStatus() { return status; }
    public int getMinCredits() { return minCredits; }
    public Integer getMaxCredits() { return maxCredits; }
    public long getTotalCredits() { return totalCredits; }
    public List<ProgramVersionModuleRow> getModules() { return modules; }
    public List<CourseRow> getAvailableCourses() { return availableCourses; }
    public boolean isDraft() { return "DRAFT".equals(status.getLabel()); }
}
