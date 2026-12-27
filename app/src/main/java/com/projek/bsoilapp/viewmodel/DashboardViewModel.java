package com.projek.bsoilapp.viewmodel;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Task;
import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.ActivityItem;
import com.projek.bsoilapp.model.ActuatorState;
import com.projek.bsoilapp.model.DashboardUiState;
import com.projek.bsoilapp.model.DeviceSnapshot;
import com.projek.bsoilapp.model.MonitoringSettings;
import com.projek.bsoilapp.model.SensorData;
import com.projek.bsoilapp.model.SensorSample;
import com.projek.bsoilapp.model.SoilCondition;
import com.projek.bsoilapp.repository.SoilRepository;
import com.projek.bsoilapp.util.Event;
import com.projek.bsoilapp.util.UiFormat;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity-scoped state holder shared by Dashboard and Kontrol.
 *
 * <p>A single repository instance is used so the five Firebase listeners are not
 * duplicated when the user switches tabs. The view model keeps the last good
 * snapshot and a small list of real in-session sensor readings for the chart.</p>
 *
 * <p>The app only writes under {@code pengaturan}. Actual pump state is always
 * taken from {@code aktuator/pompa} through the repository listener.</p>
 */
public final class DashboardViewModel extends AndroidViewModel {

    private static final long LOAD_TIMEOUT_MS = 12_000L;
    private static final long CLOCK_TICK_MS = 5_000L;
    private static final long FLOOD_SHUTDOWN_RETRY_MS = 3_000L;
    private static final int MAX_SAMPLES = 40;
    private static final int MAX_ACTIVITIES = 12;

    private final MutableLiveData<DashboardUiState> uiState = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> messages = new MutableLiveData<>();
    private final MutableLiveData<Event<SoilCondition>> warningEvents = new MutableLiveData<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<SensorSample> samples = new ArrayList<>(MAX_SAMPLES);
    private final List<ActivityItem> activities = new ArrayList<>(MAX_ACTIVITIES);

    private final Runnable loadTimeout = this::handleLoadTimeout;
    private final Runnable clockTick = this::handleClockTick;

    private SoilRepository repository;
    private DeviceSnapshot latestSnapshot = DeviceSnapshot.empty();

    private Boolean relayAktif;
    private String modeOperasi;
    private Boolean pompaManual;
    private String pendingMode;

    private boolean relayWriteInFlight;
    private boolean modeWriteInFlight;
    private boolean manualWriteInFlight;
    private boolean floodShutdownInFlight;
    private long lastFloodShutdownAttemptMs;
    private long lastAutoOffAttemptMs;

    private boolean loading = true;
    private boolean connectionKnown;
    private boolean firebaseConnected;
    private boolean hasReceivedData;
    private String errorMessage;

