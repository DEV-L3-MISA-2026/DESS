package com.dess.academic.infrastructure;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Objects;

/** Entité JPA de program_version. */
@Entity
@Table(name = "program_version")
public class ProgramVersionEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "program_id", nullable = false)
    private long programId;
    @Column(nullable = false, length = 20)
    private String code;
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;
    @Column(name = "effective_to")
    private LocalDate effectiveTo;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(name = "min_credits", nullable = false)
    private int minCredits;
    @Column(name = "max_credits")
    private Integer maxCredits;
    @Column(name = "academic_period_id")
    private Long academicPeriodId;

    @Version
    @Column(nullable = false)
    private long version;

    protected ProgramVersionEntity() {}
    public ProgramVersionEntity(long programId, String code, LocalDate effectiveFrom, LocalDate effectiveTo, String status) {
        this(programId, code, effectiveFrom, effectiveTo, status, 0, null);
    }
    public ProgramVersionEntity(long programId, String code, LocalDate effectiveFrom, LocalDate effectiveTo, String status,
                                int minCredits, Integer maxCredits) {
        this.programId = programId; this.code = code; this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo; this.status = status;
        this.minCredits = minCredits; this.maxCredits = maxCredits;
    }
    public Long getId() { return id; }
    public long getProgramId() { return programId; }
    public String getCode() { return code; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getMinCredits() { return minCredits; }
    public void setMinCredits(int minCredits) { this.minCredits = minCredits; }
    public Integer getMaxCredits() { return maxCredits; }
    public Long getAcademicPeriodId() { return academicPeriodId; }
    public void setAcademicPeriodId(Long academicPeriodId) { this.academicPeriodId = academicPeriodId; }
    public void setMaxCredits(Integer maxCredits) { this.maxCredits = maxCredits; }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProgramVersionEntity that)) return false;
        return id != null && Objects.equals(id, that.id);
    }
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
