package com.dess.assessment.cdi;

import com.dess.assessment.application.spi.AttendanceRepository;
import com.dess.assessment.application.spi.ExamSessionRepository;
import com.dess.assessment.application.spi.ExamSessionRequestRepository;
import com.dess.assessment.application.spi.SeatAssignmentRepository;
import com.dess.assessment.infrastructure.persistence.JpaAttendanceRepository;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRepository;
import com.dess.assessment.infrastructure.persistence.JpaExamSessionRequestRepository;
import com.dess.assessment.infrastructure.persistence.JpaSeatAssignmentRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * @brief CDI producers of the assessment module.
 *
 * <p>Only the repository is produced. The service implementation stays an ordinary bean
 * so its {@code @Transactional} annotation is applied by the container.</p>
 */
@ApplicationScoped
public class AssessmentProducers
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    @Produces
    @ApplicationScoped
    public ExamSessionRepository examSessionRepository()
    {
        return new JpaExamSessionRepository(entityManager);
    }

    @Produces
    @ApplicationScoped
    public ExamSessionRequestRepository examSessionRequestRepository()
    {
        return new JpaExamSessionRequestRepository(entityManager);
    }

    @Produces
    @ApplicationScoped
    public AttendanceRepository attendanceRepository()
    {
        return new JpaAttendanceRepository(entityManager);
    }

    @Produces
    @ApplicationScoped
    public SeatAssignmentRepository seatAssignmentRepository()
    {
        return new JpaSeatAssignmentRepository(entityManager);
    }
}
