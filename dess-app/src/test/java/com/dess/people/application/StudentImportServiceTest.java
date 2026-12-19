package com.dess.people.application;

import com.dess.people.application.impl.StudentImportServiceImpl;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.people.exception.DuplicateEmailException;
import com.dess.people.exception.StudentImportFailedException;
import com.dess.shared.i18n.Messages;
import com.dess.shared.text.XlsxFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the student import from CSV, XLSX and XML (task PPL-1): every line is checked by the people rules and
 * nothing is created unless the whole file is valid.
 */
class StudentImportServiceTest
{
    private FakePeople people;
    private StudentImportService service;

    @BeforeEach
    void setUp()
    {
        Messages.use(Locale.ENGLISH);
        people = new FakePeople();
        service = new StudentImportServiceImpl(people);
    }

    @AfterEach
    void tearDown()
    {
        Messages.clear();
    }

    @Test
    void validFileCreatesEveryStudent()
    {
        StudentImportReport report = service.importStudents(bytes("""
                nom;prenom;email;matricule
                Rakoto;Hery;hery@example.org;2026-0001
                Rabe;Soa;soa@example.org;2026-0002
                """));

        assertTrue(report.imported());
        assertEquals(2, report.lines().size());
        assertEquals(List.of("2026-0001", "2026-0002"), people.createdRegistrations());
        assertEquals(2, report.lines().get(0).lineNumber());
        assertEquals("Hery Rakoto", report.lines().get(0).displayName());
    }

    @Test
    void oneWrongLineCreatesNothingAndExplainsWhy()
    {
        StudentImportReport report = service.importStudents(bytes("""
                nom;prenom;email;matricule
                Rakoto;Hery;hery@example.org;2026-0001
                Rabe;;not-an-email;2026-0002
                """));

        assertFalse(report.imported());
        assertTrue(people.createdRegistrations().isEmpty());
        assertEquals(1, report.acceptedCount());
        assertEquals(1, report.refusedCount());
        StudentImportLine refused = report.lines().get(1);
        assertEquals(3, refused.lineNumber());
        assertTrue(refused.problems().contains("Enter the first name."), refused.problems().toString());
        assertTrue(refused.problems().contains("Enter a valid email address."), refused.problems().toString());
    }

    @Test
    void duplicateInsideTheFileNamesTheFirstLine()
    {
        StudentImportReport report = service.check(bytes("""
                lastName,firstName,email,registrationNumber
                Rakoto,Hery,hery@example.org,2026-0001
                Rabe,Soa,HERY@example.org,2026-0001
                """));

        List<String> problems = report.lines().get(1).problems();
        assertTrue(problems.contains("Same email address as line 2."), problems.toString());
        assertTrue(problems.contains("Same registration number as line 2."), problems.toString());
        assertTrue(report.lines().get(0).accepted());
    }

    @Test
    void existingStudentIsRefusedInsteadOfDuplicated()
    {
        people.existing("taken@example.org", "2025-0099");

        StudentImportReport report = service.importStudents(bytes("""
                nom;prenom;email;matricule
                Rakoto;Hery;taken@example.org;2026-0001
                Rabe;Soa;soa@example.org;2025-0099
                """));

        assertFalse(report.imported());
        assertTrue(people.createdRegistrations().isEmpty());
        assertTrue(report.lines().get(0).problems().get(0).contains("already used"));
        assertTrue(report.lines().get(1).problems().get(0).contains("already used"));
    }

    @Test
    void checkOnlyNeverCreates()
    {
        StudentImportReport report = service.check(bytes("""
                nom;prenom;email;matricule
                Rakoto;Hery;hery@example.org;2026-0001
                """));

        assertTrue(report.valid());
        assertFalse(report.imported());
        assertTrue(people.createdRegistrations().isEmpty());
    }

