package com.projek.bsoilapp.model;

/**
 * Immutable snapshot of one Firebase device node.
 */
public final class DeviceSnapshot {

    private final boolean devicePresent;
    private final SensorData sensor;
    private final ActuatorState actuators;
    private final DeviceStatus status;
    private final MonitoringSettings settings;

    public DeviceSnapshot(boolean devicePresent,
                          SensorData sensor,
                          ActuatorState actuators,
                          DeviceStatus status,
                          MonitoringSettings settings) {
        this.devicePresent = devicePresent;
        this.sensor = sensor == null ? SensorData.empty() : sensor;
        this.actuators = actuators == null ? ActuatorState.empty() : actuators;
        this.status = status == null ? DeviceStatus.empty() : status;
        this.settings = settings == null ? MonitoringSettings.empty() : settings;
    }

    public boolean isDevicePresent() {
        return devicePresent;
    }

    public SensorData getSensor() {
        return sensor;
    }

    public ActuatorState getActuators() {
        return actuators;
    }

    public DeviceStatus getStatus() {
        return status;
    }

    public MonitoringSettings getSettings() {
        return settings;
    }

    /**
     * A reading is valid only after the device has published an update timestamp.
     * This prevents the default {@code 0} value from being treated as a real reading
     * when the device has never been active.
     */
    public boolean hasValidReading() {
        return status.hasUpdateTime() && sensor.hasValue();
    }

    public boolean hasEverReported() {
        return status.hasUpdateTime();
    }

    public static DeviceSnapshot empty() {
        return new DeviceSnapshot(false,
                SensorData.empty(),
                ActuatorState.empty(),
                DeviceStatus.empty(),
                MonitoringSettings.empty());
    }
}
