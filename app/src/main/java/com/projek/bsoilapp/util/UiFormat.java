package com.projek.bsoilapp.util;

import android.content.Context;

import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.DeviceSnapshot;
import com.projek.bsoilapp.model.SensorData;
import com.projek.bsoilapp.model.SoilCondition;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Small formatting and classification helpers shared by both screens.
 */
public final class UiFormat {

    private static final Locale INDONESIAN = new Locale("id", "ID");

    private UiFormat() {
    }

    public static SoilCondition resolveCondition(DeviceSnapshot snapshot) {
        if (snapshot == null) {
            return SoilCondition.TIDAK_DIKETAHUI;
        }
        SensorData sensor = snapshot.getSensor();

        // sensor/kondisi is the primary source. The boolean flags and the raw
        // value are fallbacks so the label stays consistent when one node is missing.
        SoilCondition fromDevice = SoilCondition.fromFirebase(
                sensor.getCondition(),
                sensor.hasTanahKering() ? sensor.isTanahKering() : null,
                sensor.hasTanahBasah() ? sensor.isTanahBasah() : null,
                sensor.hasTanahBanjir() ? sensor.isTanahBanjir() : null);
        if (fromDevice != SoilCondition.TIDAK_DIKETAHUI) {
            return fromDevice;
        }
        if (snapshot.hasValidReading()) {
            return SoilCondition.classify(
                    sensor.getValue(),
                    snapshot.getSettings().getBatasKering(),
                    snapshot.getSettings().getBatasBanjir());
        }
        return SoilCondition.TIDAK_DIKETAHUI;
    }

    public static String conditionLabel(Context context, SoilCondition condition) {
        switch (condition) {
            case KERING:
                return context.getString(R.string.condition_dry_label);
            case BASAH:
                return context.getString(R.string.condition_wet_label);
            case BANJIR:
                return context.getString(R.string.condition_flood_label);
            case TIDAK_DIKETAHUI:
            default:
                return context.getString(R.string.condition_unknown_label);
        }
    }

    public static String formatValue(Context context, Integer value) {
        return value == null
                ? context.getString(R.string.activity_value_unavailable)
                : String.valueOf(value);
    }

    public static String formatSwitchState(Context context, Boolean state) {
        if (state == null) {
            return context.getString(R.string.status_unknown);
        }
        return context.getString(state ? R.string.status_on : R.string.status_off);
    }

    public static String formatTimestamp(Context context, long epochSeconds) {
        if (epochSeconds <= 0L) {
            return context.getString(R.string.status_no_update);
        }
        return new SimpleDateFormat("dd MMM yyyy · HH:mm:ss", INDONESIAN)
                .format(new Date(toMillis(epochSeconds)));
    }

    public static String formatClock(Context context, long epochSeconds) {
        if (epochSeconds <= 0L) {
            return context.getString(R.string.status_no_update);
        }
        return new SimpleDateFormat("HH:mm:ss", INDONESIAN)
                .format(new Date(toMillis(epochSeconds)));
    }

    public static String formatRelativeAge(Context context, long epochSeconds, long nowMillis) {
        if (epochSeconds <= 0L) {
            return context.getString(R.string.status_no_update);
        }
        long age = Math.max(0L, nowMillis - toMillis(epochSeconds));
        long seconds = age / 1000L;
        if (seconds < 10L) {
            return context.getString(R.string.time_just_now);
        }
        if (seconds < 60L) {
            return context.getString(R.string.time_seconds_ago, seconds);
        }
        long minutes = seconds / 60L;
        if (minutes < 60L) {
            return context.getString(R.string.time_minutes_ago, minutes);
        }
        long hours = minutes / 60L;
        if (hours < 24L) {
            return context.getString(R.string.time_hours_ago, hours);
        }
        long days = hours / 24L;
        return context.getString(R.string.time_days_ago, days);
    }

    /**
     * Compact relative time for the activity list, e.g. "3 mnt lalu".
     */
    public static String formatCompactRelativeAge(Context context,
                                                  long timestampMillis,
                                                  long nowMillis) {
        long ageMillis = Math.max(0L, nowMillis - timestampMillis);
        long seconds = ageMillis / 1000L;
        if (seconds < 10L) {
            return context.getString(R.string.activity_time_now);
        }
        if (seconds < 60L) {
            return context.getString(R.string.activity_time_seconds, seconds);
        }
        long minutes = seconds / 60L;
        if (minutes < 60L) {
            return context.getString(R.string.activity_time_minutes, minutes);
        }
        long hours = minutes / 60L;
        if (hours < 24L) {
            return context.getString(R.string.activity_time_hours, hours);
        }
        long days = hours / 24L;
        return context.getString(R.string.activity_time_days, days);
    }

    private static long toMillis(long epochSeconds) {
        return epochSeconds > 100_000_000_000L ? epochSeconds : epochSeconds * 1000L;
    }
}
