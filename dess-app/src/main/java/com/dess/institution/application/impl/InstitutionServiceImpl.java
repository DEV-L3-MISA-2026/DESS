package com.dess.institution.application.impl;

import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.ConfigVersion;
import com.dess.institution.application.ImportPreview;
import com.dess.institution.application.ImportProblem;
import com.dess.institution.application.InstitutionInfo;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.application.ValidationReport;
import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.exception.InstitutionException;
import com.dess.institution.exception.MalformedXmlException;
import com.dess.institution.exception.NotFoundException;
import com.dess.institution.exception.SchemaViolationException;
import com.dess.institution.exception.XmlIssue;
import com.dess.institution.exception.ValidationException;
import com.dess.institution.validation.InstitutionValidator;
import com.dess.institution.validation.RuleViolation;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief Default implementation of {@link InstitutionService}.
 *
 * <p>This service exposes the institution information and the configuration lifecycle. Writes are
 * delegated to {@link ConfigurationHolder}, which validates and persists every new state.</p>
 */
public final class InstitutionServiceImpl implements InstitutionService
{
    /**
     * Largest accepted import, so a mistaken upload cannot fill the memory.
     */
    static final int MAX_IMPORT_BYTES = 2 * 1024 * 1024;

    private final ConfigurationHolder holder;

    /**
     * Creates the service.
     *
     * @param holder configuration holder shared by the module
     * @throws NullPointerException if {@code holder} is {@code null}
     */
    public InstitutionServiceImpl(ConfigurationHolder holder)
    {
        this.holder = Objects.requireNonNull(holder, "holder");
    }

    @Override
    public ConfigurationStatus getStatus()
    {
        return holder.isInitialized()
            ? ConfigurationStatus.READY
            : ConfigurationStatus.NOT_INITIALIZED;
    }

    @Override
    public InstitutionInfo initialize(String code, String name, String description)
    {
        InstitutionConfig configuration = InstitutionConfig.empty(
            UUID.randomUUID().toString(),
            code,
            name,
            description
        );

        holder.initialize(configuration);

        return toInfo(configuration);
    }

    @Override
    public InstitutionConfig getConfig()
    {
        return holder.current();
    }

    @Override
    public InstitutionInfo getInfo()
    {
        return toInfo(holder.current());
    }

    @Override
    public InstitutionInfo updateInfo(String code, String name, String description)
    {
        return holder.update(configuration ->
        {
            InstitutionConfig updated = configuration.withInfo(code, name, description);

            return new ConfigurationHolder.Change<>(updated, toInfo(updated));
        });
    }

    @Override
    public ValidationReport check()
    {
        return new ValidationReport(InstitutionValidator.validate(holder.current()));
    }

    @Override
    public void reload()
    {
        holder.load();
    }

    @Override
    public byte[] exportXml()
    {
        InstitutionConfig current = holder.current();
        List<String> errors = InstitutionValidator.validate(current);

        if (!errors.isEmpty())
        {
            throw new ValidationException(prefixed("Export cancelled: the configuration is invalid", errors));
        }

        byte[] xml = holder.persistence().serialize(current);
        InstitutionConfig reread;

        try
        {
            reread = holder.persistence().parse(xml, "exported XML");
        }
        catch (InstitutionException e)
        {
            throw new ValidationException("Export cancelled: the produced XML cannot be read back: "
                                          + e.getMessage());
        }

        ConfigurationDiff diff = ConfigurationDiff.between(current, reread);

        if (!diff.isEmpty())
        {
            throw new ValidationException("Export cancelled: the produced XML would lose data ("
                                          + diff.summary() + ")");
        }

        return xml;
    }

    @Override
    public ImportPreview previewImport(byte[] xml, String sourceName)
    {
        return preview(xml, sourceName).preview();
    }

    @Override
    public ImportPreview applyImport(byte[] xml, String sourceName)
    {
        Checked checked = preview(xml, sourceName);

        if (!checked.preview().valid())
        {
            throw new ValidationException(checked.preview()
                                                 .problems()
                                                 .stream()
                                                 .map(problem -> (problem.position().isEmpty()
                                                     ? "" : problem.position() + ": ") + problem.message())
                                                 .toList());
        }

        holder.replace(checked.config());

        return checked.preview();
    }

    @Override
    public List<ConfigVersion> versions()
    {
        return holder.persistence().versions();
    }

