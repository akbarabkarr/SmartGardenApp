package com.projek.bsoilapp.ui.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.ActivityItem;
import com.projek.bsoilapp.util.UiFormat;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact activity list: colored icon + short title + relative time.
 */
public final class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ActivityViewHolder> {

    private final List<ActivityItem> items = new ArrayList<>();
    private long nowMillis;

    public void submit(@NonNull List<ActivityItem> newItems, long now) {
        items.clear();
        items.addAll(newItems);
        nowMillis = now;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ActivityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_activity, parent, false);
        return new ActivityViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ActivityViewHolder holder, int position) {
        holder.bind(items.get(position), nowMillis);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ActivityViewHolder extends RecyclerView.ViewHolder {

        private final View iconBackground;
        private final ImageView icon;
        private final TextView title;
        private final TextView time;

        ActivityViewHolder(@NonNull View itemView) {
            super(itemView);
            iconBackground = itemView.findViewById(R.id.itemActivityIconBackground);
            icon = itemView.findViewById(R.id.itemActivityIcon);
            title = itemView.findViewById(R.id.itemActivityTitle);
            time = itemView.findViewById(R.id.itemActivityTime);
        }

        void bind(ActivityItem item, long nowMillis) {
            Context context = itemView.getContext();
            int iconRes;
            int accentRes;
            int backgroundRes;
            int titleRes;

            switch (item.getType()) {
                case PUMP_ON:
                    iconRes = R.drawable.ic_pump;
                    accentRes = R.color.green_700;
                    backgroundRes = R.color.green_100;
                    titleRes = R.string.activity_pump_on;
                    break;
                case PUMP_OFF:
                    iconRes = R.drawable.ic_pump_off;
                    accentRes = R.color.slate_600;
                    backgroundRes = R.color.slate_100;
                    titleRes = R.string.activity_pump_off;
                    break;
                case CONDITION_DRY:
                    iconRes = R.drawable.ic_soil_dry;
                    accentRes = R.color.orange_700;
                    backgroundRes = R.color.orange_100;
                    titleRes = R.string.activity_condition_dry;
                    break;
                case CONDITION_WET:
                    iconRes = R.drawable.ic_soil_wet;
                    accentRes = R.color.green_700;
                    backgroundRes = R.color.green_100;
                    titleRes = R.string.activity_condition_wet;
                    break;
                case CONDITION_FLOOD:
                default:
                    iconRes = R.drawable.ic_soil_flood;
                    accentRes = R.color.red_700;
                    backgroundRes = R.color.red_100;
                    titleRes = R.string.activity_condition_flood;
                    break;
            }

            icon.setImageResource(iconRes);
            icon.setImageTintList(ColorStateList.valueOf(color(context, accentRes)));
            iconBackground.setBackgroundTintList(
                    ColorStateList.valueOf(color(context, backgroundRes)));
            title.setText(titleRes);
            time.setText(UiFormat.formatCompactRelativeAge(
                    context, item.getTimestampMillis(), nowMillis));
        }

        private static int color(Context context, @ColorRes int resource) {
            return ContextCompat.getColor(context, resource);
        }
    }
}
