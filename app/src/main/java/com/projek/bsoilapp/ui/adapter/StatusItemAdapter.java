package com.projek.bsoilapp.ui.adapter;

import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.StatusItem;

import java.util.Objects;

/**
 * Renders the four rows inside the device status card.
 */
public final class StatusItemAdapter extends ListAdapter<StatusItem, StatusItemAdapter.StatusViewHolder> {

    private static final DiffUtil.ItemCallback<StatusItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<StatusItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull StatusItem oldItem,
                                               @NonNull StatusItem newItem) {
                    return oldItem.getType() == newItem.getType();
                }

                @Override
                public boolean areContentsTheSame(@NonNull StatusItem oldItem,
                                                  @NonNull StatusItem newItem) {
                    return TextUtils.equals(oldItem.getLabel(), newItem.getLabel())
                            && TextUtils.equals(oldItem.getValue(), newItem.getValue())
                            && TextUtils.equals(oldItem.getBadge(), newItem.getBadge())
                            && Objects.equals(oldItem.getTone(), newItem.getTone());
                }
            };

    public StatusItemAdapter() {
        super(DIFF_CALLBACK);
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getType().ordinal();
    }

    @NonNull
    @Override
    public StatusViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_device_status, parent, false);
        return new StatusViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StatusViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static final class StatusViewHolder extends RecyclerView.ViewHolder {

        private final ImageView icon;
        private final TextView label;
        private final TextView value;
        private final TextView badge;

        StatusViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.itemStatusIcon);
            label = itemView.findViewById(R.id.itemStatusLabel);
            value = itemView.findViewById(R.id.itemStatusValue);
            badge = itemView.findViewById(R.id.itemStatusBadge);
        }

        void bind(StatusItem item) {
            label.setText(item.getLabel());
            value.setText(item.getValue());
            icon.setImageResource(iconFor(item.getType()));
            icon.setImageTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(itemView.getContext(), R.color.royal_600)));

            if (TextUtils.isEmpty(item.getBadge())) {
                badge.setVisibility(View.GONE);
            } else {
                badge.setVisibility(View.VISIBLE);
                badge.setText(item.getBadge());
                int textColor;
                int backgroundColor;
                switch (item.getTone()) {
                    case SUCCESS:
                        textColor = R.color.green_700;
                        backgroundColor = R.color.green_100;
                        break;
                    case WARNING:
                        textColor = R.color.orange_700;
                        backgroundColor = R.color.orange_100;
                        break;
                    case DANGER:
                        textColor = R.color.red_700;
                        backgroundColor = R.color.red_100;
                        break;
                    case INFO:
                        textColor = R.color.royal_700;
                        backgroundColor = R.color.royal_100;
                        break;
                    case MUTED:
                    default:
                        textColor = R.color.slate_500;
                        backgroundColor = R.color.slate_100;
                        break;
                }
                badge.setTextColor(ContextCompat.getColor(itemView.getContext(), textColor));
                badge.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(itemView.getContext(), backgroundColor)));
            }
        }

        private int iconFor(StatusItem.Type type) {
            switch (type) {
                case CONNECTION:
                    return R.drawable.ic_wifi;
                case SENSOR:
                    return R.drawable.ic_sensors;
                case CONDITION:
                    return R.drawable.ic_water_drop;
                case PUMP:
                    return R.drawable.ic_pump;
                case LED_DRY:
                    return R.drawable.ic_sun;
                case LED_BASAH:
                    return R.drawable.ic_water_drop;
                case AUTO_MODE:
                    return R.drawable.ic_auto;
                case LAST_UPDATE:
                default:
                    return R.drawable.ic_schedule;
            }
        }
    }
}
