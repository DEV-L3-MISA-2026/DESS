package com.dess.people.application.impl;

import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.application.StudentImportLine;
import com.dess.people.application.StudentImportReport;
import com.dess.people.application.StudentImportService;
import com.dess.people.application.validation.StudentInputValidator;
import com.dess.people.exception.StudentImportFailedException;
import com.dess.people.exception.StudentValidationException;
import com.dess.shared.i18n.Messages;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Checks and imports a student CSV file through {@link PeopleService}.
 *
 * <p>The whole import runs in one transaction. A save that still fails after the check
 * (another user created the same student meanwhile) rolls every student of the file back.</p>
 */
@ApplicationScoped
@Transactional
public class StudentImportServiceImpl implements StudentImportService
{
    /** Keeps one upload to a size the page can show line by line. */
    public static final int MAX_LINES = 2000;

    private static final String FIRST_NAME = "firstName";
    private static final String LAST_NAME = "lastName";
    private static final String EMAIL = "email";
    private static final String REGISTRATION = "registrationNumber";
    private static final List<String> COLUMNS = List.of(LAST_NAME, FIRST_NAME, EMAIL, REGISTRATION);

    /** Header names accepted for each column, in lower case, without accents or spaces. */
    private static final Map<String, String> HEADER_ALIASES = headerAliases();

    private PeopleService peopleService;

    /** Required by CDI for the proxy. */
    protected StudentImportServiceImpl()
    {
    }

    /**
     * @param peopleService service that checks and creates each student
     */
    @Inject
    public StudentImportServiceImpl(PeopleService peopleService)
    {
        this.peopleService = peopleService;
    }

    @Override
    public StudentImportReport check(byte[] content)
    {
        String text = StudentCsvReader.decode(content);
        if (text.isBlank())
        {
            return fileProblem(Messages.get("studentImport.problem.empty"));
        }

        char separator = StudentCsvReader.separator(text);
        List<StudentCsvReader.CsvRecord> records = StudentCsvReader.parse(text, separator).stream()
                .filter(record -> !record.blank())
                .toList();

        Map<String, Integer> positions = new HashMap<>();
        List<String> headerProblems = readHeader(records.get(0), positions);
        if (!headerProblems.isEmpty())
        {
            return new StudentImportReport(List.of(), headerProblems, false);
        }

        List<StudentCsvReader.CsvRecord> rows = records.subList(1, records.size());
        if (rows.isEmpty())
        {
            return fileProblem(Messages.get("studentImport.problem.noStudent"));
        }
        if (rows.size() > MAX_LINES)
        {
            return fileProblem(Messages.get("studentImport.problem.tooManyLines", MAX_LINES));
        }

        return new StudentImportReport(checkRows(rows, positions, records.get(0).fields().size()),
                List.of(), false);
    }

    @Override
    public StudentImportReport importStudents(byte[] content)
    {
        StudentImportReport report = check(content);
        if (!report.valid())
        {
            return report;
        }

        for (StudentImportLine line : report.lines())
        {
            try
            {
                peopleService.createStudent(new CreateStudentCommand(
                        line.email(), line.lastName(), line.firstName(),
                        line.registrationNumber()));
            }
            catch (RuntimeException exception)
            {
                // Thrown out of the transaction so no student of the file is kept.
                throw new StudentImportFailedException(line.lineNumber(), exception);
            }
        }
        return report.withImported(true);
    }

    private List<String> readHeader(StudentCsvReader.CsvRecord header, Map<String, Integer> positions)
    {
        List<String> problems = new ArrayList<>();
        List<String> fields = header.fields();
        for (int i = 0; i < fields.size(); i++)
        {
            String name = fields.get(i).trim();
            if (name.isEmpty())
            {
                continue;
            }
            String column = HEADER_ALIASES.get(headerKey(name));
            if (column == null)
            {
                problems.add(Messages.get("studentImport.problem.unknownColumn", name));
            }
            else if (positions.putIfAbsent(column, i) != null)
            {
                problems.add(Messages.get("studentImport.problem.repeatedColumn", name));
            }
        }
        for (String column : COLUMNS)
        {
            if (!positions.containsKey(column))
            {
                problems.add(Messages.get("studentImport.problem.missingColumn",
                        Messages.get("studentImport.column." + column)));
            }
        }
        if (!problems.isEmpty())
        {
            problems.add(Messages.get("studentImport.problem.expectedHeader"));
        }
        return problems;
    }

