package com.dess.academic.application.impl;

import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.application.spi.ProgramRepository;
import com.dess.academic.application.spi.ProgramVersionRepository;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.exception.PeriodNotFoundException;
import com.dess.academic.exception.ProgramNotFoundException;
import com.dess.academic.exception.ProgramVersionNotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

/** Implémentation applicative des programmes et versions. */
@ApplicationScoped
@Transactional
public class ProgramServiceImpl implements ProgramService {
    private final ProgramRepository programRepository;
    private final ProgramVersionRepository versionRepository;
    private final PeriodRepository periodRepository;

    @Inject
    public ProgramServiceImpl(ProgramRepository programRepository,
                              ProgramVersionRepository versionRepository,
                              PeriodRepository periodRepository) {
        this.programRepository = programRepository;
        this.versionRepository = versionRepository;
        this.periodRepository = periodRepository;
    }

    /** Constructeur sans contrôle de période, pour les tests qui n'en ont pas besoin. */
    public ProgramServiceImpl(ProgramRepository programRepository,
                              ProgramVersionRepository versionRepository) {
        this(programRepository, versionRepository, null);
    }

    @Override
    public AcademicProgram create(CreateProgramCommand command) {
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        return programRepository.create(command);
    }

    @Override
    public AcademicProgram activate(long programId) {
        return programRepository.updateStatus(programId, AcademicProgramStatus.ACTIVE);
    }

    @Override
    public AcademicProgram deactivate(long programId) {
        AcademicProgram program = programRepository.findById(programId)
                .orElseThrow(() -> new ProgramNotFoundException("Programme introuvable : " + programId));
        AcademicProgram deactivated = programRepository.updateStatus(programId,
                AcademicProgramStatus.INACTIVE);

        for (ProgramVersion version : versionRepository.findByProgramId(programId)) {
            if (version.status() == ProgramVersionStatus.ACTIVE) {
                versionRepository.updateStatus(version.id(), ProgramVersionStatus.DRAFT);
            }
        }
        return deactivated;
    }

    @Override
    public AcademicProgram updateRetakeRule(long programId, String ruleCode) {
        if (ruleCode == null || !List.of("BEST", "REPLACE", "AVERAGE").contains(ruleCode.trim().toUpperCase(java.util.Locale.ROOT))) {
            throw new IllegalArgumentException("La règle de rattrapage est obligatoire");
        }
        return programRepository.updateRetakeRule(programId, ruleCode.trim().toUpperCase(java.util.Locale.ROOT));
    }

    @Override
    public List<AcademicProgram> listAll() {
        return programRepository.findAll();
    }

    @Override
    public ProgramVersion createVersion(CreateProgramVersionCommand command) {
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        programRepository.findById(command.programId())
                .orElseThrow(() -> new ProgramNotFoundException("Programme introuvable : " + command.programId()));
        if (command.academicPeriodId() != null && periodRepository != null
                && periodRepository.findById(command.academicPeriodId()).isEmpty()) {
            throw new PeriodNotFoundException(command.academicPeriodId());
        }
        return versionRepository.create(command);
    }

    @Override
    public ProgramVersion activateVersion(long programVersionId) {
        ProgramVersion version = versionRepository.findById(programVersionId)
                .orElseThrow(() -> new ProgramVersionNotFoundException("Version introuvable : " + programVersionId));
        if (version.status() != ProgramVersionStatus.DRAFT) {
            throw new IllegalStateException("Transition bloquée : " + version.status() + " -> ACTIVE");
        }
        AcademicProgram program = programRepository.findById(version.programId())
                .orElseThrow(() -> new ProgramNotFoundException("Programme introuvable : " + version.programId()));
        if (program.status() != AcademicProgramStatus.ACTIVE) {
            throw new IllegalStateException("Transition bloquée : DRAFT -> ACTIVE (programme INACTIVE)");
        }
        return versionRepository.updateStatus(programVersionId, ProgramVersionStatus.ACTIVE);
    }

    @Override
    public ProgramVersion archiveVersion(long programVersionId) {
        ProgramVersion version = versionRepository.findById(programVersionId)
                .orElseThrow(() -> new ProgramVersionNotFoundException("Version introuvable : " + programVersionId));
        if (version.status() == ProgramVersionStatus.ARCHIVED) {
            throw new IllegalStateException("Transition bloquée : ARCHIVED -> ARCHIVED");
        }
        return versionRepository.updateStatus(programVersionId, ProgramVersionStatus.ARCHIVED);
    }

    @Override
    public ProgramVersion deactivateVersion(long programVersionId) {
        ProgramVersion version = versionRepository.findById(programVersionId)
                .orElseThrow(() -> new ProgramVersionNotFoundException("Version introuvable : " + programVersionId));
        if (version.status() != ProgramVersionStatus.ACTIVE) {
            throw new IllegalStateException("Transition bloquée : " + version.status() + " -> DRAFT");
        }
        return versionRepository.updateStatus(programVersionId, ProgramVersionStatus.DRAFT);
    }

    @Override
    public ProgramVersion unarchiveVersion(long programVersionId) {
        ProgramVersion version = versionRepository.findById(programVersionId)
                .orElseThrow(() -> new ProgramVersionNotFoundException("Version introuvable : " + programVersionId));
        if (version.status() != ProgramVersionStatus.ARCHIVED) {
            throw new IllegalStateException("Transition bloquée : " + version.status() + " -> DRAFT");
        }
        return versionRepository.updateStatus(programVersionId, ProgramVersionStatus.DRAFT);
    }

    @Override
    public List<ProgramVersion> listVersions(long programId) {
        return versionRepository.findByProgramId(programId);
    }

    @Override
    public Optional<ProgramVersion> findVersion(long programVersionId) {
        return versionRepository.findById(programVersionId);
    }
}
