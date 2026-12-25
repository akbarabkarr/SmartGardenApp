package com.projek.bsoilapp.ui.dashboard;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.ActuatorState;
import com.projek.bsoilapp.model.DashboardUiState;
import com.projek.bsoilapp.model.DeviceSnapshot;
import com.projek.bsoilapp.model.MonitoringSettings;
import com.projek.bsoilapp.model.SensorData;
import com.projek.bsoilapp.model.SoilCondition;
import com.projek.bsoilapp.model.StatusItem;
import com.projek.bsoilapp.ui.adapter.StatusItemAdapter;
import com.projek.bsoilapp.ui.chart.SensorChartView;
import com.projek.bsoilapp.ui.gauge.SoilGaugeView;
import com.projek.bsoilapp.util.UiFormat;
import com.projek.bsoilapp.viewmodel.DashboardViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Monitoring dashboard. Every value shown here comes from the last snapshot
 * retained by the view model; an offline device never causes the screen to be
 * cleared or replaced with zeros.
 */
public final class DashboardFragment extends Fragment {

    private DashboardViewModel viewModel;

    private LinearProgressIndicator progressLoading;
    private View cardFirebaseOffline;
    private View cardDeviceOffline;
    private View cardError;
    private TextView tvErrorMessage;

    private View viewHeaderStatusDot;
    private TextView tvHeaderStatus;
    private TextView tvHeaderSubtitle;

    private View layoutLiveChip;
    private View viewLiveDot;
    private TextView tvLiveLabel;
    private TextView tvRawHint;
    private SoilGaugeView gaugeView;

    private View layoutConditionPanel;
    private View layoutConditionIcon;
    private ImageView ivConditionIcon;
    private TextView tvConditionTitle;
    private TextView tvConditionSubtitle;
    private TextView tvConditionBadge;

    private View layoutConditionDry;
    private View viewConditionDryDot;
    private TextView tvConditionDryLabel;
    private TextView tvConditionDryRange;
    private TextView tvConditionDryState;

    private View layoutConditionWet;
    private View viewConditionWetDot;
    private TextView tvConditionWetLabel;
    private TextView tvConditionWetRange;
    private TextView tvConditionWetState;

    private View layoutConditionFlood;
    private View viewConditionFloodDot;
    private TextView tvConditionFloodLabel;
    private TextView tvConditionFloodRange;
    private TextView tvConditionFloodState;

    private SensorChartView chartView;
    private TextView tvLegendDry;
    private TextView tvLegendFlood;
    private TextView tvChartHint;

    private View layoutPumpIcon;
    private ImageView ivPumpIcon;
    private View layoutPumpBadge;
    private View viewPumpDot;
    private TextView tvPumpValue;
    private TextView tvPumpTitle;
    private TextView tvPumpNote;

    private View layoutAutoIcon;
    private ImageView ivAutoIcon;
    private View layoutAutoBadge;
    private View viewAutoDot;
    private TextView tvAutoValue;
    private TextView tvAutoNote;

    private View viewLedDryDot;
    private TextView tvLedDryValue;
    private View viewLedWetDot;
    private TextView tvLedWetValue;
    private TextView tvLedNote;

    private TextView tvActivityNote;
    private StatusItemAdapter activityAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindViews(view);
        setupActivityList(view);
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
        progressLoading = view.findViewById(R.id.progressLoading);
        cardFirebaseOffline = view.findViewById(R.id.cardFirebaseOffline);
        cardDeviceOffline = view.findViewById(R.id.cardDeviceOffline);
        cardError = view.findViewById(R.id.cardError);
        tvErrorMessage = view.findViewById(R.id.tvErrorMessage);

        viewHeaderStatusDot = view.findViewById(R.id.viewHeaderStatusDot);
        tvHeaderStatus = view.findViewById(R.id.tvHeaderStatus);
        tvHeaderSubtitle = view.findViewById(R.id.tvHeaderSubtitle);

        layoutLiveChip = view.findViewById(R.id.layoutLiveChip);
        viewLiveDot = view.findViewById(R.id.viewLiveDot);
        tvLiveLabel = view.findViewById(R.id.tvLiveLabel);
        tvRawHint = view.findViewById(R.id.tvRawHint);
        gaugeView = view.findViewById(R.id.gaugeView);

