package com.dess.assessment.application;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseService;
import com.dess.assessment.application.impl.AssessmentServiceImpl;
import com.dess.assessment.application.spi.AssessmentRepository;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.ResultRepository;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.DuplicateRetakeException;
import com.dess.assessment.exception.RetakeOfRetakeException;
import com.dess.assessment.exception.RetakeWithoutNormalSessionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief EXM-1 and DEC-2: a retake exists only after a normal exam session of the original.
 */
class RetakeRulesTest
{
    private static final OffsetDateTime NINE =
            OffsetDateTime.of(2027, 1, 15, 9, 0, 0, 0, ZoneOffset.UTC);

    private MemoryAssessments assessments;
    private MemorySessions sessions;
    private AssessmentServiceImpl service;
    private Assessment original;

    @BeforeEach
    void setUp()
    {
        assessments = new MemoryAssessments();
        sessions = new MemorySessions();
        service = new AssessmentServiceImpl(assessments, unused(ResultRepository.class),
                unused(CourseService.class), id -> Optional.empty(), sessions);
        original = assessments.save(Assessment.create(UUID.randomUUID(), UUID.randomUUID(),
                "Algorithmique", AssessmentType.EXAM, new BigDecimal("20"), 120));
    }

    @Test
    void retakeIsCreatedAfterANormalSession()
    {
        sessions.save(ExamSession.create(original.id(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof"));

        Assessment retake = service.createRetake(command(original.id()));

        assertTrue(retake.isRetake());
        assertEquals(original.id(), retake.retakeOf());
        // The retake keeps the course and the class group of the original.
        assertEquals(original.courseId(), retake.courseId());
        assertEquals(original.studentGroupId(), retake.studentGroupId());
        assertEquals("Rattrapage - Algorithmique", retake.title());
        assertEquals(2, assessments.findAll().size());
    }

    @Test
    void retakeIsRefusedWithoutANormalSession()
    {
        assertThrows(RetakeWithoutNormalSessionException.class,
                () -> service.createRetake(command(original.id())));
        assertEquals(1, assessments.findAll().size());
    }

    @Test
    void aCancelledSessionDoesNotAllowARetake()
    {
        sessions.save(ExamSession.create(original.id(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof").cancelled("prof", NINE.minusDays(1)));

        assertThrows(RetakeWithoutNormalSessionException.class,
                () -> service.createRetake(command(original.id())));
    }

    @Test
    void aSessionOfAnotherAssessmentDoesNotCount()
    {
        sessions.save(ExamSession.create(UUID.randomUUID(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof"));

        assertThrows(RetakeWithoutNormalSessionException.class,
                () -> service.createRetake(command(original.id())));
    }

    @Test
    void secondActiveRetakeIsRefused()
    {
        sessions.save(ExamSession.create(original.id(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof"));
        service.createRetake(command(original.id()));

        assertThrows(DuplicateRetakeException.class,
                () -> service.createRetake(command(original.id())));
        assertEquals(2, assessments.findAll().size());
    }

    @Test
    void deactivatedRetakeAllowsAReplacement()
    {
        sessions.save(ExamSession.create(original.id(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof"));
        Assessment retake = service.createRetake(command(original.id()));
        service.deactivate(retake.id());

        Assessment replacement = service.createRetake(command(original.id()));

        assertTrue(replacement.active());
        assertEquals(original.id(), replacement.retakeOf());
        assertEquals(3, assessments.findAll().size());
    }

    @Test
    void aRetakeCannotBeRetaken()
    {
        sessions.save(ExamSession.create(original.id(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof"));
        Assessment retake = service.createRetake(command(original.id()));
        sessions.save(ExamSession.create(retake.id(), UUID.randomUUID(), NINE.plusDays(7),
                NINE.plusDays(7).plusHours(2), "prof"));

        assertThrows(RetakeOfRetakeException.class,
                () -> service.createRetake(command(retake.id())));
    }

    @Test
    void unknownOriginalIsReported()
    {
        assertThrows(AssessmentNotFoundException.class,
                () -> service.createRetake(command(UUID.randomUUID())));
    }

    @Test
    void serviceWithoutExamSessionsRefusesEveryRetake()
    {
        AssessmentServiceImpl withoutSessions = new AssessmentServiceImpl(assessments,
                unused(ResultRepository.class), unused(CourseService.class),
                id -> Optional.empty());
        sessions.save(ExamSession.create(original.id(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof"));

        assertThrows(RetakeWithoutNormalSessionException.class,
                () -> withoutSessions.createRetake(command(original.id())));
    }

    @Test
    void anAssessmentCannotRetakeItself()
    {
        UUID id = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class, () -> new Assessment(id,
                UUID.randomUUID(), null, "Self", AssessmentType.EXAM, BigDecimal.TEN, 60,
                true, NINE, id));
    }

    @Test
    void deactivationKeepsTheRetakeLink()
    {
        sessions.save(ExamSession.create(original.id(), UUID.randomUUID(), NINE,
                NINE.plusHours(2), "prof"));
        Assessment retake = service.createRetake(command(original.id()));

        Assessment deactivated = service.deactivate(retake.id());

        assertFalse(deactivated.active());
        assertEquals(original.id(), deactivated.retakeOf());
        assertEquals(original.id(), service.reactivate(retake.id()).retakeOf());
    }

    private static CreateRetakeCommand command(UUID originalId)
    {
        return new CreateRetakeCommand(originalId, "Rattrapage - Algorithmique",
                AssessmentType.EXAM, new BigDecimal("20"), 120);
    }

    @SuppressWarnings("unchecked")
    private static <T> T unused(Class<T> type)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) ->
                {
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    private static final class MemoryAssessments implements AssessmentRepository
    {
        private final Map<UUID, Assessment> byId = new LinkedHashMap<>();

        @Override
        public Assessment save(Assessment assessment)
        {
            byId.put(assessment.id(), assessment);
            return assessment;
        }

        @Override
        public Optional<Assessment> findById(UUID id)
        {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public List<Assessment> findAll()
        {
            return new ArrayList<>(byId.values());
        }

        @Override
        public List<Assessment> findByCourseId(UUID courseId)
        {
            return byId.values().stream()
                    .filter(assessment -> assessment.courseId().equals(courseId))
                    .toList();
        }
    }

    private static final class MemorySessions implements ExamSessionRepository
    {
        private final Map<UUID, ExamSession> byId = new LinkedHashMap<>();

        @Override
        public ExamSession save(ExamSession session)
        {
            byId.put(session.id(), session);
            return session;
        }

        @Override
        public Optional<ExamSession> findById(UUID id)
        {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public List<ExamSession> findAll()
        {
            return new ArrayList<>(byId.values());
        }

        @Override
        public List<ExamSession> findByDay(LocalDate day)
        {
            return List.of();
        }
    }
}
