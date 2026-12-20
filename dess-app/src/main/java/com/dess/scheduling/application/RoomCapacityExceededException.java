package com.dess.scheduling.application;

/**
 * @brief Thrown when a room holds fewer people than the booking needs.
 *
 * <p>It extends {@link IllegalArgumentException} because callers already treat a too small
 * room as invalid input. The fields let a page say which room is too small and by how much,
 * in the reader's language.</p>
 */
public class RoomCapacityExceededException extends IllegalArgumentException
{
    private final String roomCode;
    private final int capacity;
    private final int alreadyUsed;
    private final int required;

    /**
     * @param roomCode code of the room, shown to the user
     * @param capacity number of people the room holds
     * @param required number of people the booking needs
     */
    public RoomCapacityExceededException(String roomCode, int capacity, int required)
    {
        super("room capacity is insufficient: room " + roomCode + " holds " + capacity
                + ", " + required + " requested");
        this.roomCode = roomCode;
        this.capacity = capacity;
        this.alreadyUsed = 0;
        this.required = required;
    }

    /**
     * Shared exam room variant: overlapping exam sessions already use part of
     * the room, so the message names the places already taken as well.
     *
     * @param roomCode code of the room, shown to the user
     * @param capacity number of people the room holds
     * @param alreadyUsed places taken by overlapping exam sessions
     * @param required number of candidates requested for this session
     */
    public RoomCapacityExceededException(String roomCode, int capacity, int alreadyUsed,
                                         int required)
    {
        super("room capacity is insufficient: room " + roomCode + " holds " + capacity
                + ", " + alreadyUsed + " places already used by overlapping exam sessions, "
                + required + " candidates requested");
        this.roomCode = roomCode;
        this.capacity = capacity;
        this.alreadyUsed = alreadyUsed;
        this.required = required;
    }

    /** @return code of the room */
    public String roomCode()
    {
        return roomCode;
    }

    /** @return number of people the room holds */
    public int capacity()
    {
        return capacity;
    }

    /** @return places already used by overlapping exam sessions, 0 when not shared */
    public int alreadyUsed()
    {
        return alreadyUsed;
    }

    /** @return number of people the booking needs */
    public int required()
    {
        return required;
    }
}