    private List<StudentImportLine> checkRows(List<StudentCsvReader.CsvRecord> rows,
                                              Map<String, Integer> positions, int headerWidth)
    {
        Set<String> knownRegistrations = new HashSet<>();
        peopleService.listStudentsIncludingInactive()
                .forEach(student -> knownRegistrations.add(student.registrationNumber().trim()));

        Map<String, Integer> fileEmails = new HashMap<>();
        Map<String, Integer> fileRegistrations = new HashMap<>();
        List<StudentImportLine> lines = new ArrayList<>();

        for (StudentCsvReader.CsvRecord row : rows)
        {
            String firstName = field(row, positions, FIRST_NAME);
            String lastName = field(row, positions, LAST_NAME);
            String email = field(row, positions, EMAIL);
            String registration = field(row, positions, REGISTRATION);
            List<String> problems = new ArrayList<>();

            if (row.fields().size() > headerWidth)
            {
                problems.add(Messages.get("studentImport.problem.extraFields",
                        row.fields().size(), headerWidth));
            }
            problems.addAll(fieldProblems(firstName, lastName, email, registration));

            if (!email.isEmpty())
            {
                String normalized = email.toLowerCase(Locale.ROOT);
                Integer previous = fileEmails.putIfAbsent(normalized, row.lineNumber());
                if (previous != null)
                {
                    problems.add(Messages.get("studentImport.problem.sameEmailAs", previous));
                }
                else if (peopleService.findByEmail(normalized).isPresent())
                {
                    problems.add(Messages.get("people.duplicateEmail"));
                }
            }
            if (!registration.isEmpty())
            {
                Integer previous = fileRegistrations.putIfAbsent(registration, row.lineNumber());
                if (previous != null)
                {
                    problems.add(Messages.get("studentImport.problem.sameRegistrationAs", previous));
                }
                else if (knownRegistrations.contains(registration))
                {
                    problems.add(Messages.get("people.duplicateRegistration"));
                }
            }

            lines.add(new StudentImportLine(row.lineNumber(), firstName, lastName, email,
                    registration, problems));
        }
        return lines;
    }

    /**
     * Runs the student form checks and keeps every message, not only the first failing group.
     */
    private static List<String> fieldProblems(String firstName, String lastName, String email,
                                              String registration)
    {
        Map<String, String> errors = new LinkedHashMap<>();
        try
        {
            StudentInputValidator.validate(email, lastName, firstName);
        }
        catch (StudentValidationException exception)
        {
            errors.putAll(exception.getFieldErrors());
        }
        try
        {
            StudentInputValidator.validateRegistrationNumber(registration);
        }
        catch (StudentValidationException exception)
        {
            errors.putAll(exception.getFieldErrors());
        }
        return List.copyOf(errors.values());
    }

    private static String field(StudentCsvReader.CsvRecord row, Map<String, Integer> positions,
                                String column)
    {
        int index = positions.get(column);
        return index < row.fields().size() ? row.fields().get(index).trim() : "";
    }

    private static StudentImportReport fileProblem(String problem)
    {
        return new StudentImportReport(List.of(), List.of(problem), false);
    }

    private static String headerKey(String name)
    {
        String plain = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static Map<String, String> headerAliases()
    {
        Map<String, String> aliases = new HashMap<>();
        for (String name : List.of("firstname", "prenom", "givenname"))
        {
            aliases.put(name, FIRST_NAME);
        }
        for (String name : List.of("lastname", "nom", "surname", "familyname", "nomdefamille"))
        {
            aliases.put(name, LAST_NAME);
        }
        for (String name : List.of("email", "mail", "courriel", "adresseemail", "adressemail",
                "emailaddress"))
        {
            aliases.put(name, EMAIL);
        }
        for (String name : List.of("registrationnumber", "registration", "matricule",
                "numerodinscription", "numeroinscription", "studentnumber", "numeroetudiant"))
        {
            aliases.put(name, REGISTRATION);
        }
        return Map.copyOf(aliases);
    }
}
