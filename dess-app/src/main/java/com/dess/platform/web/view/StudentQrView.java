package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

/**
 * Personal attendance QR of the signed-in student for one session.
 * Only their own QR is ever rendered here.
 */
public final class StudentQrView implements PageView
{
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

    public StudentQrView(String assessment, String course, String room,
                         String startsAt, String endsAt, String seatLabel,
                         String qrSvg, String manualCode, String expiresLabel)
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
}
