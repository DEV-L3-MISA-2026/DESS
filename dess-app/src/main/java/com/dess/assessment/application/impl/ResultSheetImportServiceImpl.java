package com.dess.assessment.application.impl;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultBatchOutcome;
import com.dess.assessment.application.ResultBatchService;
import com.dess.assessment.application.ResultEntry;
import com.dess.assessment.application.ResultScoreRules;
import com.dess.assessment.application.ResultSheetImportService;
import com.dess.assessment.application.ResultSheetLine;
import com.dess.assessment.application.ResultSheetReport;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.InvalidResultException;
import com.dess.people.application.PeopleService;
import com.dess.shared.i18n.Messages;
import com.dess.shared.text.CsvRecord;
import com.dess.shared.text.CsvText;
import com.dess.shared.text.TableFile;
import com.dess.shared.text.TableFileException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Reads a professor's result sheet and saves it through {@link ResultBatchService}.
 */
@ApplicationScoped
public class ResultSheetImportServiceImpl implements ResultSheetImportService
{
    /** The professor's sheet may be saved as CSV or XLSX (task ASM-2, point 2). */
    private static final Set<TableFile.Format> SHEET_FORMATS =
            Set.of(TableFile.Format.CSV, TableFile.Format.XLSX);

    /** Keeps one sheet to a size the page can show line by line. */
    public static final int MAX_LINES = 2000;

    private static final Set<String> REGISTRATION_HEADERS = Set.of("matricule",
            "registrationnumber", "registration", "numerodinscription", "numeroinscription",
            "numeroetudiant", "studentnumber");
    /** Also matched by prefix, so "Note /20" or "Note sur 20" work. */
    private static final Set<String> NOTE_HEADERS = Set.of("note", "score", "grade", "mark",
            "resultat", "result");
    private static final Set<String> ABSENT = Set.of("abs", "absent", "absente", "a");
    private static final Set<String> EXCUSED = Set.of("exc", "excuse", "excusee", "e");

    private ExamSessionService sessions;
    private AssessmentService assessments;
    private EligibilityService eligibility;
    private PeopleService people;
    private ResultBatchService batch;

    /** Required by CDI for the proxy. */
    protected ResultSheetImportServiceImpl()
    {
    }

    @Inject
    public ResultSheetImportServiceImpl(ExamSessionService sessions, AssessmentService assessments,
                                        EligibilityService eligibility, PeopleService people,
                                        ResultBatchService batch)
    {
        this.sessions = sessions;
        this.assessments = assessments;
        this.eligibility = eligibility;
        this.people = people;
        this.batch = batch;
    }

    @Override
    public ResultSheetReport check(UUID examSessionId, byte[] content)
    {
        ExamSession session = session(examSessionId);
        Assessment assessment = assessments.get(session.assessmentId());

        List<CsvRecord> records;
        try
        {
            records = TableFile.read(content, SHEET_FORMATS);
        }
        catch (TableFileException exception)
        {
            return ResultSheetReport.fileProblem(exception.getMessage());
        }
        if (records.isEmpty())
        {
            return ResultSheetReport.fileProblem(Messages.get("resultSheet.problem.empty"));
        }

        CsvRecord header = records.get(0);
        int registrationColumn = -1;
        int noteColumn = -1;
        List<String> unused = new ArrayList<>();
        for (int i = 0; i < header.fields().size(); i++)
        {
            String title = header.field(i);
            String key = CsvText.headerKey(title);
            if (REGISTRATION_HEADERS.contains(key) && registrationColumn < 0)
            {
                registrationColumn = i;
            }
            else if (noteColumn < 0 && (NOTE_HEADERS.contains(key) || key.startsWith("note")
                    || key.startsWith("score")))
            {
                noteColumn = i;
            }
            else if (!title.isEmpty())
            {
                unused.add(title);
            }
        }

        List<String> fileProblems = new ArrayList<>();
        if (registrationColumn < 0)
        {
            fileProblems.add(Messages.get("resultSheet.problem.noRegistrationColumn"));
        }
        if (noteColumn < 0)
        {
            fileProblems.add(Messages.get("resultSheet.problem.noNoteColumn"));
        }
        if (!fileProblems.isEmpty())
        {
            fileProblems.add(Messages.get("resultSheet.problem.expectedHeader"));
            return new ResultSheetReport(List.of(), fileProblems, unused, 0, false, Set.of(),
                    Set.of());
        }

        List<CsvRecord> rows = records.subList(1, records.size());
        if (rows.isEmpty())
        {
            return ResultSheetReport.fileProblem(Messages.get("resultSheet.problem.noLine"));
        }
        if (rows.size() > MAX_LINES)
        {
            return ResultSheetReport.fileProblem(
                    Messages.get("resultSheet.problem.tooManyLines", MAX_LINES));
        }

        Map<String, Long> candidates = candidatesByRegistration(session);
        Map<String, Integer> seen = new HashMap<>();
        Set<Long> mentioned = new HashSet<>();
        List<ResultSheetLine> lines = new ArrayList<>();
        for (CsvRecord row : rows)
        {
            lines.add(checkLine(row, row.field(registrationColumn), row.field(noteColumn),
                    assessment, candidates, seen, mentioned));
        }
        int missing = (int) session.candidatePersonIds().stream()
                .filter(id -> !mentioned.contains(id))
                .count();

        ResultSheetReport report = new ResultSheetReport(lines, List.of(), unused, missing,
                false, Set.of(), Set.of());
        if (report.refusedCount() == 0 && report.readyCount() == 0)
        {
            return new ResultSheetReport(lines, List.of(Messages.get("resultSheet.problem.noNote")),
                    unused, missing, false, Set.of(), Set.of());
        }
        return report;
    }

