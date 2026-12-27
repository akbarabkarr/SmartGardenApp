package com.projek.bsoilapp.ui.alert;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.DashboardUiState;
import com.projek.bsoilapp.model.SoilCondition;
import com.projek.bsoilapp.ui.MainActivity;
import com.projek.bsoilapp.viewmodel.DashboardViewModel;

/**
 * Warning modal shown once per soil-condition transition into Basah or Banjir.
 * The stop command is routed by the view model and confirmed through the
 * existing Firebase device listener.
 */
public final class WarningDialogFragment extends DialogFragment {

    private static final String ARG_CONDITION = "condition";
    public static final String TAG = "warning_dialog";

    private DashboardViewModel viewModel;
    private SoilCondition condition = SoilCondition.BASAH;

    private View layoutWarningIcon;
    private ImageView ivWarningIcon;
    private View layoutWarningStatus;
    private CircularProgressIndicator progressWarning;
    private ImageView ivWarningStatus;
    private TextView tvWarningStatus;
    private MaterialButton btnStopPump;

    public static WarningDialogFragment newInstance(@NonNull SoilCondition condition) {
        WarningDialogFragment fragment = new WarningDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CONDITION, condition.name());
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_TITLE, R.style.Theme_BSoilApp_WarningDialog);
        Bundle args = getArguments();
        if (args != null) {
            String name = args.getString(ARG_CONDITION, SoilCondition.BASAH.name());
            try {
                condition = SoilCondition.valueOf(name);
            } catch (IllegalArgumentException ignored) {
                condition = SoilCondition.BASAH;
            }
        }
        if (condition != SoilCondition.BANJIR) {
            condition = SoilCondition.BASAH;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_warning, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        layoutWarningIcon = view.findViewById(R.id.layoutWarningIcon);
        ivWarningIcon = view.findViewById(R.id.ivWarningIcon);
        layoutWarningStatus = view.findViewById(R.id.layoutWarningStatus);
        progressWarning = view.findViewById(R.id.progressWarning);
        ivWarningStatus = view.findViewById(R.id.ivWarningStatus);
        tvWarningStatus = view.findViewById(R.id.tvWarningStatus);
        btnStopPump = view.findViewById(R.id.btnWarningStopPump);
        ImageButton btnClose = view.findViewById(R.id.btnWarningClose);
        TextView tvTitle = view.findViewById(R.id.tvWarningTitle);
        TextView tvMessage = view.findViewById(R.id.tvWarningMessage);

        final boolean flood = condition == SoilCondition.BANJIR;
        int accent = color(flood ? R.color.red_600 : R.color.orange_700);
        int iconBackground = color(flood ? R.color.red_100 : R.color.orange_100);
        int iconTint = color(flood ? R.color.red_600 : R.color.orange_600);
        tvTitle.setText(flood ? R.string.warning_flood_title : R.string.warning_wet_title);
        tvMessage.setText(flood ? R.string.warning_flood_message : R.string.warning_wet_message);
        ivWarningIcon.setImageResource(flood
                ? R.drawable.ic_soil_flood : R.drawable.ic_soil_wet);
        ivWarningIcon.setImageTintList(ColorStateList.valueOf(iconTint));
        ViewCompat.setBackgroundTintList(layoutWarningIcon,
                ColorStateList.valueOf(iconBackground));
        btnStopPump.setBackgroundTintList(ColorStateList.valueOf(accent));

        btnClose.setOnClickListener(v -> {
            stopAlertInActivity();
            dismiss();
        });
        btnStopPump.setOnClickListener(v -> {
            stopAlertInActivity();
            viewModel.requestEmergencyStop();
        });

        viewModel = new ViewModelProvider(requireActivity()).get(DashboardViewModel.class);
        viewModel.getUiState().observe(getViewLifecycleOwner(), this::renderCommandState);
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog == null || dialog.getWindow() == null) {
            return;
        }
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        WindowManager.LayoutParams params = window.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = Gravity.CENTER;
        window.setAttributes(params);
        int width = getResources().getDisplayMetrics().widthPixels;
        int maxWidth = (int) (440f * getResources().getDisplayMetrics().density + 0.5f);
        int dialogWidth = Math.min((int) (width * 0.92f), maxWidth);
        window.setLayout(dialogWidth, WindowManager.LayoutParams.WRAP_CONTENT);
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        stopAlertInActivity();
        super.onDismiss(dialog);
    }

    private void renderCommandState(DashboardUiState state) {
        if (btnStopPump == null) {
            return;
        }
        boolean flood = condition == SoilCondition.BANJIR;
        int accent = color(flood ? R.color.red_600 : R.color.orange_700);

        if (state.isEmergencyStopConfirmed()) {
            showStatus(R.string.warning_confirmed, R.color.green_700,
                    true, false, R.drawable.ic_check, R.color.green_600);
            btnStopPump.setText(R.string.warning_pump_off_confirmed);
            btnStopPump.setIconResource(R.drawable.ic_check);
            btnStopPump.setEnabled(false);
            return;
        }
        if (state.isEmergencyStopSending()) {
            showStatus(R.string.warning_sending, R.color.text_secondary,
                    false, true, R.drawable.ic_schedule, R.color.royal_600);
            btnStopPump.setText(R.string.warning_stop_pump_sending);
            btnStopPump.setIconResource(R.drawable.ic_power);
            btnStopPump.setEnabled(false);
            return;
        }
        if (state.isEmergencyStopAwaitingConfirmation()) {
            showStatus(R.string.warning_awaiting, R.color.text_secondary,
                    false, true, R.drawable.ic_schedule, R.color.royal_600);
            btnStopPump.setText(R.string.warning_stop_pump_waiting);
            btnStopPump.setIconResource(R.drawable.ic_power);
            btnStopPump.setEnabled(false);
            return;
        }
        if (state.getEmergencyStopError() != null) {
            showStatusText(state.getEmergencyStopError(), R.color.red_700);
            ivWarningStatus.setVisibility(View.VISIBLE);
            ivWarningStatus.setImageResource(R.drawable.ic_alert);
            ivWarningStatus.setImageTintList(ColorStateList.valueOf(color(R.color.red_600)));
            btnStopPump.setText(R.string.warning_stop_pump_retry);
            btnStopPump.setIconResource(R.drawable.ic_power);
            btnStopPump.setBackgroundTintList(ColorStateList.valueOf(accent));
            btnStopPump.setEnabled(true);
            return;
        }

        layoutWarningStatus.setVisibility(View.GONE);
        btnStopPump.setText(R.string.warning_stop_pump);
        btnStopPump.setIconResource(R.drawable.ic_power);
        btnStopPump.setBackgroundTintList(ColorStateList.valueOf(accent));
        btnStopPump.setEnabled(true);
    }

    private void showStatus(int textRes, @ColorRes int textColor,
                            boolean showCheck, boolean showProgress,
                            int iconRes, @ColorRes int iconTint) {
        showStatusText(getString(textRes), textColor);
        progressWarning.setVisibility(showProgress ? View.VISIBLE : View.GONE);
        ivWarningStatus.setVisibility(showCheck ? View.VISIBLE : View.GONE);
        if (showCheck) {
            ivWarningStatus.setImageResource(iconRes);
            ivWarningStatus.setImageTintList(ColorStateList.valueOf(color(iconTint)));
        }
    }

    private void showStatusText(String text, @ColorRes int textColor) {
        layoutWarningStatus.setVisibility(View.VISIBLE);
        progressWarning.setVisibility(View.GONE);
        ivWarningStatus.setVisibility(View.GONE);
        tvWarningStatus.setText(text);
        tvWarningStatus.setTextColor(color(textColor));
    }

    private void stopAlertInActivity() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).stopWarningAlert(this);
        }
    }

    private int color(@ColorRes int resource) {
        return ContextCompat.getColor(requireContext(), resource);
    }
}
