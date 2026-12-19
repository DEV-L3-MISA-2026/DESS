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

    /** @return number of people the booking needs */
    public int required()
    {
        return required;
    }
}
