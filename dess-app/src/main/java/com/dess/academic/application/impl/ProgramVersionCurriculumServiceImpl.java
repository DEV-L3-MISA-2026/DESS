package com.dess.academic.application.impl;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.AddProgramVersionModuleCommand;
import com.dess.academic.application.ProgramVersionCurriculumService;
import com.dess.academic.application.ProgramVersionModuleView;
import com.dess.academic.application.SetProgramVersionCreditRangeCommand;
import com.dess.academic.application.spi.ProgramVersionModuleRepository;
import com.dess.academic.application.spi.ProgramVersionRepository;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionModule;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.DuplicateProgramVersionModuleException;
import com.dess.academic.exception.InvalidProgramVersionCreditsException;
import com.dess.academic.exception.ProgramVersionModuleNotFoundException;
import com.dess.academic.exception.ProgramVersionNotEditableException;
import com.dess.academic.exception.ProgramVersionNotFoundException;
import com.dess.academic.infrastructure.CourseRepository;

/**
 * @brief Application service for the curriculum (modules + credits) of a program version.
 *
 * <p>A version declares a credit range [min, max]. Each attached module (course)
 * carries its own credit value. The total credits of a version is the sum of its
 * modules and must stay inside the declared range. Every addition or removal is
 * validated against that range and refused with a readable message when it would
 * leave it.</p>
 */
@ApplicationScoped
@Transactional
public class ProgramVersionCurriculumServiceImpl implements ProgramVersionCurriculumService
{
    private final ProgramVersionRepository versions;
    private final ProgramVersionModuleRepository modules;
    private final CourseRepository courses;

    @Inject
    public ProgramVersionCurriculumServiceImpl(ProgramVersionRepository versions,
                                               ProgramVersionModuleRepository modules,
                                               CourseRepository courses)
    {
        this.versions = versions;
        this.modules = modules;
        this.courses = courses;
    }

    @Override
    public void setCreditRange(SetProgramVersionCreditRangeCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        ProgramVersion version = requireEditableDraft(command.programVersionId());
        long total = totalCredits(version.id());
        if (total < command.minCredits()
                || (command.maxCredits() != null && total > command.maxCredits()))
        {
            throw new InvalidProgramVersionCreditsException(version.id(), total,
                    command.minCredits(), command.maxCredits());
        }
        versions.updateCreditRange(version.id(), command.minCredits(), command.maxCredits());
    }

    @Override
    public ProgramVersionModuleView addModule(AddProgramVersionModuleCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        ProgramVersion version = requireEditableDraft(command.programVersionId());
        Course course = requireCourse(command.courseId());

        if (modules.find(version.id(), command.courseId()).isPresent())
        {
            throw new DuplicateProgramVersionModuleException(version.id(), command.courseId());
        }

        long newTotal = totalCredits(version.id()) + command.credits();
        if (newTotal < version.minCredits()
                || (version.maxCredits() != null && newTotal > version.maxCredits()))
        {
            throw new InvalidProgramVersionCreditsException(version.id(), newTotal,
                    version.minCredits(), version.maxCredits());
        }

        ProgramVersionModule saved = modules.save(new ProgramVersionModule(version.id(),
                command.courseId(), command.credits()));
        return view(saved, course);
    }

    @Override
    public void removeModule(long programVersionId, UUID courseId)
    {
        ProgramVersion version = requireEditableDraft(programVersionId);
        ProgramVersionModule module = modules.find(programVersionId, courseId)
                .orElseThrow(() -> new ProgramVersionModuleNotFoundException(programVersionId, courseId));

        long newTotal = totalCredits(programVersionId) - module.credits();
        if (newTotal < version.minCredits())
        {
            throw new InvalidProgramVersionCreditsException(programVersionId, newTotal,
                    version.minCredits(), version.maxCredits());
        }

        modules.delete(module);
    }

    @Override
    public List<ProgramVersionModuleView> listModules(long programVersionId)
    {
        requireVersion(programVersionId);

        return modules.findByVersion(programVersionId).stream()
                .map(module -> view(module, requireCourse(module.courseId())))
                .sorted(Comparator.comparing(ProgramVersionModuleView::courseCode))
                .toList();
    }

    @Override
    public long totalCredits(long programVersionId)
    {
        requireVersion(programVersionId);
        return modules.findByVersion(programVersionId).stream()
                .mapToLong(ProgramVersionModule::credits)
                .sum();
    }

    private ProgramVersion requireVersion(long id)
    {
        return versions.findById(id)
                .orElseThrow(() -> new ProgramVersionNotFoundException(
                        "Version introuvable : " + id));
    }

    private Course requireCourse(UUID id)
    {
        if (id == null)
        {
            throw new IllegalArgumentException("courseId is required");
        }
        return courses.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Cours introuvable : " + id));
    }

    private static ProgramVersionModuleView view(ProgramVersionModule module, Course course)
    {
        return new ProgramVersionModuleView(module.programVersionId(), module.courseId(),
                course.code(), course.title(), module.credits());
    }

    private Optional<Course> findCourse(UUID id)
    {
        return courses.findById(id);
    }

    private ProgramVersion requireEditableDraft(long id)
    {
        ProgramVersion version = requireVersion(id);
        if (version.status() != com.dess.academic.domain.ProgramVersionStatus.DRAFT)
        {
            throw new ProgramVersionNotEditableException(id, version.status().name());
        }
        return version;
    }
}
