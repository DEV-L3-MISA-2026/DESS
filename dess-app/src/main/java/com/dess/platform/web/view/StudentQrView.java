package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/**
 * Personal attendance QR of the signed-in student for one session.
 * Only their own QR is ever rendered here.
 */
public final class StudentQrView implements PageView
{
    /** Anonymous seat: number and position only, never a neighbour. */
    public record SeatCell(int number, int row, int displayColumn,
                           boolean mine, boolean blocked)
    {
        public int getNumber() { return number; }
        public int getRow() { return row; }
        public int getDisplayColumn() { return displayColumn; }
        public boolean isMine() { return mine; }
        public boolean isBlocked() { return blocked; }
    }

    private final PageChrome chrome;
    private final String assessment;
    private final String course;
    private final String room;
    private final String startsAt;
    private final String endsAt;
    private final String seatLabel;
    private final String qrSvg;
    private final String manualCode;
    private final String expiresLabel;
    private final List<SeatCell> seats;
    private final boolean freePlacement;

    public StudentQrView(String assessment, String course, String room,
                         String startsAt, String endsAt, String seatLabel,
                         String qrSvg, String manualCode, String expiresLabel)
    {
        this(assessment, course, room, startsAt, endsAt, seatLabel, qrSvg,
                manualCode, expiresLabel, List.of(), false);
    }

    public StudentQrView(String assessment, String course, String room,
                         String startsAt, String endsAt, String seatLabel,
                         String qrSvg, String manualCode, String expiresLabel,
                         List<SeatCell> seats, boolean freePlacement)
    {
        this.chrome = PageChrome.builder(Messages.get("attendance.student.title"),
                        Messages.get("student.context"), "student-exams",
                        "/WEB-INF/views/student/exam-qr.jsp")
                .description(Messages.get("attendance.student.description"))
                .breadcrumb(Messages.get("student.exams.title"), "/app/student/exams")
                .build();
        this.assessment = assessment;
        this.course = course;
        this.room = room;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.seatLabel = seatLabel;
        this.qrSvg = qrSvg;
        this.manualCode = manualCode;
        this.expiresLabel = expiresLabel;
        this.seats = List.copyOf(seats);
        this.freePlacement = freePlacement;
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getAssessment() { return assessment; }
    public String getCourse() { return course; }
    public String getRoom() { return room; }
    public String getStartsAt() { return startsAt; }
    public String getEndsAt() { return endsAt; }
    public String getSeatLabel() { return seatLabel; }
    public String getQrSvg() { return qrSvg; }
    public String getManualCode() { return manualCode; }
    public String getExpiresLabel() { return expiresLabel; }
    public List<SeatCell> getSeats() { return seats; }
    public boolean isFreePlacement() { return freePlacement; }
}
