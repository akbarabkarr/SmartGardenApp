package com.projek.bsoilapp.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.projek.bsoilapp.R;
import com.projek.bsoilapp.data.FirebaseProvider;
import com.projek.bsoilapp.model.ActuatorState;
import com.projek.bsoilapp.model.DeviceSnapshot;
import com.projek.bsoilapp.model.DeviceStatus;
import com.projek.bsoilapp.model.MonitoringSettings;
import com.projek.bsoilapp.model.SensorData;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Single source of truth for Firebase Realtime Database access.
 *
 * <p>Reads use four independent ValueEventListener instances (sensor, aktuator,
 * pengaturan, status) plus the Firebase connection listener. Each listener only
 * replaces its own section. If a node disappears, the last received value is
 * preserved so an offline device never empties the dashboard.</p>
 *
 * <p>The only values written by the app are under {@code pengaturan}:
 * {@code relay_aktif}, {@code mode_operasi}, and {@code pompa_manual}.
 * {@code aktuator/pompa} is read-only for the app and is always updated by
 * the ESP8266.</p>
 */
public final class SoilRepository {

    public static final String DEVICE_ROOT = "soil_moisture/device_001";
    public static final String PATH_RELAY_AKTIF = "pengaturan/relay_aktif";
    public static final String PATH_MODE_OPERASI = "pengaturan/mode_operasi";
    public static final String PATH_POMPA_MANUAL = "pengaturan/pompa_manual";

    public interface Listener {
        void onDeviceSnapshot(@NonNull DeviceSnapshot snapshot);

        void onConnectionChanged(boolean connected);

        void onError(@NonNull String message);
    }

    private final Context appContext;
    private final FirebaseDatabase database;
    private final DatabaseReference deviceReference;
    private final DatabaseReference sensorReference;
    private final DatabaseReference actuatorReference;
    private final DatabaseReference settingsReference;
    private final DatabaseReference statusReference;
    private final DatabaseReference connectedReference;

    private Listener listener;

    private boolean devicePresent;
    private SensorData sensor = SensorData.empty();
    private ActuatorState actuators = ActuatorState.empty();
    private MonitoringSettings settings = MonitoringSettings.empty();
    private DeviceStatus status = DeviceStatus.empty();

    private ValueEventListener sensorListener;
    private ValueEventListener actuatorListener;
    private ValueEventListener settingsListener;
    private ValueEventListener statusListener;
    private ValueEventListener connectionListener;

    public SoilRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.database = FirebaseProvider.database(this.appContext);
        configurePersistence();

