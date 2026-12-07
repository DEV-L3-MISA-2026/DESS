package com.dess.platform.web.view;

import java.util.List;

/** One assigned seat on the seating page. */
public final class SeatingRow
{
    private final int seatNumber;
    private final long personId;

    /**
     * @param seatNumber seat number in the room
     * @param personId candidate person id
     */
    public SeatingRow(int seatNumber, long personId)
    {
        this.seatNumber = seatNumber;
        this.personId = personId;
    }

    public int getSeatNumber()
    {
        return seatNumber;
    }

    public long getPersonId()
    {
        return personId;
    }
}
