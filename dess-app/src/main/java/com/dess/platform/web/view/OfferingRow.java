package com.dess.platform.web.view;

public final class OfferingRow {

    private final String id;
    private final String label;
    private final String teacherName;

    public OfferingRow(String id, String label) {
        this(id, label, "");
    }

    public OfferingRow(String id, String label, String teacherName) {
        this.id = id;
        this.label = label;
        this.teacherName = teacherName == null ? "" : teacherName;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getTeacherName() {
        return teacherName;
    }
}
