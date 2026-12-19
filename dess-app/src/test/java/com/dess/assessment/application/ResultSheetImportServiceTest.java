package com.dess.assessment.application;

import com.dess.assessment.application.impl.ResultBatchServiceImpl;
import com.dess.assessment.application.impl.ResultSheetImportServiceImpl;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionStatus;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.InvalidResultException;
import com.dess.assessment.exception.ResultBatchFailedException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.shared.i18n.Messages;
import com.dess.shared.text.XlsxFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Import of the professor's result sheet (task ASM-2, point 2): same checks as the manual
 * form, line by line, and nothing saved unless the whole sheet is valid.
 */
class ResultSheetImportServiceTest
{
    private static final UUID ASSESSMENT_ID = UUID.randomUUID();
    private static final UUID SESSION_ID = UUID.randomUUID();
    private static final long ADA = 1L;
    private static final long ALAN = 2L;
    private static final long GRACE = 3L;
    private static final long OUTSIDER = 4L;

    private Map<Long, Result> stored;
    private Set<Long> ineligible;
    private Set<Long> failing;
    private ResultSheetImportService service;

    @BeforeEach
    void setUp()
    {
        Messages.use(Locale.ENGLISH);
        stored = new HashMap<>();
        ineligible = new HashSet<>();
        failing = new HashSet<>();
        service = new ResultSheetImportServiceImpl(sessions(), assessments(), eligibility(),
                people(), new ResultBatchServiceImpl(results()));
    }

    @AfterEach
    void tearDown()
    {
        Messages.clear();
    }

    @Test
    void validSheetSavesEveryNoteWithAbsentAndExcused()
    {
        ResultSheetReport report = service.importSheet(SESSION_ID, bytes("""
                matricule;nom;note
                REG-1;Lovelace;12,5
                REG-2;Turing;ABS
                REG-3;Hopper;excusé
                """), "prof@example.org");

        assertTrue(report.imported());
        assertEquals(Set.of(ADA, ALAN, GRACE), report.saved());
        assertEquals(0, new BigDecimal("12.5").compareTo(stored.get(ADA).score()));
        assertEquals(ResultStatus.ABSENT, stored.get(ALAN).status());
        assertEquals(ResultStatus.EXCUSED, stored.get(GRACE).status());
        assertEquals(List.of("nom"), report.unusedColumns());
        assertEquals("Ada Lovelace", report.lines().get(0).studentName());
    }

    @Test
    void oneWrongLineSavesNothingAndExplainsEachLine()
    {
        ResultSheetReport report = service.importSheet(SESSION_ID, bytes("""
                matricule;note
                REG-1;12
                REG-2;25
                REG-3;bien
                REG-9;10
                REG-1;11
                """), "prof@example.org");

        assertFalse(report.imported());
        assertTrue(stored.isEmpty(), "a result was saved from an invalid sheet");
        assertTrue(report.lines().get(0).accepted());
        assertEquals(List.of("The score must be at most 20."), report.lines().get(1).problems());
        assertEquals(List.of("Write a score, ABS (absent) or EXC (excused)."),
                report.lines().get(2).problems());
        assertEquals(List.of("\"REG-9\" is not a candidate of this exam session."),
                report.lines().get(3).problems());
        assertEquals(List.of("Same registration number as line 2."),
                report.lines().get(4).problems());
        assertEquals(4, report.refusedCount());
    }

    @Test
    void checkOnlyNeverSaves()
    {
        ResultSheetReport report = service.check(SESSION_ID, bytes("matricule,note\nREG-1,15\n"));

        assertTrue(report.valid());
        assertFalse(report.imported());
        assertTrue(stored.isEmpty());
        assertEquals(2, report.missingCount());
    }

    @Test
    void ineligibleCandidateIsRefused()
    {
        ineligible.add(ALAN);

        ResultSheetReport report = service.check(SESSION_ID, bytes("matricule;note\nREG-2;10\n"));

        assertEquals(List.of(Messages.get("results.entry.ineligible")),
                report.lines().get(0).problems());
    }

