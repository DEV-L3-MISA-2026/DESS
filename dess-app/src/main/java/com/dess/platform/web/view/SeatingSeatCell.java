package com.dess.platform.web.view;

/** One physical seat in the room plan. */
public final class SeatingSeatCell
{
    private final int seatNumber;
    private final int row;
    private final int column;
    private final int gridColumn;
    private final String state;
    private final String candidateLabel;
    private final String initials;
    private final String groupLabel;
    private final String sessionLabel;
    private final String sessionId;
    private final long personId;
    private final String source;
    private final int colorIndex;
    private final String ariaLabel;
    private final String searchText;

    public SeatingSeatCell(int seatNumber, int row, int column, int gridColumn, String state,
                           String candidateLabel, String initials, String groupLabel,
                           String sessionLabel, String sessionId, long personId, String source,
                           int colorIndex, String ariaLabel, String searchText)
    {
        this.seatNumber = seatNumber;
        this.row = row;
        this.column = column;
        this.gridColumn = gridColumn;
        this.state = state;
        this.candidateLabel = candidateLabel == null ? "" : candidateLabel;
        this.initials = initials == null ? "" : initials;
        this.groupLabel = groupLabel == null ? "" : groupLabel;
        this.sessionLabel = sessionLabel == null ? "" : sessionLabel;
        this.sessionId = sessionId == null ? "" : sessionId;
        this.personId = personId;
        this.source = source == null ? "" : source;
        this.colorIndex = colorIndex;
        this.ariaLabel = ariaLabel == null ? "" : ariaLabel;
        this.searchText = searchText == null ? "" : searchText;
    }

    public int getSeatNumber() { return seatNumber; }
    public int getRow() { return row; }
    public int getColumn() { return column; }
    public int getGridColumn() { return gridColumn; }
    public String getState() { return state; }
    public String getCandidateLabel() { return candidateLabel; }
    public String getInitials() { return initials; }
    public String getGroupLabel() { return groupLabel; }
    public String getSessionLabel() { return sessionLabel; }
    public String getSessionId() { return sessionId; }
    public long getPersonId() { return personId; }
    public String getSource() { return source; }
    public int getColorIndex() { return colorIndex; }
    public String getAriaLabel() { return ariaLabel; }
    public String getSearchText() { return searchText; }
    public boolean isOccupied() { return "occupied".equals(state) || "proposed".equals(state); }
    public boolean isFree() { return "free".equals(state); }
    public boolean isBlocked() { return "blocked".equals(state); }
    public boolean isProposed() { return "proposed".equals(state); }
}
