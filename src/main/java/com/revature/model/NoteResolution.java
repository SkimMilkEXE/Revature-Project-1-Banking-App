package com.revature.model;

import java.time.OffsetDateTime;

public class NoteResolution {

    private OffsetDateTime resolvedAt;
    private int resolvedByEmployeeId;
    private String resolutionNote;

    public OffsetDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(OffsetDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public int getResolvedByEmployeeId() {
        return resolvedByEmployeeId;
    }

    public void setResolvedByEmployeeId(int resolvedByEmployeeId) {
        this.resolvedByEmployeeId = resolvedByEmployeeId;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public void setResolutionNote(String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }
}
