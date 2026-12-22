package com.dess.platform.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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
 * <p>Open to every account with {@code assessment:read}. The version is chosen with
 * a GET parameter, so a page of averages can be bookmarked and reloaded. An account
 * with {@code assessment:write} (admin or professor, DEC-4) also chooses, here, how
 * retakes count in this program's average — one of three rules, per program.</p>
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

    /**
     * @brief Renders the program averages for the chosen version after checking assessment:read, with version options and rows sorted by student name; sends 404 for an unknown version.
     * @param request HTTP request carrying the chosen programVersionId
     * @param response HTTP response receiving the rendered view, error or redirect
     */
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
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE);
        String rule = chosen == null ? "BEST" : retakeRuleOf(chosen);
        Views.render(request, response, new ProgramAveragesView(options, chosen != null, rows,
                canWrite, retakeOptions(rule), chosen));
    }

    /**
     * @brief Updates the program's retake rule after checking assessment:write and validating the version and rule; flashes the outcome and redirects back to the averages page, or sends 404 for an unknown version.
     * @param request HTTP request carrying programVersionId and retakeRule
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        Long chosen = versionId(Web.param(request, VERSION_PARAMETER));
        if (chosen == null || programService.findVersion(chosen).isEmpty())
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("averages.unknownVersion"));
            return;
        }

        String rule = Web.param(request, "retakeRule").trim().toUpperCase(Locale.ROOT);
        if (!List.of("BEST", "REPLACE", "AVERAGE").contains(rule))
        {
            Web.flash(request, "error", Messages.get("averages.retakeInvalid"));
            Web.redirect(request, response, "/app/results/averages?programVersionId=" + chosen);
            return;
        }

        long programId = programService.findVersion(chosen).orElseThrow().programId();
        programService.updateRetakeRule(programId, rule);
        Web.flash(request, "success", Messages.get("averages.retakeUpdated"));
        Web.redirect(request, response, "/app/results/averages?programVersionId=" + chosen);
    }

    /** The retake rule chosen for the program of this version, BEST when nothing is stored. */
    private String retakeRuleOf(long versionId)
    {
        return programService.findVersion(versionId)
                .flatMap(version -> programService.listAll().stream()
                        .filter(program -> program.id() != null
                                && program.id().equals(version.programId()))
                        .findFirst())
                .map(program -> program.retakeRuleCode() == null ? "BEST" : program.retakeRuleCode())
                .orElse("BEST");
    }

    /** The three rules shown to the professor, the program's current one selected. */
    private static List<Option> retakeOptions(String current)
    {
        return List.of(
                Option.of("BEST", Messages.get("averages.retakeBest"), "BEST".equals(current)),
                Option.of("REPLACE", Messages.get("averages.retakeReplace"), "REPLACE".equals(current)),
                Option.of("AVERAGE", Messages.get("averages.retakeAverage"), "AVERAGE".equals(current)));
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

    /**
     * @brief Builds the version dropdown options: a placeholder followed by every program version, programs sorted by name, with the chosen version selected.
     * @param chosen selected version identifier, or null
     * @return the dropdown options
     */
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

    /**
     * @brief Returns the trimmed full name of a person, or a localized fallback containing the person identifier when the person is missing or the name is blank.
     * @param personId person identifier
     * @return the display name
     */
    private String studentName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isEmpty())
                .orElse(Messages.get("results.entry.person", personId));
    }
}
