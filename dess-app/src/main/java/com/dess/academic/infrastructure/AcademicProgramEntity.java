package com.dess.academic.infrastructure;

import jakarta.persistence.*;

/** Entité JPA de academic_program. */
@Cacheable
@Entity
@Table(name = "academic_program")
public class AcademicProgramEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String code;
    @Column(nullable = false, length = 200)
    private String name;
    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "retake_rule", nullable = false, length = 20)
    private String retakeRule = "BEST";

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "academic_program_period",
            joinColumns = @JoinColumn(name = "academic_program_id"))
    @Column(name = "academic_period_id", nullable = false)
    private java.util.Set<Long> periodIds = new java.util.HashSet<>();

    protected AcademicProgramEntity() {}
    public AcademicProgramEntity(String code, String name, String status) { this.code = code; this.name = name; this.status = status; }
    public AcademicProgramEntity(String code, String name, String status,
                                 java.util.Collection<Long> periodIds) {
        this.code = code; this.name = name; this.status = status;
        this.periodIds = new java.util.HashSet<>(periodIds);
    }
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public java.util.Set<Long> getPeriodIds() { return periodIds; }
    public String getRetakeRule() { return retakeRule; }
    public void setRetakeRule(String retakeRule) { this.retakeRule = retakeRule; }
}
