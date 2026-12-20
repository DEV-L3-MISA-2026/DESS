package com.dess.platform.web.view;

/** One level, group or session in the seating legend. */
public final class SeatingLegendItem
{
    private final String label;
    private final String detail;
    private final int candidateCount;
    private final int seatedCount;
    private final int colorIndex;

    public SeatingLegendItem(String label, String detail, int candidateCount,
                             int seatedCount, int colorIndex)
    {
        this.label = label == null ? "" : label;
        this.detail = detail == null ? "" : detail;
        this.candidateCount = candidateCount;
        this.seatedCount = seatedCount;
        this.colorIndex = colorIndex;
    }

    public String getLabel() { return label; }
    public String getDetail() { return detail; }
    public int getCandidateCount() { return candidateCount; }
    public int getSeatedCount() { return seatedCount; }
    public int getColorIndex() { return colorIndex; }
}