        this.deviceReference = database.getReference(DEVICE_ROOT);
        this.sensorReference = deviceReference.child("sensor");
        this.actuatorReference = deviceReference.child("aktuator");
        this.settingsReference = deviceReference.child("pengaturan");
        this.statusReference = deviceReference.child("status");
        this.connectedReference = database.getReference(".info/connected");
        this.deviceReference.keepSynced(true);
    }

    private void configurePersistence() {
        try {
            database.setPersistenceEnabled(true);
        } catch (RuntimeException ignored) {
            // Persistence can only be enabled once per process; the cache may already be active.
        }
    }

    public void start(@NonNull Listener listener) {
        stop();
        this.listener = listener;

        sensorListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    devicePresent = true;
                    sensor = parseSensor(snapshot, sensor);
                    emitSnapshot();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                reportError(error);
            }
        };

        actuatorListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    devicePresent = true;
                    actuators = parseActuators(snapshot, actuators);
                    emitSnapshot();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                reportError(error);
            }
        };

        settingsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    devicePresent = true;
                    settings = parseSettings(snapshot, settings);
                    emitSnapshot();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                reportError(error);
            }
        };

        statusListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    devicePresent = true;
                    status = parseStatus(snapshot, status);
                    emitSnapshot();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                reportError(error);
            }
        };

        connectionListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (SoilRepository.this.listener != null) {
                    SoilRepository.this.listener.onConnectionChanged(
                            Boolean.TRUE.equals(snapshot.getValue(Boolean.class)));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (SoilRepository.this.listener != null) {
                    SoilRepository.this.listener.onConnectionChanged(false);
                }
            }
        };

        sensorReference.addValueEventListener(sensorListener);
        actuatorReference.addValueEventListener(actuatorListener);
        settingsReference.addValueEventListener(settingsListener);
        statusReference.addValueEventListener(statusListener);
        connectedReference.addValueEventListener(connectionListener);
    }

    public void stop() {
        if (sensorListener != null) {
            sensorReference.removeEventListener(sensorListener);
            sensorListener = null;
        }
        if (actuatorListener != null) {
            actuatorReference.removeEventListener(actuatorListener);
            actuatorListener = null;
        }
        if (settingsListener != null) {
            settingsReference.removeEventListener(settingsListener);
            settingsListener = null;
        }
        if (statusListener != null) {
            statusReference.removeEventListener(statusListener);
            statusListener = null;
        }
        if (connectionListener != null) {
            connectedReference.removeEventListener(connectionListener);
            connectionListener = null;
        }
        listener = null;
    }

    /**
     * Writes a real Boolean to pengaturan/relay_aktif. Sensor and actuator nodes
     * are never touched by the app.
     */
    public Task<Void> setRelayActive(boolean active) {
        return deviceReference.child(PATH_RELAY_AKTIF).setValue(active);
    }

    /**
     * Writes pengaturan/mode_operasi only. Mode selection does not reset
     * pengaturan/pompa_manual and does not change the pump ON/OFF state.
     */
    public Task<Void> setModeOperasi(@NonNull String mode) {
        String normalized = MonitoringSettings.normalizeMode(mode);
        if (normalized == null) {
            throw new IllegalArgumentException("Unsupported mode_operasi: " + mode);
        }
        Map<String, Object> updates = new HashMap<>(1);
        updates.put(PATH_MODE_OPERASI, normalized);
        return deviceReference.updateChildren(updates);
    }

    /**
     * Writes the manual pump command to pengaturan/pompa_manual.
     * true = pump ON, false = pump OFF. The actual relay state in
     * aktuator/pompa is owned by the ESP8266 and is never written by the app.
     */
    public Task<Void> setPompaManual(boolean pumpOn) {
        return deviceReference.child(PATH_POMPA_MANUAL).setValue(pumpOn);
    }

    /**
     * Forces both manual and automatic pump controls OFF during flood.
     * pompa_manual uses false = OFF; relay_aktif is inverted so true = OFF.
     * Only pengaturan fields are written; aktuator/pompa stays owned by the
     * ESP8266.
     */
    public Task<Void> setFloodShutdown() {
        Map<String, Object> updates = new HashMap<>(2);
        updates.put(PATH_POMPA_MANUAL, false);
        updates.put(PATH_RELAY_AKTIF, true);
        return deviceReference.updateChildren(updates);
    }

    private void emitSnapshot() {
        if (listener == null) {
            return;
        }
        listener.onDeviceSnapshot(new DeviceSnapshot(
                devicePresent,
                sensor,
                actuators,
                status,
                settings));
    }

    private void reportError(DatabaseError error) {
        if (listener != null) {
            listener.onError(resolveError(error));
        }
    }

    private String resolveError(DatabaseError error) {
        if (error.getCode() == DatabaseError.PERMISSION_DENIED) {
            return appContext.getString(R.string.firebase_permission_error);
        }
        String detail = error.getMessage();
        if (detail == null || detail.trim().isEmpty()) {
            return appContext.getString(R.string.error_default);
        }
        return detail;
    }

    private static SensorData parseSensor(DataSnapshot snapshot, SensorData previous) {
        Integer value = readInteger(snapshot.child("nilai_sensor"));
        String condition = readString(snapshot.child("kondisi"));
        Boolean tanahKering = readBoolean(snapshot.child("tanah_kering"));
        Boolean tanahBasah = readBoolean(snapshot.child("tanah_basah"));
        Boolean tanahBanjir = readBoolean(snapshot.child("tanah_banjir"));

        return new SensorData(
                value != null ? value : previous.getValueOrNull(),
                condition != null ? condition : emptyToNull(previous.getCondition()),
                tanahKering != null ? tanahKering
                        : (previous.hasTanahKering() ? previous.isTanahKering() : null),
                tanahBasah != null ? tanahBasah
                        : (previous.hasTanahBasah() ? previous.isTanahBasah() : null),
                tanahBanjir != null ? tanahBanjir
                        : (previous.hasTanahBanjir() ? previous.isTanahBanjir() : null));
    }

    private static ActuatorState parseActuators(DataSnapshot snapshot, ActuatorState previous) {
        Boolean pompa = readBoolean(snapshot.child("pompa"));
        Boolean ledKering = readBoolean(snapshot.child("led_kering"));
        Boolean ledBasah = readBoolean(snapshot.child("led_basah"));

        return new ActuatorState(
                pompa != null ? pompa : (previous.hasPompa() ? previous.isPompaOn() : null),
                ledKering != null ? ledKering
                        : (previous.hasLedKering() ? previous.isLedKeringOn() : null),
                ledBasah != null ? ledBasah
                        : (previous.hasLedBasah() ? previous.isLedBasahOn() : null));
    }

    private static MonitoringSettings parseSettings(DataSnapshot snapshot,
                                                     MonitoringSettings previous) {
        Boolean relayAktif = readBoolean(snapshot.child("relay_aktif"));
        Integer batasKering = readInteger(snapshot.child("batas_kering"));
        Integer batasBanjir = readInteger(snapshot.child("batas_banjir"));
        String modeOperasi = MonitoringSettings.normalizeMode(
                readString(snapshot.child("mode_operasi")));
        Boolean pompaManual = readBoolean(snapshot.child("pompa_manual"));

        return new MonitoringSettings(
                relayAktif != null ? relayAktif
                        : (previous.isRelayKnown() ? previous.isRelayAktif() : null),
                batasKering != null ? batasKering
                        : (previous.hasBatasKering() ? previous.getBatasKering() : null),
                batasBanjir != null ? batasBanjir
                        : (previous.hasBatasBanjir() ? previous.getBatasBanjir() : null),
                modeOperasi != null ? modeOperasi
                        : (previous.isModeKnown() ? previous.getModeOperasi()
                        : MonitoringSettings.MODE_OTOMATIS),
                pompaManual != null ? pompaManual
                        : (previous.isPompaManualKnown() ? previous.isPompaManual()
                        : Boolean.FALSE));
    }

    private static DeviceStatus parseStatus(DataSnapshot snapshot, DeviceStatus previous) {
        String connection = readString(snapshot.child("koneksi"));
        Long updatedAt = readLong(snapshot.child("pembaruan_terakhir"));
        if (updatedAt != null && updatedAt > 100_000_000_000L) {
            updatedAt = updatedAt / 1000L;
        }

        return new DeviceStatus(
                connection != null ? connection : emptyToNull(previous.getConnection()),
                updatedAt != null ? updatedAt
                        : (previous.hasUpdateTime() ? previous.getUpdatedAtEpochSeconds() : null));
    }

    private static String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value;
    }

    private static String readString(DataSnapshot snapshot) {
        Object value = snapshot.getValue();
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private static Integer readInteger(DataSnapshot snapshot) {
        Object value = snapshot.getValue();
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return (int) Double.parseDouble(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static Long readLong(DataSnapshot snapshot) {
        Object value = snapshot.getValue();
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return (long) Double.parseDouble(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static Boolean readBoolean(DataSnapshot snapshot) {
        Object value = snapshot.getValue();
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue() != 0d;
        }
        if (value instanceof String) {
            String normalized = ((String) value).trim().toLowerCase(Locale.ROOT);
            if ("true".equals(normalized) || "1".equals(normalized) || "on".equals(normalized)) {
                return Boolean.TRUE;
            }
            if ("false".equals(normalized) || "0".equals(normalized) || "off".equals(normalized)) {
                return Boolean.FALSE;
            }
        }
        return null;
    }
}