    @Test
    void missingAndUnknownColumnsAreFileProblems()
    {
        StudentImportReport report = service.check(bytes("""
                nom;prenom;courriel;groupe
                Rakoto;Hery;hery@example.org;L1
                """));

        assertFalse(report.valid());
        assertTrue(report.lines().isEmpty());
        assertTrue(report.fileProblems().contains("Unknown column \"groupe\"."),
                report.fileProblems().toString());
        assertTrue(report.fileProblems().contains(
                "The column for the registration number is missing."),
                report.fileProblems().toString());
    }

    @Test
    void emptyFileAndHeaderOnlyFileAreRefused()
    {
        assertEquals(List.of("The file is empty."), service.check(new byte[0]).fileProblems());
        assertEquals(List.of("The file has a header line but no student line."),
                service.check(bytes("nom;prenom;email;matricule\n\n")).fileProblems());
    }

    @Test
    void excelFileWithAccentsQuotesAndCrLfIsRead()
    {
        String csv = "Nom;Prénom;E-mail;Matricule\r\n"
                + "\"N'Guessan; Jr\";Éloïse;eloise@example.org;2026-0003\r\n";
        byte[] windows = csv.getBytes(Charset.forName("windows-1252"));

        StudentImportReport report = service.importStudents(windows);

        assertTrue(report.imported(), report.toString());
        StudentImportLine line = report.lines().get(0);
        assertEquals("N'Guessan; Jr", line.lastName());
        assertEquals("Éloïse", line.firstName());
    }

    @Test
    void utf8ByteOrderMarkAndQuotedLineBreakKeepLineNumbers()
    {
        StudentImportReport report = service.check(bytes("\uFEFFnom,prenom,email,matricule\n"
                + "\"Rakoto\nBis\",Hery,hery@example.org,2026-0001\n"
                + "Rabe,Soa,bad,2026-0002\n"));

        assertEquals(2, report.lines().get(0).lineNumber());
        assertEquals(4, report.lines().get(1).lineNumber());
        assertFalse(report.lines().get(1).accepted());
    }

    @Test
    void lineWithTooManyValuesIsRefused()
    {
        StudentImportReport report = service.check(bytes("""
                nom;prenom;email;matricule
                Rakoto;Hery;hery@example.org;2026-0001;extra
                """));

        assertEquals(List.of("This line has 5 values but the header has 4 columns."),
                report.lines().get(0).problems());
    }

    @Test
    void saveFailureAfterTheCheckReportsTheLine()
    {
        people.failOn("2026-0002");

        StudentImportFailedException failure = assertThrows(StudentImportFailedException.class,
                () -> service.importStudents(bytes("""
                        nom;prenom;email;matricule
                        Rakoto;Hery;hery@example.org;2026-0001
                        Rabe;Soa;soa@example.org;2026-0002
                        """)));

        assertEquals(3, failure.getLineNumber());
    }

    @Test
    void excelWorkbookCreatesEveryStudent()
    {
        byte[] workbook = XlsxFixture.workbook(List.of(
                List.of("Matricule", "Nom", "Prénom", "E-mail"),
                List.of("20260001", "Rakoto", "Héry", "hery@example.org"),
                List.of("", "", "", ""),
                List.of("2026-0002", "Rabe", "Soa", "soa@example.org")));

        StudentImportReport report = service.importStudents(workbook);

        assertTrue(report.imported(), report.toString());
        assertEquals(List.of("20260001", "2026-0002"), people.createdRegistrations());
        assertEquals(List.of(2, 4), report.lines().stream().map(StudentImportLine::lineNumber)
                .toList());
    }

    @Test
    void wrongRowOfAnExcelWorkbookCreatesNothing()
    {
        byte[] workbook = XlsxFixture.workbook(List.of(
                List.of("nom", "prenom", "email", "matricule"),
                List.of("Rakoto", "Hery", "hery@example.org", "2026-0001"),
                List.of("Rabe", "Soa", "not-an-email", "2026-0002")));

        StudentImportReport report = service.importStudents(workbook);

        assertFalse(report.imported());
        assertTrue(people.createdRegistrations().isEmpty());
        assertEquals(3, report.lines().get(1).lineNumber());
        assertEquals(List.of("Enter a valid email address."), report.lines().get(1).problems());
    }

