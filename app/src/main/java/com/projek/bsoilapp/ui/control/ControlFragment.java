package com.projek.bsoilapp.ui.control;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.ActuatorState;
import com.projek.bsoilapp.model.DashboardUiState;
import com.projek.bsoilapp.model.MonitoringSettings;
import com.projek.bsoilapp.model.SoilCondition;
import com.projek.bsoilapp.util.UiFormat;
import com.projek.bsoilapp.viewmodel.DashboardViewModel;

/**
 * Control screen for automatic permission, operation mode, and manual pump
 * commands. The app never writes to aktuator/pompa; that node is owned by the
 * ESP8266.
 */
public final class ControlFragment extends Fragment {

    private DashboardViewModel viewModel;

    private LinearProgressIndicator progressControl;
    private View cardFirebaseOffline;
    private View cardDeviceOffline;
    private View cardControlFlood;

    private View viewStatusDot;
    private TextView tvStatus;

    private MaterialButtonToggleGroup toggleMode;
    private MaterialButton btnModeOtomatis;
    private MaterialButton btnModeManual;
    private CircularProgressIndicator progressMode;
    private TextView tvModeStatus;

    private View cardControlAuto;
    private MaterialSwitch switchAuto;
    private CircularProgressIndicator progressAuto;
    private View layoutAutoControlState;
    private TextView tvAutoControlState;
    private TextView tvControlWaiting;

    private View cardControlManual;
    private MaterialSwitch switchManualPump;
    private CircularProgressIndicator progressManual;
    private View layoutManualPumpState;
    private View viewManualPumpDot;
    private TextView tvManualPumpState;
    private TextView tvManualPending;

    private TextView tvThresholdDryValue;
    private TextView tvThresholdFloodValue;
    private TextView tvThresholdNote;

    private View layoutPumpBadge;
    private View viewPumpDot;
    private TextView tvPumpValue;
    private TextView tvPumpTitle;

    private boolean bindingSwitch;
    private boolean bindingMode;
    private boolean isUpdatingManualFromFirebase;
    private DashboardUiState currentState;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_control, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindViews(view);
        setupActions(view);

