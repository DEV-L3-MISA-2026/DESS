package com.dess.academic.application.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CreateTeachingPatternCommand;
import com.dess.academic.application.CreateTeachingSessionCommand;
import com.dess.academic.application.GenerateTeachingPatternCommand;
import com.dess.academic.application.TeachingPatternGenerationResult;
import com.dess.academic.application.TeachingPatternService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.application.spi.CourseOfferingRepository;
import com.dess.academic.application.spi.TeachingPatternRepository;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.TeachingPattern;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.TeachingPatternNotFoundException;
import com.dess.academic.exception.TeachingSessionNotFoundException;
import com.dess.scheduling.application.RoomService;

/**
 * @brief Application service for weekly teaching patterns.
 *
 * <p>The class is {@code @Transactional}: a generation commits every occurrence
 * it created. Conflict detection stays inside {@link TeachingSessionService}
 * through {@link TeachingSessionService#createIfAvailable}, so a clashing date
 * is skipped without aborting the other dates or the transaction.</p>
 */
@ApplicationScoped
@Transactional
public class TeachingPatternServiceImpl implements TeachingPatternService
{
    private final TeachingPatternRepository patterns;
    private final CourseOfferingRepository offerings;
    private final RoomService roomService;
    private final TeachingSessionService sessions;

    @Inject
    public TeachingPatternServiceImpl(TeachingPatternRepository patterns,
                                      CourseOfferingRepository offerings,
                                      RoomService roomService,
                                      TeachingSessionService sessions)
    {
        this.patterns = patterns;
        this.offerings = offerings;
        this.roomService = roomService;
        this.sessions = sessions;
    }

    @Override
    public TeachingPattern create(CreateTeachingPatternCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        if (command.courseOfferingId() == null)
        {
            throw new IllegalArgumentException("courseOfferingId is required");
        }
        if (command.roomId() == null)
        {
            throw new IllegalArgumentException("roomId is required");
        }

        CourseOffering offering = offerings.findById(command.courseOfferingId())
                .orElseThrow(() -> new CourseOfferingNotFoundException(
                        command.courseOfferingId()));
        roomService.findById(command.roomId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "room not found: " + command.roomId()));

        TeachingPattern pattern = TeachingPattern.create(offering.id(), command.roomId(),
                command.dayOfWeek(), command.startTime(), command.endTime(),
                command.createdBy());
        return patterns.save(pattern);
    }

    @Override
    public Optional<TeachingPattern> findById(UUID id)
    {
        return patterns.findById(id);
    }

    @Override
    public List<TeachingPattern> findByOffering(UUID courseOfferingId)
    {
        return patterns.findByOffering(courseOfferingId);
    }

    @Override
    public List<TeachingPattern> findAll()
    {
        return patterns.findAll();
    }

    @Override
    public void delete(UUID patternId)
    {
        if (patternId == null)
        {
            throw new IllegalArgumentException("patternId is required");
        }
        patterns.delete(patternId);
    }

    @Override
    public TeachingPatternGenerationResult generate(GenerateTeachingPatternCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        if (command.patternId() == null)
        {
            throw new IllegalArgumentException("patternId is required");
        }
        if (command.from() == null)
        {
            throw new IllegalArgumentException("from is required");
        }
        if (command.to() == null)
        {
            throw new IllegalArgumentException("to is required");
        }
        if (command.from().isAfter(command.to()))
        {
            throw new IllegalArgumentException("from must be on or before to");
        }
        if (command.generatedBy() == null || command.generatedBy().isBlank())
        {
            throw new IllegalArgumentException("generatedBy is required");
        }

        TeachingPattern pattern = patterns.findById(command.patternId())
                .orElseThrow(() -> new TeachingPatternNotFoundException(
                        command.patternId()));

        // A date that already has a session for the pattern is not generated
        // again. Cancelled occurrences count too: cancelling says "no class on
        // that date", so a later run must not bring the occurrence back.
        Set<LocalDate> alreadyGenerated = sessions.findByPattern(pattern.id()).stream()
                .map(session -> session.startsAt().toLocalDate())
                .collect(Collectors.toSet());

        List<TeachingSession> created = new ArrayList<>();
        List<LocalDate> conflicts = new ArrayList<>();

        for (LocalDate date = command.from(); !date.isAfter(command.to());
             date = date.plusDays(1))
        {
            if (!pattern.occursOn(date) || alreadyGenerated.contains(date))
            {
                continue;
            }

            OffsetDateTime startsAt = pattern.startsAtOn(date);
            OffsetDateTime endsAt = pattern.endsAtOn(date);
            Optional<TeachingSession> session = sessions.createIfAvailable(
                    new CreateTeachingSessionCommand(pattern.courseOfferingId(),
                            pattern.roomId(), startsAt, endsAt,
                            command.generatedBy(), pattern.id()));

            if (session.isPresent())
            {
                created.add(session.get());
            }
            else
            {
                conflicts.add(date);
            }
        }

        return new TeachingPatternGenerationResult(created, conflicts);
    }

    @Override
    public void cancelOccurrence(UUID patternId, LocalDate date, String cancelledBy)
    {
        if (patternId == null)
        {
            throw new IllegalArgumentException("patternId is required");
        }
        if (date == null)
        {
            throw new IllegalArgumentException("date is required");
        }
        if (cancelledBy == null || cancelledBy.isBlank())
        {
            throw new IllegalArgumentException("cancelledBy is required");
        }

        TeachingPattern pattern = patterns.findById(patternId)
                .orElseThrow(() -> new TeachingPatternNotFoundException(patternId));

        TeachingSession occurrence = sessions.findByPattern(pattern.id()).stream()
                .filter(session -> session.startsAt().toLocalDate().equals(date))
                .filter(session -> !session.isCancelled())
                .findFirst()
                .orElseThrow(() -> new TeachingSessionNotFoundException(
                        "no active occurrence for pattern " + patternId
                                + " on " + date));

        sessions.cancel(occurrence.id(), cancelledBy);
    }
}
