package com.projek.bsoilapp.model;

/**
 * A single reading from the soil moisture sensor.
 * The value is the raw ESP8266 ADC reading, not a percentage.
 */
public final class SensorData {

    private final Integer value;
    private final String condition;
    private final Boolean tanahKering;
    private final Boolean tanahBasah;
    private final Boolean tanahBanjir;

    public SensorData(Integer value,
                      String condition,
                      Boolean tanahKering,
                      Boolean tanahBasah,
                      Boolean tanahBanjir) {
        this.value = value;
        this.condition = condition;
        this.tanahKering = tanahKering;
        this.tanahBasah = tanahBasah;
        this.tanahBanjir = tanahBanjir;
    }

    public boolean hasValue() {
        return value != null;
    }

    /**
     * @return raw ADC value, or null when the node has never been received.
     */
    public Integer getValueOrNull() {
        return value;
    }

    /**
     * @return raw ADC value, or 0 when no reading exists.
     */
    public int getValue() {
        return value == null ? 0 : value;
    }

    /**
     * @return raw condition label from Firebase, or an empty string when absent.
     */
    public String getCondition() {
        return condition == null ? "" : condition;
    }

    public boolean hasTanahKering() {
        return tanahKering != null;
    }

    public boolean isTanahKering() {
        return Boolean.TRUE.equals(tanahKering);
    }

    public boolean hasTanahBasah() {
        return tanahBasah != null;
    }

    public boolean isTanahBasah() {
        return Boolean.TRUE.equals(tanahBasah);
    }

    public boolean hasTanahBanjir() {
        return tanahBanjir != null;
    }

    public boolean isTanahBanjir() {
        return Boolean.TRUE.equals(tanahBanjir);
    }

    public static SensorData empty() {
        return new SensorData(null, null, null, null, null);
    }
}
