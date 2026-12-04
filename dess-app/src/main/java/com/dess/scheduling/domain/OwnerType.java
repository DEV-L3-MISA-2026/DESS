package com.dess.scheduling.domain;

/**
 * Frozen set of owner types that a booking can belong to.
 *
 * <p>SESSION is a teaching session, owned by the academic module.
 * EXAM_SESSION is an exam session, owned by the assessment module.
 * No other owner type is part of the frozen booking contract. A new
 * type needs an agreement between the scheduling owners and the
 * module that will own the bookings before it is added.</p>
 */
public enum OwnerType
{
    SESSION,
    EXAM_SESSION;

    /**
     * Returns the owner type with the given name.
     *
     * @param value the owner type name, for example "SESSION"
     * @return the matching owner type
     * @throws IllegalArgumentException when the name is not a known owner type
     */
    public static OwnerType parse(String value)
    {
        for (OwnerType type : values())
        {
            if (type.name().equals(value))
            {
                return type;
            }
        }
        throw new IllegalArgumentException("unknown owner type: " + value);
    }
}
