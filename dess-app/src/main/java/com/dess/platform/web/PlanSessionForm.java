package com.dess.platform.web;

import com.dess.shared.i18n.Messages;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.UUID;

final class PlanSessionForm
{
    private final Map<String, String> values;
    private final Map<String, String> errors;
    private final UUID offeringId;
    private final UUID roomId;
    private final LocalDate date;
    private final LocalTime startsAt;
    private final LocalTime endsAt;

    private PlanSessionForm(Map<String, String> values, Map<String, String> errors,
            UUID offeringId, UUID roomId, LocalDate date, LocalTime startsAt,
            LocalTime endsAt)
    {
        this.values = Map.copyOf(values);
        this.errors = Map.copyOf(errors);
        this.offeringId = offeringId;
        this.roomId = roomId;
        this.date = date;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    static PlanSessionForm from(Map<String, String> values)
    {
        Map<String, String> errors = Web.errors();
        UUID offeringId = parseUuid(values, "offeringId", "scheduling.planRequiredOffering",
                "scheduling.planInvalidOffering", errors);
        UUID roomId = parseUuid(values, "roomId", "scheduling.planRequiredRoom",
                "scheduling.planInvalidRoom", errors);
        LocalDate date = parseDate(values, errors);
        LocalTime startsAt = parseTime(values, "startsAt", "scheduling.planInvalidStart", errors);
        LocalTime endsAt = parseTime(values, "endsAt", "scheduling.planInvalidEnd", errors);

        if (startsAt != null && endsAt != null && !endsAt.isAfter(startsAt))
        {
            errors.put("endsAt", Messages.get("scheduling.planEndAfterStart"));
        }

        return new PlanSessionForm(values, errors, offeringId, roomId, date, startsAt, endsAt);
    }

    boolean isValid()
    {
        return errors.isEmpty();
    }

    Map<String, String> values()
    {
        return values;
    }

    Map<String, String> errors()
    {
        return errors;
    }

    UUID offeringId()
    {
        return offeringId;
    }

    UUID roomId()
    {
        return roomId;
    }

    LocalDate date()
    {
        return date;
    }

    LocalTime startsAt()
    {
        return startsAt;
    }

    LocalTime endsAt()
    {
        return endsAt;
    }

    private static UUID parseUuid(Map<String, String> values, String name,
            String requiredMessage, String invalidMessage, Map<String, String> errors)
    {
        String value = values.getOrDefault(name, "");
        if (value.isBlank())
        {
            errors.put(name, Messages.get(requiredMessage));
            return null;
        }

        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put(name, Messages.get(invalidMessage));
            return null;
        }
    }

    private static LocalDate parseDate(Map<String, String> values,
            Map<String, String> errors)
    {
        String value = values.getOrDefault("date", "");
        if (value.isBlank())
        {
            errors.put("date", Messages.get("scheduling.planInvalidDate"));
            return null;
        }

        try
        {
            return LocalDate.parse(value);
        }
        catch (DateTimeParseException exception)
        {
            errors.put("date", Messages.get("scheduling.planInvalidDate"));
            return null;
        }
    }

    private static LocalTime parseTime(Map<String, String> values, String name,
            String invalidMessage, Map<String, String> errors)
    {
        String value = values.getOrDefault(name, "");
        if (value.isBlank())
        {
            errors.put(name, Messages.get(invalidMessage));
            return null;
        }

        try
        {
            return LocalTime.parse(value);
        }
        catch (DateTimeParseException exception)
        {
            errors.put(name, Messages.get(invalidMessage));
            return null;
        }
    }
}