    private SoilCondition lastTrackedCondition;
    private SoilCondition pendingPumpSyncCondition;
    private Boolean lastTrackedPumpOn;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        emit();
        startListening();
    }

    public LiveData<DashboardUiState> getUiState() {
        return uiState;
    }

    public LiveData<Event<String>> getMessages() {
        return messages;
    }

    /**
     * Emits once when the soil condition transitions into the wet or flood zone.
     * Repeated Firebase snapshots with the same condition do not emit again.
     */
    public LiveData<Event<SoilCondition>> getWarningEvents() {
        return warningEvents;
    }

    public void retry() {
        loading = true;
        errorMessage = null;
        emit();
        startListening();
    }

    /**
     * Writes the automatic permission flag to pengaturan/relay_aktif. Only
     * accepted in automatic mode; the pump node is never touched by the app.
     *
     * <p>Mapping: switch ON (right) = Firebase true/active, switch OFF (left)
     * = Firebase false/inactive.</p>
     */
    public void setRelayActive(boolean active) {
        boolean rawValue = active;
        if (isControlBusy()
                || !MonitoringSettings.MODE_OTOMATIS.equals(modeOperasi)
                || (relayAktif != null && relayAktif == rawValue)) {
            emit();
            return;
        }

        if (repository == null) {
            messages.setValue(new Event<>(
                    getApplication().getString(R.string.control_save_error)));
            emit();
            return;
        }

        Boolean previous = relayAktif;
        relayAktif = rawValue;
        relayWriteInFlight = true;
        emit();

        repository.setRelayActive(rawValue).addOnCompleteListener(task -> {
            relayWriteInFlight = false;
            if (task.isSuccessful()) {
                messages.setValue(new Event<>(getApplication().getString(
                        active ? R.string.control_saved_on : R.string.control_saved_off)));
            } else {
                relayAktif = previous;
                messages.setValue(new Event<>(
                        getApplication().getString(R.string.control_save_error)));
            }
            enforceSafetyPumpOff();
            applyPendingPumpSync();
            emit();
        });
    }

    /**
     * Switches between automatic and manual mode. The repository writes only
     * pengaturan/mode_operasi. The manual command and pump ON/OFF state are
     * not changed by mode selection.
     */
    public void setModeOperasi(@NonNull String requestedMode) {
        String normalized = MonitoringSettings.normalizeMode(requestedMode);
        if (normalized == null) {
            emit();
            return;
        }
        if (isControlBusy() || modeOperasi == null || normalized.equals(modeOperasi)) {
            emit();
            return;
        }

        if (repository == null) {
            messages.setValue(new Event<>(
                    getApplication().getString(R.string.mode_save_error)));
            emit();
            return;
        }

        pendingMode = normalized;
        modeWriteInFlight = true;
        emit();

        repository.setModeOperasi(normalized).addOnCompleteListener(task -> {
            String completedMode = pendingMode == null ? normalized : pendingMode;
            pendingMode = null;
            modeWriteInFlight = false;
            if (task.isSuccessful()) {
                modeOperasi = completedMode;
                if (lastTrackedCondition != null
                        && lastTrackedCondition != SoilCondition.TIDAK_DIKETAHUI) {
                    pendingPumpSyncCondition = lastTrackedCondition;
                    applyPendingPumpSync();
                }
                messages.setValue(new Event<>(getApplication().getString(
                        MonitoringSettings.MODE_MANUAL.equals(completedMode)
                                ? R.string.mode_saved_manual : R.string.mode_saved_otomatis)));
            } else {
                messages.setValue(new Event<>(
                        getApplication().getString(R.string.mode_save_error)));
            }
            emit();
        });
    }

    /**
     * Sends the manual pump command to pengaturan/pompa_manual. Rejected unless
     * the confirmed mode is manual and the soil is not flooding. Actual pump
     * state is not changed here; it still comes from aktuator/pompa.
     *
     * <p>{@code pengaturan/pompa_manual} uses logical values: true = pump ON,
     * false = pump OFF. The switch shows blue/ON when the command is ON.</p>
     */
    public void setPompaManual(boolean pumpOn) {
        if (isControlBusy()) {
            emit();
            return;
        }
        if (!MonitoringSettings.MODE_MANUAL.equals(modeOperasi)) {
            messages.setValue(new Event<>(
                    getApplication().getString(R.string.manual_blocked_mode)));
            emit();
            return;
        }
        if (isFlooding()) {
            messages.setValue(new Event<>(
                    getApplication().getString(R.string.manual_blocked_flood)));
            emit();
            return;
        }
        if (pompaManual == null) {
            messages.setValue(new Event<>(
                    getApplication().getString(R.string.manual_waiting_settings)));
            emit();
            return;
        }

        if (pompaManual == pumpOn) {
            emit();
            return;
        }
        if (repository == null) {
            messages.setValue(new Event<>(
                    getApplication().getString(R.string.manual_save_error)));
            emit();
            return;
        }

        Boolean previous = pompaManual;
        pompaManual = pumpOn;
        manualWriteInFlight = true;
        emit();

        repository.setPompaManual(pumpOn).addOnCompleteListener(task -> {
            manualWriteInFlight = false;
            if (task.isSuccessful()) {
                // Prefer the latest listener value in case the ESP8266 already
                // cancelled the command (for example because of flood).
                MonitoringSettings settings = latestSnapshot.getSettings();
                pompaManual = settings.isPompaManualKnown()
                        ? settings.isPompaManual() : pumpOn;
                messages.setValue(new Event<>(getApplication().getString(
                        pumpOn ? R.string.manual_command_on_sent
                                : R.string.manual_command_off_sent)));
            } else {
                pompaManual = previous;
                messages.setValue(new Event<>(
                        getApplication().getString(R.string.manual_save_error)));
            }
            enforceSafetyPumpOff();
            applyPendingPumpSync();
            emit();
        });
    }

    /**
     * Synchronizes pump control with the latest soil condition.
     * In automatic mode dry soil runs the pump and wet or flooded soil stops
     * it. {@code pengaturan/relay_aktif} is active-high: raw {@code true} =
     * relay/automatic ON, raw {@code false} = relay/automatic OFF.
     *
     * <p>Manual mode is controlled by the user; non-flood condition changes
     * never overwrite {@code pengaturan/pompa_manual}.</p>
     */
    private void applyPendingPumpSync() {
        SoilCondition condition = pendingPumpSyncCondition;
        if (condition == null || repository == null) {
            return;
        }
        if (condition == SoilCondition.BANJIR) {
            pendingPumpSyncCondition = null;
            enforceFloodPumpOff();
            return;
        }
        if (MonitoringSettings.MODE_MANUAL.equals(modeOperasi)) {
            pendingPumpSyncCondition = null;
            return;
        }
        if (!MonitoringSettings.MODE_OTOMATIS.equals(modeOperasi)) {
            // Mode not loaded yet; keep the pending condition until settings arrive.
            return;
        }

        // Kering -> relay ON (true, pump ON).
        // Basah -> relay OFF (false, pump OFF).
        boolean rawValue = condition != SoilCondition.BASAH;
        if (relayAktif == null || relayWriteInFlight) {
            return;
        }
        if (relayAktif == rawValue) {
            pendingPumpSyncCondition = null;
            if (!rawValue) {
                enforceWetPumpOff();
            }
            return;
        }
        pendingPumpSyncCondition = null;
        Boolean previous = relayAktif;
        relayAktif = rawValue;
        relayWriteInFlight = true;
        if (!rawValue) {
            lastAutoOffAttemptMs = System.currentTimeMillis();
        }
        emit();

        repository.setRelayActive(rawValue).addOnCompleteListener(task -> {
            relayWriteInFlight = false;
            if (!task.isSuccessful()) {
                relayAktif = previous;
                messages.setValue(new Event<>(getApplication().getString(
                        R.string.control_save_error)));
            }
            enforceSafetyPumpOff();
            applyPendingPumpSync();
            emit();
        });
    }

    /**
     * Runs the safety shutdown that matches the current soil condition.
     */
    private void enforceSafetyPumpOff() {
        SoilCondition condition = UiFormat.resolveCondition(latestSnapshot);
        if (condition == SoilCondition.BANJIR) {
            enforceFloodPumpOff();
        } else if (condition == SoilCondition.BASAH) {
            enforceWetPumpOff();
        }
    }

    /**
     * In automatic mode wet soil must stop the pump. Writes both
     * {@code pengaturan/relay_aktif = false} and
     * {@code pengaturan/pompa_manual = false} even while a warning dialog is
     * visible, and retries when the device still reports the pump ON.
     */
    private void enforceWetPumpOff() {
        if (repository == null
                || relayWriteInFlight
                || manualWriteInFlight
                || floodShutdownInFlight
                || !MonitoringSettings.MODE_OTOMATIS.equals(modeOperasi)
                || UiFormat.resolveCondition(latestSnapshot) != SoilCondition.BASAH) {
            return;
        }
        boolean settingsAlreadyOff = Boolean.FALSE.equals(pompaManual)
                && Boolean.FALSE.equals(relayAktif);
        if (settingsAlreadyOff && isPumpReportedOff()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (Boolean.FALSE.equals(relayAktif)
                && now - lastAutoOffAttemptMs < FLOOD_SHUTDOWN_RETRY_MS) {
            return;
        }
        lastAutoOffAttemptMs = now;
        floodShutdownInFlight = true;
        Boolean previousManual = pompaManual;
        Boolean previousRelay = relayAktif;
        pompaManual = false;
        relayAktif = false;
        emit();

        repository.setFloodShutdown().addOnCompleteListener(task -> {
            floodShutdownInFlight = false;
            if (!task.isSuccessful()) {
                pompaManual = previousManual;
                relayAktif = previousRelay;
                messages.setValue(new Event<>(getApplication().getString(
                        R.string.control_save_error)));
            }
            enforceSafetyPumpOff();
            applyPendingPumpSync();
            emit();
        });
    }

    /**
     * Flood is a safety state: both pump control fields are forced OFF so the
     * pump stops regardless of mode. Retries when the device still reports the
     * pump ON, with a short throttle to avoid write spam.
     */
    private void enforceFloodPumpOff() {
        if (repository == null
                || floodShutdownInFlight
                || manualWriteInFlight
                || relayWriteInFlight
                || UiFormat.resolveCondition(latestSnapshot) != SoilCondition.BANJIR) {
            return;
        }
        boolean settingsAlreadyOff = Boolean.FALSE.equals(pompaManual)
                && Boolean.FALSE.equals(relayAktif);
        if (settingsAlreadyOff && isPumpReportedOff()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastFloodShutdownAttemptMs < FLOOD_SHUTDOWN_RETRY_MS) {
            return;
        }
        lastFloodShutdownAttemptMs = now;
        floodShutdownInFlight = true;
        Boolean previousManual = pompaManual;
        Boolean previousRelay = relayAktif;
        pompaManual = false;
        relayAktif = false;
        emit();

        repository.setFloodShutdown().addOnCompleteListener(task -> {
            floodShutdownInFlight = false;
            if (!task.isSuccessful()) {
                pompaManual = previousManual;
                relayAktif = previousRelay;
                messages.setValue(new Event<>(getApplication().getString(
                        R.string.control_save_error)));
            }
            enforceSafetyPumpOff();
            applyPendingPumpSync();
            emit();
        });
    }

    private boolean isPumpReportedOff() {
        ActuatorState actuators = latestSnapshot.getActuators();
        // Mapping: aktuator/pompa true means the pump is ON, false means OFF.
        return latestSnapshot.hasEverReported()
                && actuators.hasPompa()
                && !actuators.isPompaOn();
    }

    private boolean isControlBusy() {
        return relayWriteInFlight
                || modeWriteInFlight
                || manualWriteInFlight
                || floodShutdownInFlight;
    }

    private boolean isFlooding() {
        return UiFormat.resolveCondition(latestSnapshot) == SoilCondition.BANJIR;
    }

    private void handleLoadTimeout() {
        if (!hasReceivedData && errorMessage == null) {
            loading = false;
            errorMessage = getApplication().getString(R.string.firebase_timeout_error);
            emit();
        }
    }

    private void handleClockTick() {
        emit();
        mainHandler.postDelayed(clockTick, CLOCK_TICK_MS);
    }

    private void startListening() {
        mainHandler.removeCallbacks(loadTimeout);
        try {
            if (repository == null) {
                repository = new SoilRepository(getApplication());
            }
            repository.start(new SoilRepository.Listener() {
                @Override
                public void onDeviceSnapshot(@NonNull DeviceSnapshot snapshot) {
                    handleSnapshot(snapshot);
                }

                @Override
                public void onConnectionChanged(boolean connected) {
                    connectionKnown = true;
                    firebaseConnected = connected;
                    emit();
                }

                @Override
                public void onError(@NonNull String message) {
                    mainHandler.removeCallbacks(loadTimeout);
                    loading = false;
                    errorMessage = message;
                    emit();
                }
            });
            mainHandler.postDelayed(loadTimeout, LOAD_TIMEOUT_MS);
            mainHandler.removeCallbacks(clockTick);
            mainHandler.postDelayed(clockTick, CLOCK_TICK_MS);
        } catch (RuntimeException exception) {
            mainHandler.removeCallbacks(loadTimeout);
            repository = null;
            loading = false;
            errorMessage = getApplication().getString(R.string.firebase_init_error);
            emit();
        }
    }

    private void handleSnapshot(DeviceSnapshot snapshot) {
        mainHandler.removeCallbacks(loadTimeout);
        hasReceivedData = true;
        loading = false;

        // Keep the last good snapshot when a transient empty read arrives.
        if (snapshot != null && (snapshot.isDevicePresent() || !latestSnapshot.isDevicePresent())) {
            latestSnapshot = snapshot;
        }

        errorMessage = null;

        MonitoringSettings settings = latestSnapshot.getSettings();
        if (!relayWriteInFlight && settings.isRelayKnown()) {
            relayAktif = settings.isRelayAktif();
        }
        if (!modeWriteInFlight && settings.isModeKnown()) {
            modeOperasi = settings.getModeOperasi();
        }
        if (!manualWriteInFlight && settings.isPompaManualKnown()) {
            pompaManual = settings.isPompaManual();
        }

        if (latestSnapshot.hasValidReading()) {
            addSample(latestSnapshot.getSensor());
        }

        processMonitorTransitions();
        applyPendingPumpSync();
        enforceSafetyPumpOff();
        emit();
    }

    /**
     * Detects real condition and pump transitions only. The same snapshot values
     * arriving from multiple Firebase listeners never create duplicate entries
     * or repeat warning alerts.
     */
    private void processMonitorTransitions() {
        if (!latestSnapshot.hasEverReported()) {
            return;
        }

        boolean conditionLogged = false;
        SoilCondition condition = UiFormat.resolveCondition(latestSnapshot);
        if (condition != SoilCondition.TIDAK_DIKETAHUI && condition != lastTrackedCondition) {
            lastTrackedCondition = condition;
            pendingPumpSyncCondition = condition;
            addActivity(activityForCondition(condition));
            conditionLogged = true;
            if (condition == SoilCondition.BASAH || condition == SoilCondition.BANJIR) {
                warningEvents.setValue(new Event<>(condition));
            }
        }

        ActuatorState actuators = latestSnapshot.getActuators();
        if (actuators.hasPompa()) {
            // Mapping: aktuator/pompa true means pump ON.
            boolean pumpOn = actuators.isPompaOn();
            if (lastTrackedPumpOn == null || lastTrackedPumpOn != pumpOn) {
                lastTrackedPumpOn = pumpOn;
                // Do not create two rows with the same time when condition and
                // pump change in the same snapshot.
                if (!conditionLogged) {
                    addActivity(pumpOn
                            ? ActivityItem.Type.PUMP_ON
                            : ActivityItem.Type.PUMP_OFF);
                }
            }
        }
    }

    private ActivityItem.Type activityForCondition(SoilCondition condition) {
        switch (condition) {
            case KERING:
                return ActivityItem.Type.CONDITION_DRY;
            case BASAH:
                return ActivityItem.Type.CONDITION_WET;
            case BANJIR:
            default:
                return ActivityItem.Type.CONDITION_FLOOD;
        }
    }

    private void addActivity(ActivityItem.Type type) {
        activities.add(0, new ActivityItem(type, System.currentTimeMillis()));
        while (activities.size() > MAX_ACTIVITIES) {
            activities.remove(activities.size() - 1);
        }
    }

    private void addSample(SensorData sensor) {
        int value = sensor.getValue();
        if (!samples.isEmpty()
                && samples.get(samples.size() - 1).getValue() == value) {
            return;
        }
        samples.add(new SensorSample(value, System.currentTimeMillis()));
        while (samples.size() > MAX_SAMPLES) {
            samples.remove(0);
        }
    }

    private void emit() {
        uiState.setValue(new DashboardUiState(
                loading,
                connectionKnown,
                firebaseConnected,
                relayWriteInFlight,
                modeWriteInFlight,
                manualWriteInFlight,
                relayAktif != null,
                Boolean.TRUE.equals(relayAktif),
                modeOperasi,
                pompaManual != null,
                Boolean.TRUE.equals(pompaManual),
                hasReceivedData,
                errorMessage,
                latestSnapshot,
                samples,
                System.currentTimeMillis(),
                activities));
    }

    @Override
    protected void onCleared() {
        mainHandler.removeCallbacks(loadTimeout);
        mainHandler.removeCallbacks(clockTick);
        if (repository != null) {
            repository.stop();
            repository = null;
        }
        super.onCleared();
    }
}
