package com.dess.institution.application.impl;

import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.InstitutionInfo;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.application.ValidationReport;
import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.exception.InstitutionException;
import com.dess.institution.exception.ValidationException;
import com.dess.institution.validation.InstitutionValidator;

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
