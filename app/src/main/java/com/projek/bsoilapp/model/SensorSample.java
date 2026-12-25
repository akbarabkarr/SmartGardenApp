package com.projek.bsoilapp.model;

/**
 * One real sensor reading observed while the app is running.
 * Samples are kept in memory only; they are never written to Firebase.
 */
public final class SensorSample {

    private final int value;
    private final long timestampMillis;

    public SensorSample(int value, long timestampMillis) {
        this.value = value;
        this.timestampMillis = timestampMillis;
    }

    public int getValue() {
        return value;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }
}