        layoutConditionPanel = view.findViewById(R.id.layoutConditionPanel);
        layoutConditionIcon = view.findViewById(R.id.layoutConditionIcon);
        ivConditionIcon = view.findViewById(R.id.ivConditionIcon);
        tvConditionTitle = view.findViewById(R.id.tvConditionTitle);
        tvConditionSubtitle = view.findViewById(R.id.tvConditionSubtitle);
        tvConditionBadge = view.findViewById(R.id.tvConditionBadge);

        layoutConditionDry = view.findViewById(R.id.layoutConditionDry);
        viewConditionDryDot = view.findViewById(R.id.viewConditionDryDot);
        tvConditionDryLabel = view.findViewById(R.id.tvConditionDryLabel);
        tvConditionDryRange = view.findViewById(R.id.tvConditionDryRange);
        tvConditionDryState = view.findViewById(R.id.tvConditionDryState);

        layoutConditionWet = view.findViewById(R.id.layoutConditionWet);
        viewConditionWetDot = view.findViewById(R.id.viewConditionWetDot);
        tvConditionWetLabel = view.findViewById(R.id.tvConditionWetLabel);
        tvConditionWetRange = view.findViewById(R.id.tvConditionWetRange);
        tvConditionWetState = view.findViewById(R.id.tvConditionWetState);

        layoutConditionFlood = view.findViewById(R.id.layoutConditionFlood);
        viewConditionFloodDot = view.findViewById(R.id.viewConditionFloodDot);
        tvConditionFloodLabel = view.findViewById(R.id.tvConditionFloodLabel);
        tvConditionFloodRange = view.findViewById(R.id.tvConditionFloodRange);
        tvConditionFloodState = view.findViewById(R.id.tvConditionFloodState);

        chartView = view.findViewById(R.id.chartView);
        tvLegendDry = view.findViewById(R.id.tvLegendDry);
        tvLegendFlood = view.findViewById(R.id.tvLegendFlood);
        tvChartHint = view.findViewById(R.id.tvChartHint);

        layoutPumpIcon = view.findViewById(R.id.layoutPumpIcon);
        ivPumpIcon = view.findViewById(R.id.ivPumpIcon);
        layoutPumpBadge = view.findViewById(R.id.layoutPumpBadge);
        viewPumpDot = view.findViewById(R.id.viewPumpDot);
        tvPumpValue = view.findViewById(R.id.tvPumpValue);
        tvPumpTitle = view.findViewById(R.id.tvPumpTitle);
        tvPumpNote = view.findViewById(R.id.tvPumpNote);

        layoutAutoIcon = view.findViewById(R.id.layoutAutoIcon);
        ivAutoIcon = view.findViewById(R.id.ivAutoIcon);
        layoutAutoBadge = view.findViewById(R.id.layoutAutoBadge);
        viewAutoDot = view.findViewById(R.id.viewAutoDot);
        tvAutoValue = view.findViewById(R.id.tvAutoValue);
        tvAutoNote = view.findViewById(R.id.tvAutoNote);

        viewLedDryDot = view.findViewById(R.id.viewLedDryDot);
        tvLedDryValue = view.findViewById(R.id.tvLedDryValue);
        viewLedWetDot = view.findViewById(R.id.viewLedWetDot);
        tvLedWetValue = view.findViewById(R.id.tvLedWetValue);
        tvLedNote = view.findViewById(R.id.tvLedNote);

