package com.dess.academic.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.impl.ProgramVersionCurriculumServiceImpl;
import com.dess.academic.application.spi.ProgramVersionModuleRepository;
import com.dess.academic.application.spi.ProgramVersionRepository;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionModule;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.DuplicateProgramVersionModuleException;
import com.dess.academic.exception.InvalidProgramVersionCreditsException;
import com.dess.academic.exception.ProgramVersionModuleNotFoundException;
import com.dess.academic.exception.ProgramVersionNotEditableException;
import com.dess.academic.exception.ProgramVersionNotFoundException;
import com.dess.academic.infrastructure.CourseRepository;

class ProgramVersionCurriculumServiceImplTest
{
    private static final long PROGRAM_ID = 1L;
    private static final LocalDate FROM = LocalDate.of(2026, 9, 1);
    private static final LocalDate TO = LocalDate.of(2027, 6, 30);

    private InMemoryProgramVersionRepository versions;
    private InMemoryProgramVersionModuleRepository modules;
    private InMemoryCourseRepository courses;
    private ProgramVersionCurriculumService service;

    private ProgramVersion version;
    private Course math;
    private Course physics;

    @BeforeEach
    void setUp()
    {
        versions = new InMemoryProgramVersionRepository();
        modules = new InMemoryProgramVersionModuleRepository();
        courses = new InMemoryCourseRepository();
        service = new ProgramVersionCurriculumServiceImpl(versions, modules, courses);

        version = versions.add(new ProgramVersion(null, PROGRAM_ID, "V2026", FROM, TO,
                ProgramVersionStatus.DRAFT, 0, null));
        math = courses.save(Course.create("MATH101", "Mathématiques"));
        physics = courses.save(Course.create("PHY101", "Physique"));
    }

    @Test
    void addsAModuleAndComputesTheTotal()
    {
        ProgramVersionModuleView view = service.addModule(new AddProgramVersionModuleCommand(
                version.id(), math.id(), 30));

        assertEquals(version.id(), view.programVersionId());
        assertEquals(math.id(), view.courseId());
        assertEquals("MATH101", view.courseCode());
        assertEquals("Mathématiques", view.courseTitle());
        assertEquals(30, view.credits());
        assertEquals(30, service.totalCredits(version.id()));
    }

    @Test
    void addsSeveralModulesAndSumsTheirCredits()
    {
        service.addModule(new AddProgramVersionModuleCommand(version.id(), math.id(), 30));
        service.addModule(new AddProgramVersionModuleCommand(version.id(), physics.id(), 40));

        assertEquals(70, service.totalCredits(version.id()));
    }

    @Test
    void rejectsAnUnknownVersion()
    {
        assertThrows(ProgramVersionNotFoundException.class,
                () -> service.addModule(new AddProgramVersionModuleCommand(999L, math.id(), 30)));
    }

    @Test
    void rejectsAnUnknownCourse()
    {
        assertThrows(CourseNotFoundException.class,
                () -> service.addModule(new AddProgramVersionModuleCommand(version.id(),
                        UUID.randomUUID(), 30)));
    }

    @Test
    void rejectsADuplicateModule()
    {
        service.addModule(new AddProgramVersionModuleCommand(version.id(), math.id(), 30));

        assertThrows(DuplicateProgramVersionModuleException.class,
                () -> service.addModule(new AddProgramVersionModuleCommand(version.id(),
                        math.id(), 40)));
    }

    @Test
    void rejectsATotalBelowTheMinimum()
    {
        ProgramVersion minimal = versions.add(new ProgramVersion(null, PROGRAM_ID, "V2025", FROM, TO,
                ProgramVersionStatus.DRAFT, 60, null));

        assertThrows(InvalidProgramVersionCreditsException.class,
                () -> service.addModule(new AddProgramVersionModuleCommand(minimal.id(),
                        math.id(), 30)));
    }

