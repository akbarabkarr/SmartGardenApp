package com.projek.bsoilapp.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Complete state consumed by the dashboard and control screens.
 */
public final class DashboardUiState {

    private final boolean loading;
    private final boolean connectionKnown;
    private final boolean firebaseConnected;
    private final boolean settingsUpdating;
    private final boolean modeUpdating;
    private final boolean manualUpdating;
    private final boolean settingsKnown;
    private final boolean relayActive;
    private final String modeOperasi;
    private final boolean pompaManualKnown;
    private final boolean pompaManual;
    private final boolean hasReceivedData;
    private final String errorMessage;
    private final DeviceSnapshot snapshot;
    private final List<SensorSample> samples;
    private final long nowMillis;
    private final List<ActivityItem> activities;
    private final boolean emergencyStopSending;
    private final boolean emergencyStopAwaitingConfirmation;
    private final boolean emergencyStopConfirmed;
    private final String emergencyStopError;

    public DashboardUiState(boolean loading,
                            boolean connectionKnown,
                            boolean firebaseConnected,
                            boolean settingsUpdating,
                            boolean modeUpdating,
                            boolean manualUpdating,
                            boolean settingsKnown,
                            boolean relayActive,
                            String modeOperasi,
                            boolean pompaManualKnown,
                            boolean pompaManual,
                            boolean hasReceivedData,
                            String errorMessage,
                            DeviceSnapshot snapshot,
                            List<SensorSample> samples,
                            long nowMillis,
                            List<ActivityItem> activities,
                            boolean emergencyStopSending,
                            boolean emergencyStopAwaitingConfirmation,
                            boolean emergencyStopConfirmed,
                            String emergencyStopError) {
        this.loading = loading;
        this.connectionKnown = connectionKnown;
        this.firebaseConnected = firebaseConnected;
        this.settingsUpdating = settingsUpdating;
        this.modeUpdating = modeUpdating;
        this.manualUpdating = manualUpdating;
        this.settingsKnown = settingsKnown;
        this.relayActive = relayActive;
        this.modeOperasi = modeOperasi;
        this.pompaManualKnown = pompaManualKnown;
        this.pompaManual = pompaManual;
        this.hasReceivedData = hasReceivedData;
        this.errorMessage = errorMessage;
        this.snapshot = snapshot == null ? DeviceSnapshot.empty() : snapshot;
        this.samples = samples == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(samples));
        this.nowMillis = nowMillis;
        this.activities = activities == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(activities));
        this.emergencyStopSending = emergencyStopSending;
        this.emergencyStopAwaitingConfirmation = emergencyStopAwaitingConfirmation;
        this.emergencyStopConfirmed = emergencyStopConfirmed;
        this.emergencyStopError = emergencyStopError;
    }

    public boolean isLoading() {
        return loading;
    }

    public boolean isConnectionKnown() {
        return connectionKnown;
    }

    public boolean isFirebaseConnected() {
        return firebaseConnected;
    }

    public boolean isSettingsUpdating() {
        return settingsUpdating;
    }

    public boolean isModeUpdating() {
        return modeUpdating;
    }

    public boolean isManualUpdating() {
        return manualUpdating;
    }

    /**
     * True while any control write is waiting for Firebase confirmation.
     */
    public boolean isControlBusy() {
        return settingsUpdating || modeUpdating || manualUpdating;
    }

    public boolean isSettingsKnown() {
        return settingsKnown;
    }

    public boolean isRelayActive() {
        return relayActive;
    }

    public boolean isModeKnown() {
        return MonitoringSettings.MODE_OTOMATIS.equals(modeOperasi)
                || MonitoringSettings.MODE_MANUAL.equals(modeOperasi);
    }

    public boolean isOtomatisMode() {
        return MonitoringSettings.MODE_OTOMATIS.equals(modeOperasi);
    }

    public boolean isManualMode() {
        return MonitoringSettings.MODE_MANUAL.equals(modeOperasi);
    }

    public String getModeOperasi() {
        return modeOperasi;
    }

    public boolean isPompaManualKnown() {
        return pompaManualKnown;
    }

    public boolean isPompaManual() {
        return pompaManual;
    }

    public boolean hasReceivedData() {
        return hasReceivedData;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public DeviceSnapshot getSnapshot() {
        return snapshot;
    }

    public List<SensorSample> getSamples() {
        return samples;
    }

    public long getNowMillis() {
        return nowMillis;
    }

    public List<ActivityItem> getActivities() {
        return activities;
    }

    public boolean isEmergencyStopSending() {
        return emergencyStopSending;
    }

    public boolean isEmergencyStopAwaitingConfirmation() {
        return emergencyStopAwaitingConfirmation;
    }

    public boolean isEmergencyStopConfirmed() {
        return emergencyStopConfirmed;
    }

    public String getEmergencyStopError() {
        return emergencyStopError;
    }

    public boolean isEmergencyStopBusy() {
        return emergencyStopSending || emergencyStopAwaitingConfirmation;
    }

    public DeviceStatus getStatus() {
        return snapshot.getStatus();
    }

    public MonitoringSettings getSettings() {
        return snapshot.getSettings();
    }

    public boolean isDeviceOnline() {
        return snapshot.getStatus().isOnline(nowMillis);
    }

    public boolean isDeviceStale() {
        return snapshot.hasEverReported() && !isDeviceOnline();
    }

    public boolean hasEverReported() {
        return snapshot.hasEverReported();
    }

    public boolean hasValidReading() {
        return snapshot.hasValidReading();
    }

    public boolean isFirebaseOffline() {
        return connectionKnown && !firebaseConnected;
    }
}
