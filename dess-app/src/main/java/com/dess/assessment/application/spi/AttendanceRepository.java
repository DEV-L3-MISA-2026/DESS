package com.dess.assessment.application.spi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.assessment.domain.ActualSeat;
import com.dess.assessment.domain.AttendanceHistoryEntry;
import com.dess.assessment.domain.AttendanceRecord;
import com.dess.assessment.domain.AttendanceSessionState;

/** Persistence port for exam attendance, actual seats and history. */
public interface AttendanceRepository
{
    Optional<AttendanceSessionState> findState(UUID sessionId);

    AttendanceSessionState saveState(AttendanceSessionState state);

    List<AttendanceRecord> findRecords(UUID sessionId);

    Optional<AttendanceRecord> findRecord(UUID sessionId, long personId);

    AttendanceRecord saveRecord(AttendanceRecord record);

    List<ActualSeat> findActualSeats(UUID sessionId);

    Optional<ActualSeat> findActualSeat(UUID sessionId, long personId);

    ActualSeat saveActualSeat(ActualSeat seat);

    void deleteActualSeat(UUID sessionId, long personId);

    void appendHistory(AttendanceHistoryEntry entry);

    List<AttendanceHistoryEntry> findHistory(UUID sessionId);
}
