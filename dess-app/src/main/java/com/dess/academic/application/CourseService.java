package com.dess.academic.application;

import com.dess.academic.domain.Course;
import com.dess.academic.domain.TeachingUnit;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** API applicative du catalogue des cours. */
public interface CourseService {
    Course create(CreateCourseCommand command);

    Course get(UUID id);

    List<Course> list();

    /** UE du catalogue, vide hors université ou sans UE créée. */
    default List<TeachingUnit> listTeachingUnits() {
        return List.of();
    }

    default Map<UUID, TeachingUnit> teachingUnitsById() {
        return listTeachingUnits().stream()
                .collect(Collectors.toMap(TeachingUnit::id, unit -> unit));
    }

    /**
     * Rattache un ECUE à son UE unique. Refuse un second UE différent.
     */
    default Course attachToTeachingUnit(UUID courseId, UUID teachingUnitId,
                                        BigDecimal coefficient) {
        throw new UnsupportedOperationException("UE non disponible");
    }
}