    @Test
    void emptyNoteLeavesTheCandidateAsNotEntered()
    {
        ResultSheetReport report = service.importSheet(SESSION_ID, bytes("""
                matricule;note
                REG-1;14
                REG-2;
                """), "prof@example.org");

        assertTrue(report.imported());
        assertTrue(report.lines().get(1).empty());
        assertEquals(Set.of(ADA), report.saved());
        assertFalse(stored.containsKey(ALAN));
    }

    @Test
    void missingColumnsAndEmptySheetsAreFileProblems()
    {
        ResultSheetReport noNote = service.check(SESSION_ID, bytes("matricule;nom\nREG-1;Ada\n"));
        ResultSheetReport empty = service.check(SESSION_ID, new byte[0]);
        ResultSheetReport allEmpty = service.check(SESSION_ID, bytes("matricule;note\nREG-1;\n"));

        assertTrue(noNote.fileProblems().contains("The note column (note) is missing."),
                noNote.fileProblems().toString());
        assertEquals(List.of("The file is empty."), empty.fileProblems());
        assertEquals(List.of("The sheet has no note: every note is empty."), allEmpty.fileProblems());
        assertFalse(allEmpty.valid());
    }

    @Test
    void excelSheetWithAccentsAndANoteOverTwentyHeaderIsRead()
    {
        byte[] sheet = "Numéro d'inscription;Nom;Note /20\r\nREG-1;Lovelace;9,75\r\n"
                .getBytes(Charset.forName("windows-1252"));

        ResultSheetReport report = service.check(SESSION_ID, sheet);

        assertTrue(report.valid(), report.toString());
        assertEquals(0, new BigDecimal("9.75").compareTo(report.lines().get(0).score()));
    }

    @Test
    void existingIdenticalResultIsLeftUnchanged()
    {
        stored.put(ADA, Result.create(ASSESSMENT_ID, SESSION_ID, ADA, new BigDecimal("14"),
                ResultStatus.SCORED, "prof@example.org"));

        ResultSheetReport report = service.importSheet(SESSION_ID,
                bytes("matricule;note\nREG-1;14.00\n"), "prof@example.org");

        assertEquals(Set.of(ADA), report.unchanged());
        assertTrue(report.saved().isEmpty());
    }

    @Test
    void refusalWhileSavingNamesTheCandidate()
    {
        failing.add(ALAN);

        ResultBatchFailedException failure = assertThrows(ResultBatchFailedException.class,
                () -> service.importSheet(SESSION_ID,
                        bytes("matricule;note\nREG-1;12\nREG-2;13\n"), "prof@example.org"));

        assertEquals(ALAN, failure.getStudentPersonId());
    }

    @Test
    void excelWorkbookSavesEveryNote()
    {
        byte[] workbook = XlsxFixture.workbook(List.of(
                List.of("Matricule", "Nom", "Note"),
                List.of("REG-1", "Lovelace", "12.5"),
                List.of("REG-2", "Turing", "ABS"),
                List.of("REG-3", "Hopper", "18")));

        ResultSheetReport report = service.importSheet(SESSION_ID, workbook, "prof@example.org");

        assertTrue(report.imported(), report.toString());
        assertEquals(0, new BigDecimal("12.5").compareTo(stored.get(ADA).score()));
        assertEquals(ResultStatus.ABSENT, stored.get(ALAN).status());
        assertEquals(0, new BigDecimal("18").compareTo(stored.get(GRACE).score()));
    }

    @Test
    void wrongRowOfAnExcelWorkbookSavesNothing()
    {
        byte[] workbook = XlsxFixture.workbook(List.of(
                List.of("matricule", "note"),
                List.of("REG-1", "12"),
                List.of("REG-2", "25")));

        ResultSheetReport report = service.importSheet(SESSION_ID, workbook, "prof@example.org");

        assertFalse(report.imported());
        assertTrue(stored.isEmpty(), "a result was saved from an invalid workbook");
        assertEquals(3, report.lines().get(1).lineNumber());
        assertEquals(List.of("The score must be at most 20."), report.lines().get(1).problems());
    }