        tvActivityNote = view.findViewById(R.id.tvActivityNote);
    }

    private void setupActivityList(View view) {
        RecyclerView recyclerView = view.findViewById(R.id.rvActivity);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        activityAdapter = new StatusItemAdapter();
        recyclerView.setAdapter(activityAdapter);

        DividerItemDecoration divider =
                new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL);
        Drawable dividerDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.divider);
        if (dividerDrawable != null) {
            divider.setDrawable(dividerDrawable);
        }
        recyclerView.addItemDecoration(divider);
    }

    private void setupActions(View view) {
        ImageButton refresh = view.findViewById(R.id.btnRefresh);
        refresh.setOnClickListener(v -> {
            v.animate().rotationBy(360f).setDuration(550L).start();
            viewModel.retry();
        });
        view.findViewById(R.id.btnRetry).setOnClickListener(v -> viewModel.retry());
    }

    private void render(DashboardUiState state) {
        DeviceSnapshot snapshot = state.getSnapshot();
        progressLoading.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);

        cardFirebaseOffline.setVisibility(state.isFirebaseOffline() ? View.VISIBLE : View.GONE);
        cardDeviceOffline.setVisibility(state.isDeviceStale() ? View.VISIBLE : View.GONE);

        String error = state.getErrorMessage();
        boolean showError = error != null && !state.isLoading();
        cardError.setVisibility(showError ? View.VISIBLE : View.GONE);
        if (error != null) {
            tvErrorMessage.setText(error);
        }

        renderHeader(state);
        renderLiveChip(state);
        renderSensor(state);
        renderCondition(state);
        renderChart(state);
        renderPump(snapshot, state.hasEverReported());
        renderAuto(state);
        renderLeds(snapshot, state.hasEverReported());
        renderActivity(state);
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

        ViewCompat.setBackgroundTintList(viewHeaderStatusDot, ColorStateList.valueOf(dotColor));
        tvHeaderStatus.setText(labelRes);

        if (!state.hasEverReported()) {
            tvHeaderSubtitle.setText(R.string.header_device_no_update);
        } else {
            String relative = UiFormat.formatRelativeAge(
                    requireContext(),
                    state.getStatus().getUpdatedAtEpochSeconds(),
                    state.getNowMillis());
            tvHeaderSubtitle.setText(getString(R.string.header_device_update, relative));
        }
    }

    private void renderLiveChip(DashboardUiState state) {
        int background;
        int dot;
        int text;
        int labelRes;

        if (!state.hasEverReported()) {
            background = R.color.slate_100;
            dot = R.color.slate_400;
            text = R.color.slate_500;
            labelRes = R.string.live_waiting;
        } else if (state.isFirebaseOffline() || state.isDeviceStale()) {
            background = R.color.orange_50;
            dot = R.color.orange_600;
            text = R.color.orange_700;
            labelRes = R.string.stale_label;
        } else {
            background = R.color.green_50;
            dot = R.color.green_600;
            text = R.color.green_700;
            labelRes = R.string.live_label;
        }

        ViewCompat.setBackgroundTintList(layoutLiveChip,
                ColorStateList.valueOf(color(background)));
        ViewCompat.setBackgroundTintList(viewLiveDot,
                ColorStateList.valueOf(color(dot)));
        tvLiveLabel.setTextColor(color(text));
        tvLiveLabel.setText(labelRes);
    }

    private void renderSensor(DashboardUiState state) {
        DeviceSnapshot snapshot = state.getSnapshot();
        SensorData sensor = snapshot.getSensor();
        boolean valid = state.hasValidReading();
        SoilCondition condition = UiFormat.resolveCondition(snapshot);
        String label = valid
                ? UiFormat.conditionLabel(requireContext(), condition)
                : getString(R.string.gauge_waiting);

        gaugeView.setGaugeData(
                valid,
                sensor.getValue(),
                label,
                valid ? accentFor(condition) : color(R.color.slate_500),
                true);

        boolean stale = state.isDeviceStale() || state.isFirebaseOffline();
        tvRawHint.setText(stale ? R.string.raw_adc_hint_stale : R.string.raw_adc_hint);
    }

    private void renderCondition(DashboardUiState state) {
        SoilCondition condition = state.hasEverReported()
                ? UiFormat.resolveCondition(state.getSnapshot())
                : SoilCondition.TIDAK_DIKETAHUI;
        int panel;
        int iconBackground;
        int accent;
        int dark;
        int iconRes;
        int titleRes;
        int subtitleRes;
        int badgeRes;

        switch (condition) {
            case KERING:
                panel = R.color.orange_50;
                iconBackground = R.color.orange_100;
                accent = R.color.orange_600;
                dark = R.color.orange_700;
                iconRes = R.drawable.ic_sun;
                titleRes = R.string.condition_dry_title;
                subtitleRes = R.string.condition_dry_subtitle;
                badgeRes = R.string.condition_dry_badge;
                break;
            case BASAH:
                panel = R.color.green_50;
                iconBackground = R.color.green_100;
                accent = R.color.green_600;
                dark = R.color.green_700;
                iconRes = R.drawable.ic_water_drop;
                titleRes = R.string.condition_wet_title;
                subtitleRes = R.string.condition_wet_subtitle;
                badgeRes = R.string.condition_wet_badge;
                break;
            case BANJIR:
                panel = R.color.red_50;
                iconBackground = R.color.red_100;
                accent = R.color.red_600;
                dark = R.color.red_700;
                iconRes = R.drawable.ic_alert;
                titleRes = R.string.condition_flood_title;
                subtitleRes = R.string.condition_flood_subtitle;
                badgeRes = R.string.condition_flood_badge;
                break;
            case TIDAK_DIKETAHUI:
            default:
                panel = R.color.slate_100;
                iconBackground = R.color.slate_200;
                accent = R.color.slate_500;
                dark = R.color.slate_500;
                iconRes = R.drawable.ic_alert;
                titleRes = R.string.condition_unknown_title;
                subtitleRes = R.string.condition_unknown_subtitle;
                badgeRes = R.string.condition_unknown_badge;
                break;
        }

        ViewCompat.setBackgroundTintList(layoutConditionPanel,
                ColorStateList.valueOf(color(panel)));
        ViewCompat.setBackgroundTintList(layoutConditionIcon,
                ColorStateList.valueOf(color(iconBackground)));
        ivConditionIcon.setImageResource(iconRes);
        ivConditionIcon.setImageTintList(ColorStateList.valueOf(color(accent)));
        tvConditionTitle.setText(titleRes);
        tvConditionSubtitle.setText(subtitleRes);
        tvConditionBadge.setText(badgeRes);
        tvConditionBadge.setTextColor(color(dark));
        ViewCompat.setBackgroundTintList(tvConditionBadge,
                ColorStateList.valueOf(color(iconBackground)));

        MonitoringSettings settings = state.getSettings();
        int dryMax = settings.getBatasKering();
        int floodMin = settings.getBatasBanjir();
        int wetMin = dryMax + 1;
        int wetMax = Math.max(wetMin, floodMin - 1);

        bindConditionTile(layoutConditionDry, viewConditionDryDot,
                tvConditionDryLabel, tvConditionDryRange, tvConditionDryState,
                condition == SoilCondition.KERING, R.color.orange_50,
                R.color.orange_600, 0, dryMax);
        bindConditionTile(layoutConditionWet, viewConditionWetDot,
                tvConditionWetLabel, tvConditionWetRange, tvConditionWetState,
                condition == SoilCondition.BASAH, R.color.green_50,
                R.color.green_600, wetMin, wetMax);
        bindConditionTile(layoutConditionFlood, viewConditionFloodDot,
                tvConditionFloodLabel, tvConditionFloodRange, tvConditionFloodState,
                condition == SoilCondition.BANJIR, R.color.red_50,
                R.color.red_600, floodMin, 1023);
    }

    private void bindConditionTile(View tile,
                                   View dot,
                                   TextView label,
                                   TextView range,
                                   TextView state,
                                   boolean active,
                                   @ColorRes int activeBackground,
                                   @ColorRes int accent,
                                   int rangeStart,
                                   int rangeEnd) {
        ViewCompat.setBackgroundTintList(tile, ColorStateList.valueOf(
                color(active ? activeBackground : R.color.surface_soft)));
        ViewCompat.setBackgroundTintList(dot, ColorStateList.valueOf(
                color(active ? accent : R.color.slate_200)));
        label.setTextColor(color(active ? R.color.text_primary : R.color.text_secondary));
        range.setText(getString(R.string.condition_range, rangeStart, rangeEnd));
        state.setText(active ? R.string.condition_state_active : R.string.condition_state_idle);
        state.setTextColor(color(active ? accent : R.color.text_muted));
    }

    private void renderChart(DashboardUiState state) {
        MonitoringSettings settings = state.getSettings();
        int dry = settings.getBatasKering();
        int flood = settings.getBatasBanjir();

        chartView.setChartData(state.getSamples(), dry, flood);
        tvLegendDry.setText(getString(R.string.chart_legend_dry_value, dry));
        tvLegendFlood.setText(getString(R.string.chart_legend_flood_value, flood));

        if (state.getSamples().isEmpty()) {
            tvChartHint.setText(R.string.chart_hint_empty);
        } else if (state.getSamples().size() == 1) {
            tvChartHint.setText(R.string.chart_hint_single);
        } else {
            tvChartHint.setText(getString(
                    R.string.chart_hint_multi, state.getSamples().size()));
        }
    }

    private void renderPump(DeviceSnapshot snapshot, boolean everReported) {
        ActuatorState actuators = snapshot.getActuators();
        boolean known = everReported && actuators.hasPompa();
        // Display logic: Firebase true = OFF, Firebase false = ON.
        boolean on = known && !actuators.isPompaOn();

        int badgeBackground;
        int accent;
        int dotColor;
        int iconBackground;
        int valueColor;
        int valueRes;
        int titleRes;
        int noteRes;

        if (!known) {
            badgeBackground = R.color.slate_100;
            accent = R.color.slate_400;
            dotColor = R.color.slate_400;
            iconBackground = R.color.slate_100;
            valueColor = R.color.slate_500;
            valueRes = R.string.pump_unknown;
            titleRes = R.string.pump_title_unknown;
            noteRes = R.string.pump_note_unknown;
        } else if (on) {
            badgeBackground = R.color.green_600;
            accent = R.color.green_600;
            dotColor = R.color.white;
            iconBackground = R.color.green_50;
            valueColor = R.color.white;
            valueRes = R.string.pump_on;
            titleRes = R.string.pump_title_on;
            noteRes = R.string.pump_note_on;
        } else {
            badgeBackground = R.color.slate_100;
            accent = R.color.slate_500;
            dotColor = R.color.slate_400;
            iconBackground = R.color.slate_100;
            valueColor = R.color.slate_600;
            valueRes = R.string.pump_off;
            titleRes = R.string.pump_title_off;
            noteRes = R.string.pump_note_off;
        }

        ViewCompat.setBackgroundTintList(layoutPumpBadge,
                ColorStateList.valueOf(color(badgeBackground)));
        ViewCompat.setBackgroundTintList(viewPumpDot,
                ColorStateList.valueOf(color(dotColor)));
        ViewCompat.setBackgroundTintList(layoutPumpIcon,
                ColorStateList.valueOf(color(iconBackground)));
        ivPumpIcon.setImageTintList(ColorStateList.valueOf(color(accent)));
        tvPumpValue.setText(valueRes);
        tvPumpValue.setTextColor(color(valueColor));
        tvPumpTitle.setText(titleRes);
        tvPumpNote.setText(noteRes);
    }

    private void renderAuto(DashboardUiState state) {
        boolean known = state.hasEverReported() && state.isSettingsKnown();
        // Display mapping: relay_aktif false = Aktif/ON, true = Nonaktif/OFF.
        boolean active = !state.isRelayActive();

        int badgeBackground;
        int accent;
        int iconBackground;
        int valueRes;
        int noteRes;

        if (!known) {
            badgeBackground = R.color.slate_100;
            accent = R.color.slate_400;
            iconBackground = R.color.slate_100;
            valueRes = R.string.auto_unknown;
            noteRes = R.string.auto_note_unknown;
        } else if (active) {
            badgeBackground = R.color.green_100;
            accent = R.color.green_600;
            iconBackground = R.color.green_50;
            valueRes = R.string.auto_active;
            noteRes = R.string.auto_note_active;
        } else {
            badgeBackground = R.color.orange_100;
            accent = R.color.orange_600;
            iconBackground = R.color.orange_50;
            valueRes = R.string.auto_inactive;
            noteRes = R.string.auto_note_inactive;
        }

        ViewCompat.setBackgroundTintList(layoutAutoBadge,
                ColorStateList.valueOf(color(badgeBackground)));
        ViewCompat.setBackgroundTintList(viewAutoDot,
                ColorStateList.valueOf(color(accent)));
        ViewCompat.setBackgroundTintList(layoutAutoIcon,
                ColorStateList.valueOf(color(iconBackground)));
        ivAutoIcon.setImageTintList(ColorStateList.valueOf(color(accent)));
        tvAutoValue.setText(valueRes);
        tvAutoValue.setTextColor(color(known && active ? R.color.green_700 : R.color.slate_600));
        tvAutoNote.setText(noteRes);
    }

    private void renderLeds(DeviceSnapshot snapshot, boolean everReported) {
        ActuatorState actuators = snapshot.getActuators();
        renderLed(tvLedDryValue, viewLedDryDot,
                everReported && actuators.hasLedKering(),
                actuators.isLedKeringOn(),
                R.color.orange_600,
                R.color.orange_700);
        renderLed(tvLedWetValue, viewLedWetDot,
                everReported && actuators.hasLedBasah(),
                actuators.isLedBasahOn(),
                R.color.green_600,
                R.color.green_700);

        boolean flood = everReported
                && UiFormat.resolveCondition(snapshot) == SoilCondition.BANJIR;
        tvLedNote.setVisibility(flood ? View.VISIBLE : View.GONE);
        tvLedNote.setText(R.string.led_wet_flood_note);
    }

    private void renderLed(TextView valueView,
                           View dot,
                           boolean known,
                           boolean on,
                           @ColorRes int activeColor,
                           @ColorRes int activeTextColor) {
        if (!known) {
            valueView.setText(R.string.gauge_no_reading);
            valueView.setTextColor(color(R.color.text_muted));
            ViewCompat.setBackgroundTintList(dot,
                    ColorStateList.valueOf(color(R.color.slate_200)));
            return;
        }
        valueView.setText(on ? R.string.status_on : R.string.status_off);
        valueView.setTextColor(color(on ? activeTextColor : R.color.text_secondary));
        ViewCompat.setBackgroundTintList(dot,
                ColorStateList.valueOf(color(on ? activeColor : R.color.slate_200)));
    }

    private void renderActivity(DashboardUiState state) {
        DeviceSnapshot snapshot = state.getSnapshot();
        boolean ever = state.hasEverReported();
        boolean offline = state.isDeviceStale() || state.isFirebaseOffline();

        if (!ever) {
            tvActivityNote.setText(R.string.activity_note_empty);
            tvActivityNote.setTextColor(color(R.color.orange_700));
            ViewCompat.setBackgroundTintList(tvActivityNote,
                    ColorStateList.valueOf(color(R.color.orange_50)));
        } else if (offline) {
            tvActivityNote.setText(R.string.activity_note_offline);
            tvActivityNote.setTextColor(color(R.color.orange_700));
            ViewCompat.setBackgroundTintList(tvActivityNote,
                    ColorStateList.valueOf(color(R.color.amber_50)));
        } else {
            tvActivityNote.setText(R.string.activity_note_live);
            tvActivityNote.setTextColor(color(R.color.text_secondary));
            ViewCompat.setBackgroundTintList(tvActivityNote,
                    ColorStateList.valueOf(color(R.color.surface_soft)));
        }

        SensorData sensor = snapshot.getSensor();
        ActuatorState actuators = snapshot.getActuators();
        MonitoringSettings settings = snapshot.getSettings();
        SoilCondition condition = UiFormat.resolveCondition(snapshot);

        List<StatusItem> items = new ArrayList<>(7);
        items.add(new StatusItem(StatusItem.Type.SENSOR,
                getString(R.string.activity_sensor),
                ever && sensor.hasValue()
                        ? String.valueOf(sensor.getValue())
                        : getString(R.string.activity_value_unavailable),
                ever && sensor.hasValue() ? getString(R.string.gauge_adc_label) : "",
                ever && sensor.hasValue() ? StatusItem.Tone.INFO : StatusItem.Tone.MUTED));

        items.add(new StatusItem(StatusItem.Type.CONDITION,
                getString(R.string.activity_condition),
                !ever || condition == SoilCondition.TIDAK_DIKETAHUI
                        ? getString(R.string.activity_value_unavailable)
                        : UiFormat.conditionLabel(requireContext(), condition),
                "",
                ever ? conditionTone(condition) : StatusItem.Tone.MUTED));

        boolean pumpKnown = ever && actuators.hasPompa();
        // Display logic: Firebase true = OFF, Firebase false = ON.
        boolean pumpOn = pumpKnown && !actuators.isPompaOn();
        items.add(new StatusItem(StatusItem.Type.PUMP,
                getString(R.string.activity_pump),
                pumpKnown
                        ? getString(pumpOn ? R.string.status_on : R.string.status_off)
                        : getString(R.string.activity_value_unavailable),
                "",
                pumpOn ? StatusItem.Tone.SUCCESS : StatusItem.Tone.MUTED));

        items.add(new StatusItem(StatusItem.Type.LED_DRY,
                getString(R.string.activity_led_dry),
                ever && actuators.hasLedKering()
                        ? getString(actuators.isLedKeringOn()
                        ? R.string.status_on : R.string.status_off)
                        : getString(R.string.activity_value_unavailable),
                "",
                ever && actuators.hasLedKering() && actuators.isLedKeringOn()
                        ? StatusItem.Tone.WARNING : StatusItem.Tone.MUTED));

        items.add(new StatusItem(StatusItem.Type.LED_BASAH,
                getString(R.string.activity_led_basah),
                ever && actuators.hasLedBasah()
                        ? getString(actuators.isLedBasahOn()
                        ? R.string.status_on : R.string.status_off)
                        : getString(R.string.activity_value_unavailable),
                "",
                ever && actuators.hasLedBasah() && actuators.isLedBasahOn()
                        ? StatusItem.Tone.SUCCESS : StatusItem.Tone.MUTED));

        boolean relayKnown = ever && settings.isRelayKnown();
        // Display mapping: relay_aktif false = Aktif/ON, true = Nonaktif/OFF.
        boolean relayActive = relayKnown && !settings.isRelayAktif();
        items.add(new StatusItem(StatusItem.Type.AUTO_MODE,
                getString(R.string.activity_auto),
                relayKnown
                        ? getString(relayActive
                        ? R.string.auto_active : R.string.auto_inactive)
                        : getString(R.string.activity_value_unavailable),
                "",
                relayActive
                        ? StatusItem.Tone.SUCCESS : StatusItem.Tone.MUTED));

        items.add(new StatusItem(StatusItem.Type.LAST_UPDATE,
                getString(R.string.activity_update),
                ever ? UiFormat.formatTimestamp(requireContext(),
                        snapshot.getStatus().getUpdatedAtEpochSeconds())
                        : getString(R.string.activity_value_unavailable),
                ever ? UiFormat.formatRelativeAge(requireContext(),
                        snapshot.getStatus().getUpdatedAtEpochSeconds(),
                        state.getNowMillis()) : "",
                ever ? StatusItem.Tone.INFO : StatusItem.Tone.MUTED));

        activityAdapter.submitList(items);
    }

    private StatusItem.Tone conditionTone(SoilCondition condition) {
        switch (condition) {
            case KERING:
                return StatusItem.Tone.WARNING;
            case BASAH:
                return StatusItem.Tone.SUCCESS;
            case BANJIR:
                return StatusItem.Tone.DANGER;
            case TIDAK_DIKETAHUI:
            default:
                return StatusItem.Tone.MUTED;
        }
    }

    private int accentFor(SoilCondition condition) {
        switch (condition) {
            case KERING:
                return color(R.color.orange_600);
            case BASAH:
                return color(R.color.green_600);
            case BANJIR:
                return color(R.color.red_600);
            case TIDAK_DIKETAHUI:
            default:
                return color(R.color.slate_500);
        }
    }

    private int color(@ColorRes int resource) {
        return ContextCompat.getColor(requireContext(), resource);
    }
}
