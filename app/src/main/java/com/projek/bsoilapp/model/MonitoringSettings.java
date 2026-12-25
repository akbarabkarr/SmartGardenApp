package com.projek.bsoilapp.model;

import java.util.Locale;

/**
 * Device configuration stored under {@code pengaturan}.
 *
 * <p>{@code relayAktif} is the permission flag for the ESP8266 automatic system.
 * {@code modeOperasi} selects between the automatic and manual pump modes, and
 * {@code pompaManual} is the manual pump command. None of these values is the
 * actual pump state; that is read from {@code aktuator/pompa}.</p>
 */
public final class MonitoringSettings {

    public static final int FALLBACK_BATAS_KERING = 50;
    public static final int FALLBACK_BATAS_BANJIR = 800;
    public static final String MODE_OTOMATIS = "otomatis";
    public static final String MODE_MANUAL = "manual";

    private final Boolean relayAktif;
    private final Integer batasKering;
    private final Integer batasBanjir;
    private final String modeOperasi;
    private final Boolean pompaManual;

    public MonitoringSettings(Boolean relayAktif,
                              Integer batasKering,
                              Integer batasBanjir,
                              String modeOperasi,
                              Boolean pompaManual) {
        this.relayAktif = relayAktif;
        this.batasKering = batasKering;
        this.batasBanjir = batasBanjir;
        this.modeOperasi = modeOperasi;
        this.pompaManual = pompaManual;
    }

    /**
     * Normalizes the Firebase {@code mode_operasi} value.
     *
     * @return {@link #MODE_OTOMATIS}, {@link #MODE_MANUAL}, or {@code null} when
     *         the raw value is missing or not recognized.
     */
    public static String normalizeMode(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if ("otomatis".equals(value) || "auto".equals(value) || "automatic".equals(value)) {
            return MODE_OTOMATIS;
        }
        if ("manual".equals(value)) {
            return MODE_MANUAL;
        }
        return null;
    }

    public boolean isRelayKnown() {
        return relayAktif != null;
    }

    public boolean isRelayAktif() {
        return Boolean.TRUE.equals(relayAktif);
    }

    public boolean hasBatasKering() {
        return batasKering != null;
    }

    public boolean hasBatasBanjir() {
        return batasBanjir != null;
    }

    /**
     * @return Firebase threshold, or the documented fallback when missing.
     */
    public int getBatasKering() {
        return batasKering == null ? FALLBACK_BATAS_KERING : batasKering;
    }

    /**
     * @return Firebase threshold, or the documented fallback when missing.
     */
    public int getBatasBanjir() {
        return batasBanjir == null ? FALLBACK_BATAS_BANJIR : batasBanjir;
    }

    public boolean hasAllThresholds() {
        return batasKering != null && batasBanjir != null;
    }

    public boolean isModeKnown() {
        return MODE_OTOMATIS.equals(modeOperasi) || MODE_MANUAL.equals(modeOperasi);
    }

    /**
     * @return {@link #MODE_OTOMATIS}, {@link #MODE_MANUAL}, or an empty string
     *         when the mode has not been received yet.
     */
    public String getModeOperasi() {
        return modeOperasi == null ? "" : modeOperasi;
    }

    public boolean isOtomatisMode() {
        return MODE_OTOMATIS.equals(modeOperasi);
    }

    public boolean isManualMode() {
        return MODE_MANUAL.equals(modeOperasi);
    }

    public boolean isPompaManualKnown() {
        return pompaManual != null;
    }

    public boolean isPompaManual() {
        return Boolean.TRUE.equals(pompaManual);
    }

    public static MonitoringSettings empty() {
        return new MonitoringSettings(null, null, null, null, null);
    }
}