    @Test
    void xmlSheetIsRefusedBecauseTheSheetIsCsvOrXlsx()
    {
        ResultSheetReport report = service.check(SESSION_ID,
                bytes("<notes><note><matricule>REG-1</matricule></note></notes>"));

        assertEquals(List.of("This file looks like XML. Accepted formats: CSV, XLSX."),
                report.fileProblems());
    }

    private static byte[] bytes(String text)
    {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static ExamSessionService sessions()
    {
        OffsetDateTime start = OffsetDateTime.of(2027, 1, 15, 8, 0, 0, 0, ZoneOffset.UTC);
        ExamSession session = new ExamSession(SESSION_ID, ASSESSMENT_ID, UUID.randomUUID(), start,
                start.plusHours(2), List.of(ADA, ALAN, GRACE), List.of(), start.minusDays(7),
                "admin", ExamSessionStatus.ACTIVE, null, null);
        return (ExamSessionService) Proxy.newProxyInstance(ExamSessionService.class.getClassLoader(),
                new Class<?>[]{ExamSessionService.class},
                (proxy, method, args) -> "findById".equals(method.getName())
                        ? Optional.ofNullable(SESSION_ID.equals(args[0]) ? session : null)
                        : null);
    }

    private static AssessmentService assessments()
    {
        Assessment assessment = new Assessment(ASSESSMENT_ID, UUID.randomUUID(), "Partiel",
                AssessmentType.EXAM, new BigDecimal("20.00"), 90, true,
                OffsetDateTime.of(2026, 11, 21, 9, 0, 0, 0, ZoneOffset.UTC));
        return (AssessmentService) Proxy.newProxyInstance(AssessmentService.class.getClassLoader(),
                new Class<?>[]{AssessmentService.class},
                (proxy, method, args) -> "get".equals(method.getName()) ? assessment : null);
    }

    private EligibilityService eligibility()
    {
        return (EligibilityService) Proxy.newProxyInstance(EligibilityService.class.getClassLoader(),
                new Class<?>[]{EligibilityService.class},
                (proxy, method, args) -> "check".equals(method.getName())
                        ? new EligibilityService.Eligibility(!ineligible.contains((Long) args[1]),
                        List.of())
                        : null);
    }

    private static PeopleService people()
    {
        Map<Long, Person> persons = Map.of(
                ADA, new Person(ADA, "ada@example.org", "Lovelace", "Ada", true),
                ALAN, new Person(ALAN, "alan@example.org", "Turing", "Alan", true),
                GRACE, new Person(GRACE, "grace@example.org", "Hopper", "Grace", true),
                OUTSIDER, new Person(OUTSIDER, "out@example.org", "Out", "Side", true));
        List<StudentProfile> students = List.of(new StudentProfile(ADA, "REG-1"),
                new StudentProfile(ALAN, "REG-2"), new StudentProfile(GRACE, "REG-3"),
                new StudentProfile(OUTSIDER, "REG-9"));
        return (PeopleService) Proxy.newProxyInstance(PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findById" -> Optional.ofNullable(persons.get((Long) args[0]));
                    case "listStudentsIncludingInactive", "listStudents" -> students;
                    default -> null;
                });
    }

    private ResultService results()
    {
        return (ResultService) Proxy.newProxyInstance(ResultService.class.getClassLoader(),
                new Class<?>[]{ResultService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findByAssessmentAndStudent" -> Optional.ofNullable(stored.get((Long) args[1]));
                    case "recordResult" -> {
                        RecordResultCommand command = (RecordResultCommand) args[0];
                        if (failing.contains(command.studentPersonId()))
                        {
                            throw new InvalidResultException("refused");
                        }
                        Result result = Result.create(command.assessmentId(),
                                command.examSessionId(), command.studentPersonId(),
                                command.score(), command.status(), command.enteredBy());
                        stored.put(command.studentPersonId(), result);
                        yield result;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