    @Override
    public ConfigurationDiff previewVersion(String versionId)
    {
        return ConfigurationDiff.between(holder.current(), version(versionId));
    }

    @Override
    public ConfigurationDiff restoreVersion(String versionId)
    {
        InstitutionConfig restored = version(versionId);
        ConfigurationDiff diff = ConfigurationDiff.between(holder.current(), restored);
        holder.replace(restored);

        return diff;
    }

    @Override
    public InstitutionConfig readXml(byte[] xml, String sourceName)
    {
        return holder.persistence().parse(xml, sourceName == null ? "XML" : sourceName);
    }

    @Override
    public ValidationReport validate(InstitutionConfig candidate)
    {
        return new ValidationReport(InstitutionValidator.validate(Objects.requireNonNull(candidate, "candidate")));
    }

    @Override
    public ConfigurationDiff replace(InstitutionConfig candidate)
    {
        Objects.requireNonNull(candidate, "candidate");
        InstitutionConfig base = holder.currentIfAny()
                                       .orElse(InstitutionConfig.empty(candidate.id(), "", "", null));
        ConfigurationDiff diff = ConfigurationDiff.between(base, candidate);
        holder.replace(candidate);

        return diff;
    }

    private InstitutionConfig version(String versionId)
    {
        return holder.persistence()
                     .loadVersion(versionId)
                     .orElseThrow(() -> new NotFoundException("Version not found: " + versionId));
    }

    /**
     * @brief A report together with the parsed configuration, when there is one.
     */
    private record Checked(ImportPreview preview, InstitutionConfig config)
    {
    }

    private Checked preview(byte[] xml, String sourceName)
    {
        String name = sourceName == null || sourceName.isBlank() ? "uploaded file" : sourceName;

        if (xml == null || xml.length == 0)
        {
            return failed(name, new ImportProblem(ImportProblem.Kind.XML, 0, 0, "empty-file", "",
                                                  "The file is empty."));
        }

        if (xml.length > MAX_IMPORT_BYTES)
        {
            return failed(name, new ImportProblem(ImportProblem.Kind.XML, 0, 0, "file-size", "",
                                                  "The file is larger than " + MAX_IMPORT_BYTES / 1024 + " KB."));
        }

        InstitutionConfig incoming;

        try
        {
            incoming = holder.persistence().parse(xml, name);
        }
        catch (MalformedXmlException e)
        {
            XmlIssue issue = e.getIssue();

            return failed(name, new ImportProblem(ImportProblem.Kind.XML, issue.line(), issue.column(),
                                                  issue.rule(), "", issue.message()));
        }
        catch (SchemaViolationException e)
        {
            List<ImportProblem> problems = e.getIssues()
                                            .stream()
                                            .map(issue -> new ImportProblem(ImportProblem.Kind.SCHEMA, issue.line(),
                                                                            issue.column(), issue.rule(), "",
                                                                            issue.message()))
                                            .toList();

            return new Checked(new ImportPreview(name, problems, null, null), null);
        }

        XmlPositions positions = new XmlPositions(new String(xml, StandardCharsets.UTF_8));
        List<ImportProblem> problems = new ArrayList<>();

        for (RuleViolation violation : InstitutionValidator.validateDetailed(incoming))
        {
            int[] position = positions.of(violation.subject());
            problems.add(new ImportProblem(ImportProblem.Kind.RULE, position[0], position[1], violation.rule(),
                                           violation.subject(), violation.message()));
        }

        // Before initialization, everything in the file is new.
        InstitutionConfig base = holder.currentIfAny()
                                       .orElse(InstitutionConfig.empty(incoming.id(), "", "", null));

        return new Checked(new ImportPreview(name, problems, toInfo(incoming),
                                             ConfigurationDiff.between(base, incoming)),
                           incoming);
    }

    private static Checked failed(String name, ImportProblem problem)
    {
        return new Checked(new ImportPreview(name, List.of(problem), null, null), null);
    }

    private static List<String> prefixed(String title, List<String> errors)
    {
        List<String> messages = new ArrayList<>();
        messages.add(title);
        messages.addAll(errors);

        return messages;
    }

    private static InstitutionInfo toInfo(InstitutionConfig configuration)
    {
        return new InstitutionInfo(
            configuration.id(),
            configuration.code(),
            configuration.name(),
            configuration.description()
        );
    }
}
