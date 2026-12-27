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

import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.SoilCondition;
import com.projek.bsoilapp.ui.MainActivity;

/**
 * Informational warning modal shown once per soil-condition transition into
 * Basah or Banjir. It only notifies the user; pump control stays with the
 * sensor mode and the ESP8266.
 */
public final class WarningDialogFragment extends DialogFragment {

    private static final String ARG_CONDITION = "condition";
    public static final String TAG = "warning_dialog";

    private SoilCondition condition = SoilCondition.BASAH;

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
        View layoutWarningIcon = view.findViewById(R.id.layoutWarningIcon);
        ImageView ivWarningIcon = view.findViewById(R.id.ivWarningIcon);
        ImageButton btnClose = view.findViewById(R.id.btnWarningClose);
        TextView tvTitle = view.findViewById(R.id.tvWarningTitle);
        TextView tvMessage = view.findViewById(R.id.tvWarningMessage);

        final boolean flood = condition == SoilCondition.BANJIR;
        int iconBackground = color(flood ? R.color.red_100 : R.color.orange_100);
        int iconTint = color(flood ? R.color.red_600 : R.color.orange_600);
        tvTitle.setText(flood ? R.string.warning_flood_title : R.string.warning_wet_title);
        tvMessage.setText(flood ? R.string.warning_flood_message : R.string.warning_wet_message);
        ivWarningIcon.setImageResource(flood
                ? R.drawable.ic_soil_flood : R.drawable.ic_soil_wet);
        ivWarningIcon.setImageTintList(ColorStateList.valueOf(iconTint));
        ViewCompat.setBackgroundTintList(layoutWarningIcon,
                ColorStateList.valueOf(iconBackground));

        btnClose.setOnClickListener(v -> {
            stopAlertInActivity();
            dismiss();
        });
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

    private void stopAlertInActivity() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).stopWarningAlert(this);
        }
    }

    private int color(@ColorRes int resource) {
        return ContextCompat.getColor(requireContext(), resource);
    }
}
