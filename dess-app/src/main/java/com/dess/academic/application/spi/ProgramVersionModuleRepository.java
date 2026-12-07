package com.dess.academic.application.spi;

import com.dess.academic.domain.ProgramVersionModule;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistence port for the modules of a program version. */
public interface ProgramVersionModuleRepository {

    /**
     * @param module module to insert
     * @return the stored module
     */
    ProgramVersionModule save(ProgramVersionModule module);

    /**
     * @param programVersionId version that owns the module
     * @param courseId course attached to the version
     * @return the stored module, or an empty result
     */
    Optional<ProgramVersionModule> find(long programVersionId, UUID courseId);

    /**
     * @param programVersionId version that owns the modules
     * @return all modules of the version
     */
    List<ProgramVersionModule> findByVersion(long programVersionId);

    /**
     * @param module module to remove
     */
    void delete(ProgramVersionModule module);
}
