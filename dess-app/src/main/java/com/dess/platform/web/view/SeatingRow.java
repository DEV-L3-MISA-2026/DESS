package com.dess.platform.web.view;

import java.util.List;

/** One assigned seat on the seating page. */
public final class SeatingRow
{
    private final int seatNumber;
    private final long personId;
    private final String candidateLabel;

    /**
     * @param seatNumber seat number in the room
     * @param personId candidate person id
     * @param candidateLabel display name of the candidate
     */
    public SeatingRow(int seatNumber, long personId, String candidateLabel)
    {
        this.seatNumber = seatNumber;
        this.personId = personId;
        this.candidateLabel = candidateLabel;
    }

    /** Compatibility for existing callers without a display name. */
    public SeatingRow(int seatNumber, long personId)
    {
        this(seatNumber, personId, "Person " + personId);
    }

    public int getSeatNumber()
    {
        return seatNumber;
    }

    public long getPersonId()
    {
        return personId;
    }

    public String getCandidateLabel()
    {
        return candidateLabel;
    }
}
