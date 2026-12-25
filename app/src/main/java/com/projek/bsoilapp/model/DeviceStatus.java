package com.projek.bsoilapp.model;

import com.projek.bsoilapp.BuildConfig;

import java.util.Locale;

/**
 * Device connectivity and last update metadata.
 *
 * <p>Online state is derived from the age of {@code status/pembaruan_terakhir}.
 * The {@code status/koneksi} string is treated as additional information and can
 * only mark the device as offline, never keep it online after the timestamp expires.</p>
 */
public final class DeviceStatus {

    /**
     * Data older than this is considered stale. The value is configurable per build
     * through {@code DATA_STALE_AFTER_SECONDS} in app/build.gradle.
     */
    public static final long DEFAULT_STALE_AFTER_MS =
            BuildConfig.DATA_STALE_AFTER_SECONDS * 1000L;

    private final String connection;
    private final Long updatedAtEpochSeconds;

    public DeviceStatus(String connection, Long updatedAtEpochSeconds) {
        this.connection = connection;
        this.updatedAtEpochSeconds = updatedAtEpochSeconds;
    }

    public String getConnection() {
        return connection == null ? "" : connection;
    }

    public boolean isConnectionOffline() {
        return "offline".equalsIgnoreCase(getConnection().trim());
    }

    public boolean hasUpdateTime() {
        return updatedAtEpochSeconds != null && updatedAtEpochSeconds > 0L;
    }

    /**
     * @return last update time in epoch seconds, or 0 when unavailable.
     */
    public long getUpdatedAtEpochSeconds() {
        return updatedAtEpochSeconds == null ? 0L : updatedAtEpochSeconds;
    }

    public long getUpdatedAtMillis() {
        long seconds = getUpdatedAtEpochSeconds();
        return seconds > 100_000_000_000L ? seconds : seconds * 1000L;
    }

    public long getAgeMillis(long nowMillis) {
        if (!hasUpdateTime()) {
            return Long.MAX_VALUE;
        }
        long age = nowMillis - getUpdatedAtMillis();
        return Math.max(0L, age);
    }

    public boolean isOnline(long nowMillis) {
        return isOnline(nowMillis, DEFAULT_STALE_AFTER_MS);
    }

    public boolean isOnline(long nowMillis, long staleAfterMs) {
        if (!hasUpdateTime() || isConnectionOffline()) {
            return false;
        }
        return getAgeMillis(nowMillis) <= staleAfterMs;
    }

    public boolean isStale(long nowMillis) {
        return hasUpdateTime() && !isOnline(nowMillis);
    }

    public String getConnectionLabel() {
        String value = getConnection();
        return value.isEmpty() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }

    public static DeviceStatus empty() {
        return new DeviceStatus(null, null);
    }
}
