package com.ht.robotvacuumapp.view.robot;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.ht.robotvacuumapp.R;

public class CleaningHistoryAdapter extends ListAdapter<CleaningHistoryItem, CleaningHistoryAdapter.HistoryViewHolder> {

    public CleaningHistoryAdapter() {
        super(new DiffUtil.ItemCallback<CleaningHistoryItem>() {
            @Override public boolean areItemsTheSame(@NonNull CleaningHistoryItem oldItem, @NonNull CleaningHistoryItem newItem) {
                return oldItem.getId() == newItem.getId();
            }
            @Override public boolean areContentsTheSame(@NonNull CleaningHistoryItem oldItem, @NonNull CleaningHistoryItem newItem) {
                return oldItem.getDateTime().equals(newItem.getDateTime())
                        && oldItem.getFormattedDetails().equals(newItem.getFormattedDetails());
            }
        });
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cleaning_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        CleaningHistoryItem item = getItem(position);
        holder.tvDateTime.setText(item.getDateTime());
        holder.tvDetails.setText(item.getFormattedDetails());

        holder.viewDot.setBackgroundResource(item.isCompleted()
                ? R.drawable.bg_dot_history_green : R.drawable.bg_dot_history_orange);
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        final View viewDot;
        final TextView tvDateTime;
        final TextView tvDetails;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            viewDot = itemView.findViewById(R.id.view_status_dot);
            tvDateTime = itemView.findViewById(R.id.tv_history_date_time);
            tvDetails = itemView.findViewById(R.id.tv_history_details);
        }
    }
}
