package com.dess.platform.web.view;

public final class OfferingRow {

    private final String id;
    private final String label;

    public OfferingRow(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }
}