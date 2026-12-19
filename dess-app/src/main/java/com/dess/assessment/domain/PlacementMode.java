package com.dess.assessment.domain;

/**
 * How candidates sit in one exam session.
 *
 * <p>{@code FREE} is the large amphitheatre case: the scan proves
 * presence, the student sits where they want, counters only.
 * {@code ASSIGNED} shows the proposed seat at scan time. In both
 * modes the professor can record the real seat on the day; presence
 * and seat stay separate informations.</p>
 */
public enum PlacementMode
{
    FREE,
    ASSIGNED
}
