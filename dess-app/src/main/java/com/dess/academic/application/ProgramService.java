package com.dess.academic.application;

import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.RetakeRule;
import java.util.List;
import java.util.Optional;

/** API applicative des programmes et de leurs versions. */
public interface ProgramService {
    AcademicProgram create(CreateProgramCommand command);
    AcademicProgram activate(long programId);
    AcademicProgram deactivate(long programId);
    AcademicProgram updateRetakeRule(long programId, RetakeRule rule);
    List<AcademicProgram> listAll();

    ProgramVersion createVersion(CreateProgramVersionCommand command);
    ProgramVersion activateVersion(long programVersionId);
    ProgramVersion deactivateVersion(long programVersionId);
    ProgramVersion archiveVersion(long programVersionId);
    ProgramVersion unarchiveVersion(long programVersionId);
    List<ProgramVersion> listVersions(long programId);
    Optional<ProgramVersion> findVersion(long programVersionId);
}
