/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import java.time.LocalTime;

public enum Shift {
    MORNING("Morning", LocalTime.of(7, 30), LocalTime.of(11, 30)),
    AFTERNOON("Afternoon", LocalTime.of(15, 30), LocalTime.of(19, 30)),
    NIGHT("Night", LocalTime.of(23, 30), LocalTime.of(3, 30));

    private final String label;
    private final LocalTime samplingTime;
    private final LocalTime targetTime;

    private Shift(String label, LocalTime samplingTime, LocalTime targetTime) {
        this.label = label;
        this.samplingTime = samplingTime;
        this.targetTime = targetTime;
    }

    public String getLabel() {
        return this.label;
    }

    public LocalTime getSamplingTime() {
        return this.samplingTime;
    }

    public LocalTime getTargetTime() {
        return this.targetTime;
    }

    public boolean isTargetNextDay() {
        return this == NIGHT;
    }
}