    @Override
    public ResultSheetReport importSheet(UUID examSessionId, byte[] content, String enteredBy)
    {
        ResultSheetReport report = check(examSessionId, content);
        if (!report.valid())
        {
            return report;
        }
        ExamSession session = session(examSessionId);
        List<ResultEntry> entries = report.lines().stream()
                .filter(line -> !line.empty())
                .map(line -> new ResultEntry(line.studentPersonId(), line.status(), line.score()))
                .toList();
        ResultBatchOutcome outcome = batch.saveAll(session.assessmentId(), session.id(), entries,
                enteredBy);
        return report.withOutcome(outcome);
    }

    private ResultSheetLine checkLine(CsvRecord row, String registration, String note,
                                      Assessment assessment, Map<String, Long> candidates,
                                      Map<String, Integer> seen, Set<Long> mentioned)
    {
        List<String> problems = new ArrayList<>();
        Long personId = null;
        String name = "";

        if (registration.isEmpty())
        {
            problems.add(Messages.get("resultSheet.problem.noRegistration"));
        }
        else
        {
            Integer previous = seen.putIfAbsent(registration, row.lineNumber());
            personId = candidates.get(registration);
            if (previous != null)
            {
                problems.add(Messages.get("resultSheet.problem.sameRegistrationAs", previous));
            }
            if (personId == null)
            {
                problems.add(Messages.get("resultSheet.problem.notCandidate", registration));
            }
            else
            {
                mentioned.add(personId);
                name = people.findById(personId)
                        .map(person -> (person.firstName() + " " + person.lastName()).trim())
                        .orElse("");
                if (!eligibility.check(assessment.id(), personId).eligible())
                {
                    problems.add(Messages.get("results.entry.ineligible"));
                }
            }
        }

        ResultStatus status = null;
        BigDecimal score = null;
        String word = CsvText.headerKey(note);
        if (note.isEmpty())
        {
            status = null;
        }
        else if (ABSENT.contains(word))
        {
            status = ResultStatus.ABSENT;
        }
        else if (EXCUSED.contains(word))
        {
            status = ResultStatus.EXCUSED;
        }
        else
        {
            try
            {
                score = ResultScoreRules.parse(note);
                status = ResultStatus.SCORED;
                String problem = ResultScoreRules.problem(status, score, assessment.maximumScore());
                if (problem != null)
                {
                    problems.add(problem);
                }
            }
            catch (NumberFormatException exception)
            {
                problems.add(Messages.get("resultSheet.problem.noteWord"));
            }
        }

        return new ResultSheetLine(row.lineNumber(), registration, name, note, personId, status,
                score, problems);
    }

    /**
     * @return the session's candidates by registration number, so a sheet cannot reach a
     *         student who is not a candidate of this session
     */
    private Map<String, Long> candidatesByRegistration(ExamSession session)
    {
        Set<Long> candidateIds = new HashSet<>(session.candidatePersonIds());
        Map<String, Long> byRegistration = new HashMap<>();
        for (var student : people.listStudentsIncludingInactive())
        {
            if (candidateIds.contains(student.personId()))
            {
                byRegistration.put(student.registrationNumber().trim(), student.personId());
            }
        }
        return byRegistration;
    }

    private ExamSession session(UUID examSessionId)
    {
        ExamSession session = sessions.findById(examSessionId)
                .orElseThrow(() -> new InvalidResultException("Unknown exam session " + examSessionId));
        if (session.isCancelled())
        {
            throw new InvalidResultException("Cancelled exam session " + examSessionId);
        }
        return session;
    }
}
