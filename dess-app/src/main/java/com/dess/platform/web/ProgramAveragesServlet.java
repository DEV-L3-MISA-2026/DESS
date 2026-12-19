package com.dess.platform.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.academic.application.ProgramService;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.ProgramVersion;
import com.dess.assessment.application.ProgramAverage;
import com.dess.assessment.application.ProgramAverageService;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.ProgramAverageRow;
import com.dess.platform.web.view.ProgramAveragesView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * @brief Program averages page (ASM-1).
 *
 * <p>Read-only, open to every account with {@code assessment:read}. The version is chosen with
 * a GET parameter, so a page of averages can be bookmarked and reloaded.</p>
 */
@WebServlet("/app/results/averages")
public class ProgramAveragesServlet extends HttpServlet
{
    static final String VERSION_PARAMETER = "programVersionId";

    @Inject
    private ProgramService programService;

    @Inject
    private ProgramAverageService averageService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_READ))
        {
            return;
        }

        Long chosen = versionId(Web.param(request, VERSION_PARAMETER));
        List<Option> options = versionOptions(chosen);
        if (chosen != null && programService.findVersion(chosen).isEmpty())
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("averages.unknownVersion"));
            return;
        }

        List<ProgramAverageRow> rows = new ArrayList<>();
        if (chosen != null)
        {
            Map<Long, String> registrations = peopleService.listStudentsIncludingInactive().stream()
                    .collect(Collectors.toMap(StudentProfile::personId,
                            StudentProfile::registrationNumber, (first, second) -> first));
            for (ProgramAverage average : averageService.forProgramVersion(chosen))
            {
                long student = average.studentPersonId();
                rows.add(ProgramAverageRow.of(average, studentName(student),
                        registrations.getOrDefault(student, "")));
            }
            rows.sort(Comparator.comparing(ProgramAverageRow::getStudentName,
                    String.CASE_INSENSITIVE_ORDER));
        }
        Views.render(request, response, new ProgramAveragesView(options, chosen != null, rows));
    }

    /** A missing or unreadable id means "nothing chosen yet", not an error. */
    private static Long versionId(String raw)
    {
        if (raw.isEmpty())
        {
            return null;
        }
        try
        {
            long id = Long.parseLong(raw);
            return id > 0 ? id : null;
        }
        catch (NumberFormatException exception)
        {
            return null;
        }
    }

    private List<Option> versionOptions(Long chosen)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("averages.chooseVersion"), chosen == null));
        List<AcademicProgram> programs = new ArrayList<>(programService.listAll());
        programs.sort(Comparator.comparing(AcademicProgram::name, String.CASE_INSENSITIVE_ORDER));
        for (AcademicProgram program : programs)
        {
            for (ProgramVersion version : programService.listVersions(program.id()))
            {
                options.add(Option.of(String.valueOf(version.id()),
                        Messages.get("averages.versionOption", program.name(), version.code()),
                        version.id().equals(chosen)));
            }
        }
        return options;
    }

    private String studentName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isEmpty())
                .orElse(Messages.get("results.entry.person", personId));
    }
}