    @Test
    void rejectsATotalAboveTheMaximum()
    {
        ProgramVersion capped = versions.add(new ProgramVersion(null, PROGRAM_ID, "V2025", FROM, TO,
                ProgramVersionStatus.DRAFT, 0, 100));
        service.addModule(new AddProgramVersionModuleCommand(capped.id(), math.id(), 100));

        assertThrows(InvalidProgramVersionCreditsException.class,
                () -> service.addModule(new AddProgramVersionModuleCommand(capped.id(),
                        physics.id(), 30)));
    }

    @Test
    void removesAModuleAndRecomputesTheTotal()
    {
        service.addModule(new AddProgramVersionModuleCommand(version.id(), math.id(), 30));
        service.addModule(new AddProgramVersionModuleCommand(version.id(), physics.id(), 40));

        service.removeModule(version.id(), math.id());

        assertEquals(40, service.totalCredits(version.id()));
        assertEquals(1, service.listModules(version.id()).size());
    }

    @Test
    void rejectsRemovingAMissingModule()
    {
        assertThrows(ProgramVersionModuleNotFoundException.class,
                () -> service.removeModule(version.id(), math.id()));
    }

    @Test
    void rejectsRemovalBelowTheMinimum()
    {
        ProgramVersion minimal = versions.add(new ProgramVersion(null, PROGRAM_ID, "V2025", FROM, TO,
                ProgramVersionStatus.DRAFT, 60, null));
        service.addModule(new AddProgramVersionModuleCommand(minimal.id(), math.id(), 60));

        assertThrows(InvalidProgramVersionCreditsException.class,
                () -> service.removeModule(minimal.id(), math.id()));
    }

    @Test
    void setsTheCreditRangeAndValidatesTheCurrentTotal()
    {
        service.addModule(new AddProgramVersionModuleCommand(version.id(), math.id(), 30));

        assertThrows(InvalidProgramVersionCreditsException.class,
                () -> service.setCreditRange(new SetProgramVersionCreditRangeCommand(
                        version.id(), 60, null)));
    }

    @Test
    void setsTheCreditRangeWhenTheTotalIsValid()
    {
        service.addModule(new AddProgramVersionModuleCommand(version.id(), math.id(), 30));

        service.setCreditRange(new SetProgramVersionCreditRangeCommand(version.id(), 0, 100));

        assertEquals(0, versions.findById(version.id()).orElseThrow().minCredits());
        assertEquals(Integer.valueOf(100),
                versions.findById(version.id()).orElseThrow().maxCredits());
    }

    @Test
    void listsModulesSortedByCourseCode()
    {
        service.addModule(new AddProgramVersionModuleCommand(version.id(), physics.id(), 40));
        service.addModule(new AddProgramVersionModuleCommand(version.id(), math.id(), 30));

        assertEquals(List.of("MATH101", "PHY101"),
                service.listModules(version.id()).stream()
                        .map(ProgramVersionModuleView::courseCode)
                        .toList());
    }

    @Test
    void rejectsAMissingCommand()
    {
        assertThrows(IllegalArgumentException.class, () -> service.addModule(null));
        assertThrows(IllegalArgumentException.class, () -> service.setCreditRange(null));
    }

    @Test
    void rejectsModuleChangesOutsideDraft()
    {
        ProgramVersion active = versions.add(new ProgramVersion(null, PROGRAM_ID, "ACTIVE", FROM, TO,
                ProgramVersionStatus.ACTIVE, 0, null));

        assertThrows(ProgramVersionNotEditableException.class,
                () -> service.addModule(new AddProgramVersionModuleCommand(active.id(), math.id(), 30)));
        assertThrows(ProgramVersionNotEditableException.class,
                () -> service.setCreditRange(new SetProgramVersionCreditRangeCommand(active.id(), 30, 100)));
    }

    private static final class InMemoryProgramVersionRepository implements ProgramVersionRepository
    {
        private final Map<Long, ProgramVersion> values = new LinkedHashMap<>();
        private long nextId = 1L;

