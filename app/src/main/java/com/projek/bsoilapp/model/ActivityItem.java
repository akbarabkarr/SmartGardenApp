package com.projek.bsoilapp.model;

/**
 * One short, presentation-ready activity entry shown in the Aktivitas Terakhir card.
 * Entries are created in memory when the app observes a state transition.
 */
public final class ActivityItem {

    public enum Type {
        PUMP_ON,
        PUMP_OFF,
        CONDITION_DRY,
        CONDITION_WET,
        CONDITION_FLOOD
    }

    private final Type type;
    private final long timestampMillis;

    public ActivityItem(Type type, long timestampMillis) {
        this.type = type;
        this.timestampMillis = timestampMillis;
    }

    public Type getType() {
        return type;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }
}
