package com.dess.academic.infrastructure;

import com.dess.academic.domain.TeachingUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port de persistance des UE. */
public interface TeachingUnitRepository {
    TeachingUnit save(TeachingUnit unit);
    Optional<TeachingUnit> findById(UUID id);
    List<TeachingUnit> findAll();
}