        @Override
        public ProgramVersion create(CreateProgramVersionCommand command)
        {
            ProgramVersion value = new ProgramVersion(nextId++, command.programId(), command.code().trim(),
                    command.effectiveFrom(), command.effectiveTo(), ProgramVersionStatus.DRAFT);
            values.put(value.id(), value);
            return value;
        }

        @Override
        public Optional<ProgramVersion> findById(long id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public ProgramVersion updateStatus(long id, ProgramVersionStatus status)
        {
            ProgramVersion current = values.get(id);
            if (current == null)
            {
                throw new ProgramVersionNotFoundException("Version introuvable : " + id);
            }
            ProgramVersion updated = new ProgramVersion(id, current.programId(), current.code(),
                    current.effectiveFrom(), current.effectiveTo(), status,
                    current.minCredits(), current.maxCredits());
            values.put(id, updated);
            return updated;
        }

        @Override
        public ProgramVersion updateCreditRange(long id, int minCredits, Integer maxCredits)
        {
            ProgramVersion current = values.get(id);
            if (current == null)
            {
                throw new ProgramVersionNotFoundException("Version introuvable : " + id);
            }
            ProgramVersion updated = new ProgramVersion(id, current.programId(), current.code(),
                    current.effectiveFrom(), current.effectiveTo(), current.status(),
                    minCredits, maxCredits);
            values.put(id, updated);
            return updated;
        }

        @Override
        public void delete(long id)
        {
            values.remove(id);
        }

        @Override
        public List<ProgramVersion> findByProgramId(long programId)
        {
            return values.values().stream()
                    .filter(value -> value.programId() == programId)
                    .toList();
        }

        /** Test-only: inserts a version directly (with credits). */
        ProgramVersion add(ProgramVersion version)
        {
            long id = version.id() == null ? nextId++ : version.id();
            ProgramVersion stored = new ProgramVersion(id, version.programId(), version.code(),
                    version.effectiveFrom(), version.effectiveTo(), version.status(),
                    version.minCredits(), version.maxCredits());
            values.put(id, stored);
            return stored;
        }
    }

    private static final class InMemoryProgramVersionModuleRepository
            implements ProgramVersionModuleRepository
    {
        private final Map<String, ProgramVersionModule> values = new LinkedHashMap<>();

        @Override
        public ProgramVersionModule save(ProgramVersionModule module)
        {
            values.put(key(module.programVersionId(), module.courseId()), module);
            return module;
        }

        @Override
        public Optional<ProgramVersionModule> find(long programVersionId, UUID courseId)
        {
            return Optional.ofNullable(values.get(key(programVersionId, courseId)));
        }

        @Override
        public List<ProgramVersionModule> findByVersion(long programVersionId)
        {
            return values.values().stream()
                    .filter(module -> module.programVersionId() == programVersionId)
                    .toList();
        }

        @Override
        public void delete(ProgramVersionModule module)
        {
            values.remove(key(module.programVersionId(), module.courseId()));
        }

        private static String key(long programVersionId, UUID courseId)
        {
            return programVersionId + "|" + courseId;
        }
    }

    private static final class InMemoryCourseRepository implements CourseRepository
    {
        private final Map<UUID, Course> values = new LinkedHashMap<>();

        @Override
        public Course save(Course course)
        {
            values.put(course.id(), course);
            return course;
        }

        @Override
        public Optional<Course> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public Optional<Course> findByCode(String code)
        {
            return values.values().stream()
                    .filter(course -> course.code().equals(code))
                    .findFirst();
        }

        @Override
        public boolean existsByCode(String code)
        {
            return findByCode(code).isPresent();
        }

        @Override
        public List<Course> findAll()
        {
            return values.values().stream()
                    .sorted((left, right) -> left.code().compareTo(right.code()))
                    .toList();
        }
    }
}
