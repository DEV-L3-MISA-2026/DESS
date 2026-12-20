package com.dess.academic.application.impl;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.TeachingUnit;
import com.dess.academic.infrastructure.TeachingUnitRepository;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.DuplicateCourseCodeException;
import com.dess.academic.infrastructure.CourseRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Implémentation applicative du catalogue des cours. */
@ApplicationScoped
@Transactional
public class CourseServiceImpl implements CourseService 
{
    private final CourseRepository repository;

    @Inject
    private TeachingUnitRepository teachingUnitRepository;

    @Inject
    public CourseServiceImpl(CourseRepository repository) 
    {
        this.repository = repository;
    }

    public CourseServiceImpl(CourseRepository repository,
                             TeachingUnitRepository teachingUnitRepository)
    {
        this.repository = repository;
        this.teachingUnitRepository = teachingUnitRepository;
    }

    @Override
    public Course create(CreateCourseCommand command) 
    {
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        String code = Course.normalizeCode(command.code());
        if (repository.existsByCode(code)) throw new DuplicateCourseCodeException(code);
        return repository.save(Course.create(code, command.title()));
    }

    @Override
    public Course get(UUID id) 
    {
        if (id == null) throw new IllegalArgumentException("L'identifiant du cours est obligatoire");
        return repository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Cours introuvable : " + id));
    }

    @Override
    public List<Course> list() 
    {
        return repository.findAll();
    }

    @Override
    public List<TeachingUnit> listTeachingUnits()
    {
        return teachingUnitRepository == null ? List.of()
                : teachingUnitRepository.findAll();
    }

    @Override
    public Course attachToTeachingUnit(UUID courseId, UUID teachingUnitId,
                                       BigDecimal coefficient)
    {
        Course course = get(courseId);
        TeachingUnit unit = teachingUnitRepository == null ? null
                : teachingUnitRepository.findById(teachingUnitId).orElse(null);
        if (unit == null || !unit.active())
        {
            throw new IllegalArgumentException("UE introuvable ou inactive");
        }
        // attachedTo refuse un second UE différent pour le même ECUE.
        return repository.save(course.attachedTo(teachingUnitId, coefficient));
    }
}
