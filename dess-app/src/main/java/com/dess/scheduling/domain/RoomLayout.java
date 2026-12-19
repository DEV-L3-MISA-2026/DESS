package com.dess.scheduling.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * @brief Physical seat architecture of a room, when it is known.
 *
 * <p>A layout is optional. A room without a configured layout uses a
 * simple default grid derived from its capacity, so a single session in
 * an ordinary room stays simple. A configured layout can describe
 * irregular rows, for example {@code 6,8,8,6}, aisles after chosen
 * columns and blocked seat numbers. Seat numbers run row by row, from
 * the board to the back of the room. Blocked seats keep their number,
 * which keeps printed plans stable when a seat is taken out of use.</p>
 */
public record RoomLayout(
        List<Integer> rowLengths,
        Set<Integer> aisleAfterColumns,
        Set<Integer> blockedSeats,
        boolean configured)
{
    public RoomLayout
    {
        Objects.requireNonNull(rowLengths, "rowLengths are required");
        Objects.requireNonNull(aisleAfterColumns, "aisleAfterColumns are required");
        Objects.requireNonNull(blockedSeats, "blockedSeats are required");
        if (rowLengths.isEmpty() || rowLengths.stream().anyMatch(length -> length == null || length <= 0))
        {
            throw new IllegalArgumentException("every row must contain at least one seat");
        }
        if (rowLengths.size() > 100 || rowLengths.stream().anyMatch(length -> length > 100))
        {
            throw new IllegalArgumentException("room layout is too large");
        }
        rowLengths = List.copyOf(rowLengths);
        aisleAfterColumns = Set.copyOf(new TreeSet<>(aisleAfterColumns));
        blockedSeats = Set.copyOf(new TreeSet<>(blockedSeats));
        int columns = rowLengths.stream().mapToInt(Integer::intValue).max().orElse(0);
        if (aisleAfterColumns.stream().anyMatch(column -> column == null || column < 1 || column >= columns))
        {
            throw new IllegalArgumentException("an aisle must be inside the room");
        }
        int total = rowLengths.stream().mapToInt(Integer::intValue).sum();
        if (blockedSeats.stream().anyMatch(seat -> seat == null || seat < 1 || seat > total))
        {
            throw new IllegalArgumentException("a blocked seat must exist in the room");
        }
        if (total - blockedSeats.size() <= 0)
        {
            throw new IllegalArgumentException("the room must keep at least one usable seat");
        }
    }

    /** A configured layout with irregular rows. */
    public static RoomLayout configured(List<Integer> rowLengths,
                                        Set<Integer> aisleAfterColumns,
                                        Set<Integer> blockedSeats)
    {
        return new RoomLayout(rowLengths, aisleAfterColumns, blockedSeats, true);
    }

    /** A configured rectangular layout. */
    public static RoomLayout rectangular(int rows, int columns,
                                         Set<Integer> aisleAfterColumns,
                                         Set<Integer> blockedSeats)
    {
        if (rows <= 0 || columns <= 0)
        {
            throw new IllegalArgumentException("rows and columns must be greater than zero");
        }
        List<Integer> lengths = new ArrayList<>();
        for (int row = 0; row < rows; row++)
        {
            lengths.add(columns);
        }
        return configured(lengths, aisleAfterColumns, blockedSeats);
    }

    /**
     * Simple default grid for a room whose real architecture is not yet
     * known. The last row only holds the remaining seats.
     */
    public static RoomLayout defaultForCapacity(int capacity)
    {
        if (capacity <= 0)
        {
            throw new IllegalArgumentException("capacity must be greater than zero");
        }
        int columns = capacity <= 24 ? 4 : capacity <= 60 ? 6 : capacity <= 120 ? 8 : 10;
        columns = Math.min(columns, capacity);
        List<Integer> lengths = new ArrayList<>();
        int remaining = capacity;
        while (remaining > 0)
        {
            int length = Math.min(columns, remaining);
            lengths.add(length);
            remaining -= length;
        }
        Set<Integer> aisles = columns >= 6 ? Set.of(columns / 2) : Set.of();
        return new RoomLayout(lengths, aisles, Set.of(), false);
    }

    public int rows()
    {
        return rowLengths.size();
    }

    public int columns()
    {
        return rowLengths.stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    public int totalSeats()
    {
        return rowLengths.stream().mapToInt(Integer::intValue).sum();
    }

    public int usableSeats()
    {
        return totalSeats() - blockedSeats.size();
    }

    public boolean containsSeat(int seatNumber)
    {
        return seatNumber >= 1 && seatNumber <= totalSeats();
    }

    public boolean isBlocked(int seatNumber)
    {
        return blockedSeats.contains(seatNumber);
    }

    public boolean isUsable(int seatNumber)
    {
        return containsSeat(seatNumber) && !isBlocked(seatNumber);
    }

    /** One physical seat position, row and column are 1-based. */
    public record SeatPosition(int seatNumber, int row, int column)
    {
    }

    public List<SeatPosition> positions()
    {
        List<SeatPosition> positions = new ArrayList<>();
        int seat = 1;
        for (int row = 1; row <= rowLengths.size(); row++)
        {
            for (int column = 1; column <= rowLengths.get(row - 1); column++)
            {
                positions.add(new SeatPosition(seat++, row, column));
            }
        }
        return List.copyOf(positions);
    }

    public SeatPosition positionOf(int seatNumber)
    {
        if (!containsSeat(seatNumber))
        {
            throw new IllegalArgumentException("seat " + seatNumber + " does not exist in this room");
        }
        int remaining = seatNumber;
        for (int row = 1; row <= rowLengths.size(); row++)
        {
            int length = rowLengths.get(row - 1);
            if (remaining <= length)
            {
                return new SeatPosition(seatNumber, row, remaining);
            }
            remaining -= length;
        }
        throw new IllegalArgumentException("seat " + seatNumber + " does not exist in this room");
    }

    /**
     * True when two seats touch directly. An aisle between two columns
     * means the seats on either side are not direct neighbours.
     */
    public boolean areNeighbours(int firstSeat, int secondSeat)
    {
        if (!containsSeat(firstSeat) || !containsSeat(secondSeat) || firstSeat == secondSeat)
        {
            return false;
        }
        SeatPosition first = positionOf(firstSeat);
        SeatPosition second = positionOf(secondSeat);
        if (first.row() == second.row())
        {
            int left = Math.min(first.column(), second.column());
            int right = Math.max(first.column(), second.column());
            return right - left == 1 && !aisleAfterColumns.contains(left);
        }
        return Math.abs(first.row() - second.row()) == 1 && first.column() == second.column();
    }

    /** Parses {@code 6,8,8,6}; blank input returns an empty list. */
    public static List<Integer> parseRowLengths(String value)
    {
        return parseNumbers(value);
    }

    /** Parses {@code 3,6}; blank input returns an empty set. */
    public static Set<Integer> parseNumberSet(String value)
    {
        return new TreeSet<>(parseNumbers(value));
    }

    private static List<Integer> parseNumbers(String value)
    {
        if (value == null || value.isBlank())
        {
            return List.of();
        }
        List<Integer> numbers = new ArrayList<>();
        for (String part : value.split("[,;\\s]+"))
        {
            if (part.isBlank())
            {
                continue;
            }
            try
            {
                numbers.add(Integer.parseInt(part.trim()));
            }
            catch (NumberFormatException exception)
            {
                throw new IllegalArgumentException("invalid room layout number: " + part);
            }
        }
        return List.copyOf(numbers);
    }

    public String rowLengthsText()
    {
        return join(rowLengths);
    }

    public String aisleAfterColumnsText()
    {
        return join(new TreeSet<>(aisleAfterColumns));
    }

    public String blockedSeatsText()
    {
        return join(new TreeSet<>(blockedSeats));
    }

    private static String join(Iterable<Integer> values)
    {
        List<String> parts = new ArrayList<>();
        values.forEach(value -> parts.add(String.valueOf(value)));
        return String.join(",", parts);
    }
}
