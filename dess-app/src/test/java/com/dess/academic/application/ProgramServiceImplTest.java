package com.dess.academic.application;

import com.dess.academic.application.impl.ProgramServiceImpl;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.application.spi.ProgramRepository;
import com.dess.academic.application.spi.ProgramVersionRepository;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.exception.PeriodNotFoundException;
import com.dess.academic.exception.ProgramNotFoundException;
import com.dess.academic.exception.ProgramVersionNotFoundException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests unitaires des programmes et versions avec ports en mémoire. */
class ProgramServiceImplTest {
    @Test
    void createsVersionAndActivatesIt() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));

        ProgramVersion active = service.activateVersion(draft.id());
        assertEquals(ProgramVersionStatus.ACTIVE, active.status());
        assertEquals(ProgramVersionStatus.ACTIVE,
                service.findVersion(draft.id()).orElseThrow().status());
    }

    @Test
    void createsVersionForAKnownPeriod() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.serviceWithPeriods();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));

        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null, 3L));

        assertEquals(3L, draft.academicPeriodId());
        assertEquals(3L, service.findVersion(draft.id()).orElseThrow().academicPeriodId());
    }

    @Test
    void rejectsVersionForAnUnknownPeriod() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.serviceWithPeriods();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));

        assertThrows(PeriodNotFoundException.class, () -> service.createVersion(
                new CreateProgramVersionCommand(program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null, 99L)));
        assertTrue(service.listVersions(program.id()).isEmpty());
    }

    @Test
    void rejectsANonPositivePeriodId() {
        assertThrows(IllegalArgumentException.class, () -> new ProgramVersion(1L, 1L, "2026-L3",
                LocalDate.of(2026, 9, 1), null, ProgramVersionStatus.DRAFT, 0, null, 0L));
    }

    @Test
    void rejectsActivationWhenProgramIsInactive() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        service.deactivate(program.id());
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.activateVersion(draft.id()));
        assertTrue(error.getMessage().contains("DRAFT -> ACTIVE"));
        assertTrue(error.getMessage().contains("INACTIVE"));
        assertEquals(ProgramVersionStatus.DRAFT,
                service.findVersion(draft.id()).orElseThrow().status());
    }

    @Test
    void rejectsActivationWhenVersionIsArchived() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));
        ProgramVersion archived = service.archiveVersion(draft.id());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.activateVersion(archived.id()));
        assertTrue(error.getMessage().contains("ARCHIVED -> ACTIVE"));
        assertEquals(ProgramVersionStatus.ARCHIVED,
                service.findVersion(archived.id()).orElseThrow().status());
    }

    @Test
    void rejectsActivationWhenVersionIsAlreadyActive() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));
        ProgramVersion active = service.activateVersion(draft.id());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.activateVersion(active.id()));
        assertTrue(error.getMessage().contains("ACTIVE -> ACTIVE"));
        assertEquals(ProgramVersionStatus.ACTIVE,
                service.findVersion(active.id()).orElseThrow().status());
    }

    @Test
    void archivesDraftVersionAndFindsIt() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));

        assertEquals(ProgramVersionStatus.ARCHIVED, service.archiveVersion(draft.id()).status());
        assertEquals(ProgramVersionStatus.ARCHIVED,
                service.findVersion(draft.id()).orElseThrow().status());
    }

    @Test
    void archivesActiveVersionAndFindsIt() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));
        ProgramVersion active = service.activateVersion(draft.id());

        assertEquals(ProgramVersionStatus.ARCHIVED, service.archiveVersion(active.id()).status());
        assertEquals(ProgramVersionStatus.ARCHIVED,
                service.findVersion(active.id()).orElseThrow().status());
    }

    @Test
    void rejectsArchivingAlreadyArchivedVersion() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));
        ProgramVersion archived = service.archiveVersion(draft.id());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.archiveVersion(archived.id()));
        assertTrue(error.getMessage().contains("ARCHIVED -> ARCHIVED"));
        assertEquals(ProgramVersionStatus.ARCHIVED,
                service.findVersion(archived.id()).orElseThrow().status());
    }

    @Test
    void rejectsInvalidDatesAndUnknownObjects() {
        assertThrows(IllegalArgumentException.class, () -> new CreateProgramVersionCommand(
                1L, "2026-L3", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 8, 1)));

        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        assertThrows(ProgramNotFoundException.class, () -> service.createVersion(new CreateProgramVersionCommand(
                999L, "2026-L3", LocalDate.of(2026, 9, 1), null)));
        assertThrows(ProgramVersionNotFoundException.class, () -> service.activateVersion(999L));
    }

    @Test
    void deactivatesActiveVersionBackToDraft() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));
        ProgramVersion active = service.activateVersion(draft.id());

        assertEquals(ProgramVersionStatus.DRAFT, service.deactivateVersion(active.id()).status());
    }

    @Test
    void rejectsDeactivatingNonActiveVersion() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));

        assertThrows(IllegalStateException.class, () -> service.deactivateVersion(draft.id()));
    }

    @Test
    void unarchivesArchivedVersionBackToDraft() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));
        ProgramVersion archived = service.archiveVersion(draft.id());

        assertEquals(ProgramVersionStatus.DRAFT, service.unarchiveVersion(archived.id()).status());
    }

    @Test
    void rejectsUnarchivingNonArchivedVersion() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        ProgramVersion draft = service.createVersion(new CreateProgramVersionCommand(
                program.id(), "2026-L3", LocalDate.of(2026, 9, 1), null));

        assertThrows(IllegalStateException.class, () -> service.unarchiveVersion(draft.id()));
    }

    @Test
    void deactivatingProgramMovesActiveVersionsToDraft() {
        InMemoryRepositories repositories = new InMemoryRepositories();
        ProgramService service = repositories.service();
        AcademicProgram program = service.create(new CreateProgramCommand("LICENCE", "Licence Informatique"));
        service.activate(program.id());
        ProgramVersion active = service.createVersion(new CreateProgramVersionCommand(program.id(), "2026"));
        active = service.activateVersion(active.id());

        service.deactivate(program.id());

        assertEquals(ProgramVersionStatus.DRAFT,
                service.findVersion(active.id()).orElseThrow().status());
        assertEquals(AcademicProgramStatus.INACTIVE,
                service.listAll().stream().filter(p -> p.id().equals(program.id()))
                        .findFirst().orElseThrow().status());
    }

    private static class InMemoryRepositories {
        private final InMemoryProgramRepository programs = new InMemoryProgramRepository();
        private final InMemoryVersionRepository versions = new InMemoryVersionRepository();

        ProgramService service() {
            return new ProgramServiceImpl(programs, versions);
        }

        /** Service that also checks the period of a new version against one known period. */
        ProgramService serviceWithPeriods() {
            PeriodRepository periods = new PeriodRepository() {
                @Override
                public AcademicPeriod create(CreatePeriodCommand command) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public Optional<AcademicPeriod> findById(long id) {
                    return id == 3L
                            ? Optional.of(new AcademicPeriod(3L, "2026-2027", 1, PeriodType.SEMESTER))
                            : Optional.empty();
                }

                @Override
                public List<AcademicPeriod> findAll() {
                    return List.of();
                }
            };
            return new ProgramServiceImpl(programs, versions, periods);
        }

        private class InMemoryProgramRepository implements ProgramRepository {
            private final Map<Long, AcademicProgram> values = new HashMap<>();
            private long nextId = 1L;

            @Override
            public AcademicProgram create(CreateProgramCommand command) {
                AcademicProgram value = new AcademicProgram(nextId++, command.code().trim(),
                        command.name().trim(), AcademicProgramStatus.ACTIVE);
                values.put(value.id(), value);
                return value;
            }

            @Override
            public Optional<AcademicProgram> findById(long id) {
                return Optional.ofNullable(values.get(id));
            }

            @Override
            public AcademicProgram updateStatus(long id, AcademicProgramStatus status) {
                AcademicProgram current = values.get(id);
                if (current == null) throw new ProgramNotFoundException("Programme introuvable : " + id);
                AcademicProgram updated = new AcademicProgram(id, current.code(), current.name(), status);
                values.put(id, updated);
                return updated;
            }

            @Override
            public AcademicProgram updateRetakeRule(long id, com.dess.academic.domain.RetakeRule rule) {
                AcademicProgram current = values.get(id);
                if (current == null) throw new ProgramNotFoundException("Programme introuvable : " + id);
                AcademicProgram updated = new AcademicProgram(id, current.code(), current.name(),
                        current.status(), current.periodIds(), rule);
                values.put(id, updated);
                return updated;
            }

            @Override
            public List<AcademicProgram> findAll() {
                return new ArrayList<>(values.values());
            }
        }

        private class InMemoryVersionRepository implements ProgramVersionRepository {
            private final Map<Long, ProgramVersion> values = new HashMap<>();
            private long nextId = 1L;

            @Override
            public ProgramVersion create(CreateProgramVersionCommand command) {
                ProgramVersion value = new ProgramVersion(nextId++, command.programId(), command.code().trim(),
                        command.effectiveFrom(), command.effectiveTo(), ProgramVersionStatus.DRAFT, 0, null,
                        command.academicPeriodId());
                values.put(value.id(), value);
                return value;
            }

            @Override
            public Optional<ProgramVersion> findById(long id) {
                return Optional.ofNullable(values.get(id));
            }

            @Override
            public ProgramVersion updateStatus(long id, ProgramVersionStatus status) {
                ProgramVersion current = values.get(id);
                if (current == null) throw new ProgramVersionNotFoundException("Version introuvable : " + id);
                ProgramVersion updated = new ProgramVersion(id, current.programId(), current.code(),
                        current.effectiveFrom(), current.effectiveTo(), status);
                values.put(id, updated);
                return updated;
            }

            @Override
            public ProgramVersion updateCreditRange(long id, int minCredits, Integer maxCredits) {
                ProgramVersion current = values.get(id);
                if (current == null) throw new ProgramVersionNotFoundException("Version introuvable : " + id);
                ProgramVersion updated = new ProgramVersion(id, current.programId(), current.code(),
                        current.effectiveFrom(), current.effectiveTo(), current.status(),
                        minCredits, maxCredits);
                values.put(id, updated);
                return updated;
            }

            @Override
            public List<ProgramVersion> findByProgramId(long programId) {
                return values.values().stream().filter(value -> value.programId() == programId).toList();
            }
        }
    }
}