    @Test
    void xmlFileCreatesEveryStudent()
    {
        StudentImportReport report = service.importStudents(bytes("""
                <?xml version="1.0" encoding="UTF-8"?>
                <students>
                  <student registrationNumber="2026-0001">
                    <lastName>Rakoto</lastName>
                    <firstName>Hery</firstName>
                    <email>hery@example.org</email>
                  </student>
                  <student registrationNumber="2026-0002">
                    <lastName>Rabe</lastName>
                    <firstName>Soa</firstName>
                    <email>soa@example.org</email>
                  </student>
                </students>
                """));

        assertTrue(report.imported(), report.toString());
        assertEquals(List.of("2026-0001", "2026-0002"), people.createdRegistrations());
        assertEquals(3, report.lines().get(0).lineNumber());
    }

    @Test
    void xmlRecordWithAMissingFieldNamesItsLine()
    {
        StudentImportReport report = service.check(bytes("""
                <etudiants>
                  <etudiant><nom>Rakoto</nom><prenom>Hery</prenom><email>hery@example.org</email><matricule>2026-0001</matricule></etudiant>
                  <etudiant><nom>Rabe</nom><email>soa@example.org</email><matricule>2026-0002</matricule></etudiant>
                </etudiants>
                """));

        assertFalse(report.valid());
        assertEquals(3, report.lines().get(1).lineNumber());
        assertEquals(List.of("Enter the first name."), report.lines().get(1).problems());
    }

    @Test
    void unreadableWorkbookAndMalformedXmlAreFileProblems()
    {
        assertTrue(service.check(bytes("PK\u0003\u0004broken")).fileProblems().get(0)
                .startsWith("The Excel file (.xlsx) cannot be read."));
        assertEquals(List.of("The XML file is not well formed (line 2)."),
                service.check(bytes("<etudiants>\n<etudiant></etudiants>")).fileProblems());
    }

    private static byte[] bytes(String text)
    {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    /** People service that keeps students in memory and can fail on one registration. */
    private static final class FakePeople implements PeopleService
    {
        private final List<Person> persons = new ArrayList<>();
        private final List<StudentProfile> students = new ArrayList<>();
        private final List<String> created = new ArrayList<>();
        private String failingRegistration;

        void existing(String email, String registration)
        {
            long id = persons.size() + 1L;
            persons.add(new Person(id, email, "Existing", "Person", true));
            students.add(new StudentProfile(id, registration));
        }

        void failOn(String registration)
        {
            failingRegistration = registration;
        }

        List<String> createdRegistrations()
        {
            return created;
        }

        @Override
        public StudentProfile createStudent(CreateStudentCommand command)
        {
            if (command.registrationNumber().equals(failingRegistration))
            {
                throw new DuplicateEmailException(command.email());
            }
            created.add(command.registrationNumber());
            long id = persons.size() + 1L;
            persons.add(new Person(id, command.email(), command.lastName(), command.firstName(), true));
            StudentProfile profile = new StudentProfile(id, command.registrationNumber());
            students.add(profile);
            return profile;
        }

        @Override
        public TeacherProfile createTeacher(CreateTeacherCommand command)
        {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Person> findById(long id)
        {
            return persons.stream().filter(person -> person.id() == id).findFirst();
        }

        @Override
        public Optional<Person> findByEmail(String email)
        {
            return persons.stream().filter(person -> person.email().equalsIgnoreCase(email))
                    .findFirst();
        }

        @Override
        public List<StudentProfile> listStudents()
        {
            return List.copyOf(students);
        }

        @Override
        public boolean teacherExists(long id)
        {
            return false;
        }

        @Override
        public boolean studentExists(long id)
        {
            return findById(id).isPresent();
        }
    }
}
