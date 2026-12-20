package com.dess.academic.infrastructure;

import com.dess.academic.domain.PeriodType;
import jakarta.persistence.Cacheable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entité JPA de la table period. */
@Cacheable
@Entity
@Table(name = "period")
public class PeriodEntity
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "academic_year", nullable = false, length = 9)
    private String academicYear;

    @Column(nullable = false)
    private int term;

    @Enumerated(EnumType.STRING)
    @Column(name = "period_type", nullable = false, length = 20)
    private PeriodType periodType;

    @Column(name = "period_count", nullable = false)
    private int periodCount;

    @Column(length = 100)
    private String label;

    @Column(name = "owning_unit_id", length = 100)
    private String owningUnitId;

    @Column(name = "start_date")
    private java.time.LocalDate startDate;

    @Column(name = "end_date")
    private java.time.LocalDate endDate;

    protected PeriodEntity()
    {
    }

    public PeriodEntity(String academicYear, int term)
    {
        this(academicYear, term, PeriodType.TRIMESTER);
    }

    public PeriodEntity(String academicYear, int term, PeriodType periodType)
    {
        this(academicYear, term, periodType, periodType.defaultPeriodCount(), null);
    }

    public PeriodEntity(String academicYear, int term, PeriodType periodType,
                        int periodCount, String label)
    {
        this(academicYear, term, periodType, periodCount, label, null);
    }

    public PeriodEntity(String academicYear, int term, PeriodType periodType,
                        int periodCount, String label, String owningUnitId)
    {
        this.academicYear = academicYear;
        this.term = term;
        this.periodType = periodType;
        this.periodCount = periodCount;
        this.label = label;
        this.owningUnitId = owningUnitId;
    }

    public Long getId()
    {
        return id;
    }

    public String getAcademicYear()
    {
        return academicYear;
    }

    public int getTerm()
    {
        return term;
    }

    public PeriodType getPeriodType()
    {
        return periodType;
    }

    public int getPeriodCount()
    {
        return periodCount;
    }

    public String getLabel()
    {
        return label;
    }

    public String getOwningUnitId()
    {
        return owningUnitId;
    }

    public java.time.LocalDate getStartDate()
    {
        return startDate;
    }

    public void setStartDate(java.time.LocalDate startDate)
    {
        this.startDate = startDate;
    }

    public java.time.LocalDate getEndDate()
    {
        return endDate;
    }

    public void setEndDate(java.time.LocalDate endDate)
    {
        this.endDate = endDate;
    }
}
