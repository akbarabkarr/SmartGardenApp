package com.projek.bsoilapp.model;

import java.util.Locale;

/**
 * Normalized soil condition used by the UI.
 *
 * <p>Three valid states are exposed by the device: Kering, Basah, and Banjir.
 * The helper flags under {@code sensor} are used when the condition label is
 * not available or when the numeric reading is missing.</p>
 */
public enum SoilCondition {
    KERING,
    BASAH,
    BANJIR,
    TIDAK_DIKETAHUI;

    public static SoilCondition classify(Integer value, int batasKering, int batasBanjir) {
        if (value == null) {
            return TIDAK_DIKETAHUI;
        }
        if (value <= batasKering) {
            return KERING;
        }
        if (value >= batasBanjir) {
            return BANJIR;
        }
        return BASAH;
    }

    /**
     * Reads the condition label published by the device, then falls back to the
     * boolean helper flags. A numeric cross-check is done by the UI layer so a
     * stale label never hides a valid current reading.
     */
    public static SoilCondition fromFirebase(String condition,
                                             Boolean tanahKering,
                                             Boolean tanahBasah,
                                             Boolean tanahBanjir) {
        if (Boolean.TRUE.equals(tanahBanjir)) {
            return BANJIR;
        }
        if (Boolean.TRUE.equals(tanahBasah)) {
            return BASAH;
        }
        if (Boolean.TRUE.equals(tanahKering)) {
            return KERING;
        }
        if (condition == null) {
            return TIDAK_DIKETAHUI;
        }
        String normalized = condition.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("banjir") || normalized.contains("flood")) {
            return BANJIR;
        }
        if (normalized.contains("basah") || normalized.contains("wet")
                || normalized.contains("lembap") || normalized.contains("lembab")) {
            return BASAH;
        }
        if (normalized.contains("kering") || normalized.contains("dry")) {
            return KERING;
        }
        return TIDAK_DIKETAHUI;
    }
}
