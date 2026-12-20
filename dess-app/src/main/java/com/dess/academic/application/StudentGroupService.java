package com.dess.academic.application;

import com.dess.academic.application.spi.GroupEnrollmentRepository;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.DuplicateStudentGroupException;
import com.dess.academic.exception.DuplicateStudentGroupNameException;
import com.dess.academic.exception.GroupUnitNotLastEntityException;
import com.dess.academic.exception.InvalidParentGroupException;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.institution.application.HierarchyService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Application service for student cohorts.
 *
 * <p>Groups form a tree (decision DEC-3, task GRP-3). A new group attaches to a last entity
 * of the institution structure, that is a unit without child, and may name a parent group of
 * the same period. Students are enrolled in leaf groups only, so a group that already has
 * students cannot receive a child group.</p>
 */
@ApplicationScoped
public class StudentGroupService
{
    private final StudentGroupRepository repository;
    private final HierarchyService hierarchyService;
    private final PeriodRepository periodRepository;
    private final Predicate<String> unitExists;
    private final Predicate<String> lastEntity;
    private final GroupEnrollmentRepository enrollments;

    /** No-arg constructor required by CDI for client proxies. */
    protected StudentGroupService()
    {
        this(null, null, null, null, null, null);
    }

    @Inject
    public StudentGroupService(StudentGroupRepository repository,
                               HierarchyService hierarchyService,
                               PeriodRepository periodRepository,
                               GroupEnrollmentRepository enrollments)
    {
        this(repository, hierarchyService, periodRepository,
                unitId -> hierarchyService.getById(unitId).isPresent(),
                hierarchyService::isLastEntity, enrollments);
    }

    /** Constructor for tests that do not check the tree rules. */
    public StudentGroupService(StudentGroupRepository repository,
                        HierarchyService hierarchyService,
                        PeriodRepository periodRepository,
                        Predicate<String> unitExists)
    {
        this(repository, hierarchyService, periodRepository, unitExists, unitId -> true, null);
    }

    /**
     * @param unitExists  tells whether an organizational unit exists
     * @param lastEntity  tells whether a unit has no child unit
     * @param enrollments current enrollments, to keep a class group a leaf; may be null
     */
    public StudentGroupService(StudentGroupRepository repository,
                        HierarchyService hierarchyService,
                        PeriodRepository periodRepository,
                        Predicate<String> unitExists,
                        Predicate<String> lastEntity,
                        GroupEnrollmentRepository enrollments)
    {
        this.repository = repository;
        this.hierarchyService = hierarchyService;
        this.periodRepository = periodRepository;
        this.unitExists = unitExists;
        this.lastEntity = lastEntity;
        this.enrollments = enrollments;
    }

    /** Constructor kept for isolated repository tests. */
    public StudentGroupService(StudentGroupRepository repository)
    {
        this(repository, null, null, unitId -> true);
    }

    public StudentGroup create(String code, String name,
                               String owningUnitId, long periodId)
    {
        return create(code, name, owningUnitId, periodId, null);
    }

    /**
     * @brief Creates a group, possibly under a parent group.
     * @param parentId parent group of the same period, or null for a top-level group
     * @return the saved group
     * @throws GroupUnitNotLastEntityException when the unit has child units
     * @throws InvalidParentGroupException when the parent is unknown, in another period or
     *         already holds students
     */
    public StudentGroup create(String code, String name,
                               String owningUnitId, long periodId, UUID parentId)
    {
        String normalizedCode = StudentGroup.normalizeCode(code);
        String normalizedName = requireText(name, "Le nom du groupe est obligatoire");

        if (!unitExists.test(owningUnitId))
        {
            throw new IllegalArgumentException("Unité propriétaire introuvable : " + owningUnitId);
        }
        if (!lastEntity.test(owningUnitId))
        {
            throw new GroupUnitNotLastEntityException(owningUnitId);
        }
        if (periodRepository != null && periodRepository.findById(periodId).isEmpty())
        {
            throw new IllegalArgumentException("Période académique introuvable : " + periodId);
        }
        if (parentId != null)
        {
            requireParent(parentId, periodId);
        }
        if (repository.existsByCodeAndPeriod(normalizedCode, periodId))
        {
            throw new DuplicateStudentGroupException(normalizedCode, periodId);
        }
        if (repository.existsByNameAndPeriod(normalizedName, periodId))
        {
            throw new DuplicateStudentGroupNameException(normalizedName, periodId);
        }
        return repository.save(new StudentGroup(normalizedCode, normalizedName,
                owningUnitId, periodId, parentId));
    }

    /**
     * @brief Tells whether a group is a leaf, so students can be enrolled in it.
     * @param id group id
     * @return true when no group names it as parent
     */
    public boolean isLeaf(UUID id)
    {
        return !repository.hasChildren(id);
    }

    private void requireParent(UUID parentId, long periodId)
    {
        StudentGroup parent = repository.findById(parentId)
                .orElseThrow(() -> new InvalidParentGroupException(parentId,
                        InvalidParentGroupException.Reason.NOT_FOUND));
        if (parent.academicPeriodId() != periodId)
        {
            throw new InvalidParentGroupException(parentId,
                    InvalidParentGroupException.Reason.OTHER_PERIOD);
        }
        if (enrollments != null && !enrollments.findByGroupAndPeriod(parentId, periodId).isEmpty())
        {
            throw new InvalidParentGroupException(parentId,
                    InvalidParentGroupException.Reason.HAS_MEMBERS);
        }
    }

    /** Every class group, ordered by code, for selection lists. */
    public List<StudentGroup> listAll()
    {
        return repository.findAll();
    }

    /** One class group by id, for labels and validation. */
    public Optional<StudentGroup> findById(UUID id)
    {
        return id == null ? Optional.empty() : repository.findById(id);
    }

    /** Read view for other modules, without exposing the academic domain. */
    public Optional<StudentGroupView> findViewById(UUID id)
    {
        return findById(id).map(group -> new StudentGroupView(group.id(),
                group.code(), group.name(), group.owningUnitId(), group.active()));
    }

    public List<StudentGroup> listByPeriod(long periodId)
    {
        if (periodId <= 0)
        {
            throw new IllegalArgumentException("L'identifiant de la période académique est obligatoire");
        }
        return repository.findByPeriod(periodId);
    }

    private static String requireText(String value, String message)
    {
        if (value == null || value.isBlank())
        {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
