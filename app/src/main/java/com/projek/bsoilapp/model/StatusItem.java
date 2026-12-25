package com.projek.bsoilapp.model;

/**
 * Presentation-neutral row model used by the device status adapter.
 */
public final class StatusItem {

    public enum Type {
        CONNECTION,
        SENSOR,
        CONDITION,
        PUMP,
        LED_DRY,
        LED_BASAH,
        AUTO_MODE,
        LAST_UPDATE
    }

    public enum Tone {
        SUCCESS,
        WARNING,
        DANGER,
        INFO,
        MUTED
    }

    private final Type type;
    private final String label;
    private final String value;
    private final String badge;
    private final Tone tone;

    public StatusItem(Type type, String label, String value, String badge, Tone tone) {
        this.type = type;
        this.label = label;
        this.value = value;
        this.badge = badge;
        this.tone = tone;
    }

    public Type getType() {
        return type;
    }

    public String getLabel() {
        return label;
    }

    public String getValue() {
        return value;
    }

    public String getBadge() {
        return badge;
    }

    public Tone getTone() {
        return tone;
    }
}