        viewModel = new ViewModelProvider(requireActivity()).get(DashboardViewModel.class);
        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
        viewModel.getMessages().observe(getViewLifecycleOwner(), event -> {
            String message = event.getIfNotHandled();
            if (message != null) {
                Snackbar.make(view, message, Snackbar.LENGTH_LONG)
                        .setAnchorView(R.id.bottomNav)
                        .show();
            }
        });
    }

    private void bindViews(View view) {
        progressControl = view.findViewById(R.id.progressControl);
        cardFirebaseOffline = view.findViewById(R.id.cardControlFirebaseOffline);
        cardDeviceOffline = view.findViewById(R.id.cardControlDeviceOffline);
        cardControlFlood = view.findViewById(R.id.cardControlFlood);

        viewStatusDot = view.findViewById(R.id.viewControlStatusDot);
        tvStatus = view.findViewById(R.id.tvControlStatus);

        toggleMode = view.findViewById(R.id.toggleMode);
        btnModeOtomatis = view.findViewById(R.id.btnModeOtomatis);
        btnModeManual = view.findViewById(R.id.btnModeManual);
        progressMode = view.findViewById(R.id.progressMode);
        tvModeStatus = view.findViewById(R.id.tvModeStatus);

        cardControlAuto = view.findViewById(R.id.cardControlAuto);
        switchAuto = view.findViewById(R.id.switchAuto);
        progressAuto = view.findViewById(R.id.progressAuto);
        layoutAutoControlState = view.findViewById(R.id.layoutAutoControlState);
        tvAutoControlState = view.findViewById(R.id.tvAutoControlState);
        tvControlWaiting = view.findViewById(R.id.tvControlWaiting);

        cardControlManual = view.findViewById(R.id.cardControlManual);
        switchManualPump = view.findViewById(R.id.switchManualPump);
        progressManual = view.findViewById(R.id.progressManual);
        layoutManualPumpState = view.findViewById(R.id.layoutManualPumpState);
        viewManualPumpDot = view.findViewById(R.id.viewManualPumpDot);
        tvManualPumpState = view.findViewById(R.id.tvManualPumpState);
        tvManualPending = view.findViewById(R.id.tvManualPending);

        tvThresholdDryValue = view.findViewById(R.id.tvThresholdDryValue);
        tvThresholdFloodValue = view.findViewById(R.id.tvThresholdFloodValue);
        tvThresholdNote = view.findViewById(R.id.tvThresholdNote);

        layoutPumpBadge = view.findViewById(R.id.layoutControlPumpBadge);
        viewPumpDot = view.findViewById(R.id.viewControlPumpDot);
        tvPumpValue = view.findViewById(R.id.tvControlPumpValue);
        tvPumpTitle = view.findViewById(R.id.tvControlPumpTitle);
    }

    private void setupActions(View view) {
        ImageButton refresh = view.findViewById(R.id.btnControlRefresh);
        refresh.setOnClickListener(v -> {
            v.animate().rotationBy(360f).setDuration(550L).start();
            viewModel.retry();
        });

        toggleMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (bindingMode || !isChecked) {
                return;
            }
            if (checkedId == R.id.btnModeOtomatis) {
                viewModel.setModeOperasi(MonitoringSettings.MODE_OTOMATIS);
            } else if (checkedId == R.id.btnModeManual) {
                viewModel.setModeOperasi(MonitoringSettings.MODE_MANUAL);
            }
        });

        switchAuto.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!bindingSwitch) {
                viewModel.setRelayActive(isChecked);
            }
        });

        switchManualPump.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isUpdatingManualFromFirebase) {
                return;
            }
            DashboardUiState state = currentState;
            if (state == null
                    || !state.isManualMode()
                    || isFlood(state)
                    || state.isControlBusy()) {
                if (state != null) {
                    updateManualSwitch(state.isPompaManual());
                }
                return;
            }
            // No inversion: switch ON sends true, switch OFF sends false.
            viewModel.setPompaManual(isChecked);
        });
    }

    private void render(DashboardUiState state) {
        currentState = state;
        progressControl.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
        cardFirebaseOffline.setVisibility(state.isFirebaseOffline() ? View.VISIBLE : View.GONE);
        cardDeviceOffline.setVisibility(state.isDeviceStale() ? View.VISIBLE : View.GONE);
        cardControlFlood.setVisibility(isFlood(state) ? View.VISIBLE : View.GONE);

        renderHeader(state);
        renderMode(state);
        renderAuto(state);
        renderThresholds(state.getSettings(), state.hasEverReported());
        renderManual(state);
        renderPump(state);
    }

    private void renderHeader(DashboardUiState state) {
        int dotColor;
        int labelRes;

        if (!state.hasReceivedData()) {
            dotColor = color(state.isLoading() ? R.color.royal_500 : R.color.amber_600);
            labelRes = state.isLoading()
                    ? R.string.header_status_connecting
                    : R.string.header_status_waiting;
        } else if (!state.hasEverReported()) {
            dotColor = color(R.color.red_600);
            labelRes = R.string.header_status_offline;
        } else if (state.isDeviceOnline()) {
            dotColor = color(R.color.green_600);
            labelRes = R.string.header_status_online;
        } else {
            dotColor = color(R.color.red_600);
            labelRes = R.string.header_status_offline;
        }

        ViewCompat.setBackgroundTintList(viewStatusDot, ColorStateList.valueOf(dotColor));
        tvStatus.setText(labelRes);
    }

    private void renderMode(DashboardUiState state) {
        boolean known = state.hasEverReported() && state.isModeKnown();
        boolean updating = state.isModeUpdating();
        boolean enabled = known && !state.isControlBusy();

        bindingMode = true;
        if (state.isModeKnown()) {
            int target = state.isManualMode()
                    ? R.id.btnModeManual : R.id.btnModeOtomatis;
            if (toggleMode.getCheckedButtonId() != target) {
                toggleMode.check(target);
            }
        }
        bindingMode = false;

        btnModeOtomatis.setEnabled(enabled);
        btnModeManual.setEnabled(enabled);
        progressMode.setVisibility(updating ? View.VISIBLE : View.GONE);

        if (updating) {
            tvModeStatus.setText(R.string.mode_saving);
            tvModeStatus.setTextColor(color(R.color.royal_700));
        } else if (!known) {
            tvModeStatus.setText(R.string.mode_status_waiting);
            tvModeStatus.setTextColor(color(R.color.slate_500));
        } else if (state.isManualMode()) {
            tvModeStatus.setText(R.string.mode_status_manual);
            tvModeStatus.setTextColor(color(R.color.royal_700));
        } else {
            tvModeStatus.setText(R.string.mode_status_otomatis);
            tvModeStatus.setTextColor(color(R.color.green_700));
        }
    }

    private void renderAuto(DashboardUiState state) {
        cardControlAuto.setVisibility(state.isManualMode() ? View.GONE : View.VISIBLE);
        if (state.isManualMode()) {
            return;
        }

        boolean known = state.hasEverReported()
                && state.isSettingsKnown()
                && state.isOtomatisMode();
        // Display mapping: relay_aktif false = switch right/ON, true = left/OFF.
        boolean active = !state.isRelayActive();
        boolean updating = state.isSettingsUpdating();

        bindingSwitch = true;
        switchAuto.setChecked(active);
        bindingSwitch = false;
        switchAuto.setEnabled(known && !state.isControlBusy());

        progressAuto.setVisibility(updating ? View.VISIBLE : View.GONE);
        tvControlWaiting.setVisibility(known || updating ? View.GONE : View.VISIBLE);

        int background;
        int textColor;
        int stateText;

        if (updating) {
            background = R.color.royal_50;
            textColor = R.color.royal_700;
            stateText = R.string.control_saving;
        } else if (!known) {
            background = R.color.slate_100;
            textColor = R.color.slate_500;
            stateText = R.string.auto_unknown;
        } else if (active) {
            background = R.color.green_50;
            textColor = R.color.green_700;
            stateText = R.string.auto_active;
        } else {
            background = R.color.orange_50;
            textColor = R.color.orange_700;
            stateText = R.string.auto_inactive;
        }

        ViewCompat.setBackgroundTintList(layoutAutoControlState,
                ColorStateList.valueOf(color(background)));
        tvAutoControlState.setTextColor(color(textColor));
        tvAutoControlState.setText(stateText);
    }

    private void renderThresholds(MonitoringSettings settings, boolean everReported) {
        tvThresholdDryValue.setText(everReported
                ? String.valueOf(settings.getBatasKering())
                : getString(R.string.gauge_no_reading));
        tvThresholdFloodValue.setText(everReported
                ? String.valueOf(settings.getBatasBanjir())
                : getString(R.string.gauge_no_reading));
        tvThresholdNote.setText(!everReported
                ? R.string.device_never_banner
                : settings.hasAllThresholds()
                ? R.string.threshold_info
                : R.string.threshold_default_note);
    }

    private void renderManual(DashboardUiState state) {
        cardControlManual.setVisibility(state.isManualMode() ? View.VISIBLE : View.GONE);
        if (!state.isManualMode()) {
            return;
        }

        boolean flood = isFlood(state);
        ActuatorState actuators = state.getSnapshot().getActuators();
        boolean actualKnown = state.hasEverReported() && actuators.hasPompa();
        // Display logic: Firebase true = OFF, Firebase false = ON.
        boolean actualOn = actualKnown && !actuators.isPompaOn();
        boolean commandKnown = state.isPompaManualKnown();
        boolean updating = state.isManualUpdating();
        boolean canControl = state.hasEverReported()
                && state.isModeKnown()
                && commandKnown
                && !flood
                && !state.isControlBusy();

        updateManualSwitch(state.isPompaManual());
        switchManualPump.setEnabled(canControl);
        progressManual.setVisibility(updating ? View.VISIBLE : View.GONE);

        int background;
        int dotColor;
        int textColor;
        int stateText;

        if (!actualKnown) {
            background = R.color.slate_100;
            dotColor = R.color.slate_400;
            textColor = R.color.slate_500;
            stateText = R.string.manual_status_unknown;
        } else if (actualOn) {
            background = R.color.green_50;
            dotColor = R.color.green_600;
            textColor = R.color.green_700;
            stateText = R.string.manual_status_on;
        } else {
            background = R.color.slate_100;
            dotColor = R.color.slate_400;
            textColor = R.color.slate_600;
            stateText = R.string.manual_status_off;
        }

        ViewCompat.setBackgroundTintList(layoutManualPumpState,
                ColorStateList.valueOf(color(background)));
        ViewCompat.setBackgroundTintList(viewManualPumpDot,
                ColorStateList.valueOf(color(dotColor)));
        tvManualPumpState.setText(stateText);
        tvManualPumpState.setTextColor(color(textColor));

        boolean awaitingActual = state.isPompaManual()
                ? (!actualKnown || !actualOn)
                : (actualKnown && actualOn);
        tvManualPending.setVisibility(commandKnown && awaitingActual
                ? View.VISIBLE : View.GONE);
    }

    private void renderPump(DashboardUiState state) {
        ActuatorState actuators = state.getSnapshot().getActuators();
        boolean known = state.hasEverReported() && actuators.hasPompa();
        // Display logic: Firebase true = OFF, Firebase false = ON.
        boolean on = known && !actuators.isPompaOn();

        int badgeBackground;
        int dotColor;
        int valueColor;
        int valueRes;
        int titleRes;

        if (!known) {
            badgeBackground = R.color.slate_100;
            dotColor = R.color.slate_400;
            valueColor = R.color.slate_500;
            valueRes = R.string.pump_unknown;
            titleRes = R.string.pump_title_unknown;
        } else if (on) {
            badgeBackground = R.color.green_600;
            dotColor = R.color.white;
            valueColor = R.color.white;
            valueRes = R.string.pump_on;
            titleRes = R.string.pump_title_on;
        } else {
            badgeBackground = R.color.slate_100;
            dotColor = R.color.slate_400;
            valueColor = R.color.slate_600;
            valueRes = R.string.pump_off;
            titleRes = R.string.pump_title_off;
        }

        ViewCompat.setBackgroundTintList(layoutPumpBadge,
                ColorStateList.valueOf(color(badgeBackground)));
        ViewCompat.setBackgroundTintList(viewPumpDot,
                ColorStateList.valueOf(color(dotColor)));
        tvPumpValue.setText(valueRes);
        tvPumpValue.setTextColor(color(valueColor));
        tvPumpTitle.setText(titleRes);
    }

    private boolean isFlood(DashboardUiState state) {
        return UiFormat.resolveCondition(state.getSnapshot()) == SoilCondition.BANJIR;
    }

    /**
     * Applies the Firebase command value without triggering the user listener.
     */
    private void updateManualSwitch(boolean value) {
        isUpdatingManualFromFirebase = true;
        switchManualPump.setChecked(value);
        isUpdatingManualFromFirebase = false;
    }

    private int color(@ColorRes int resource) {
        return ContextCompat.getColor(requireContext(), resource);
    }
}
