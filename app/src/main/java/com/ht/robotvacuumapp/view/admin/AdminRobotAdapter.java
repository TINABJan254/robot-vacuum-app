package com.ht.robotvacuumapp.view.admin;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;
import com.ht.robotvacuumapp.R;
import com.ht.robotvacuumapp.api.dto.RobotResponse;
import java.util.*;

public class AdminRobotAdapter extends RecyclerView.Adapter<AdminRobotAdapter.Holder> {
    public interface Listener {
        void onEdit(long id);
        void onDelete(long id);
    }

    private final Listener listener;
    private List<RobotResponse> robots = Collections.emptyList();
    private boolean enabled = true;

    public AdminRobotAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<RobotResponse> robots, boolean enabled) {
        if (this.robots.equals(robots) && this.enabled == enabled) {
            return;
        }
        this.robots = new ArrayList<>(robots);
        this.enabled = enabled;
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return robots.get(position).getId();
    }

    @Override
    public int getItemCount() {
        return robots.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_robot, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        RobotResponse robot = robots.get(position);
        Long userId = robot.getUserId();
        holder.recordId.setText("#" + robot.getId());
        holder.name.setText(robot.getName());
        holder.pairCode.setText(robot.getPairCode());
        holder.ownerId.setText(userId == null ? "Chưa có chủ" : userId.toString());
        holder.actions.setEnabled(enabled);
        holder.actions.setOnClickListener(anchor -> {
            PopupMenu menu = new PopupMenu(anchor.getContext(), anchor, Gravity.END);
            menu.inflate(R.menu.admin_record_actions);
            menu.setOnMenuItemClickListener(item -> {
                if (!enabled || holder.getBindingAdapterPosition() == RecyclerView.NO_POSITION
                        || holder.getItemId() != robot.getId()) {
                    return false;
                }
                if (item.getItemId() == R.id.action_admin_edit) {
                    listener.onEdit(robot.getId());
                    return true;
                }
                if (item.getItemId() == R.id.action_admin_delete) {
                    listener.onDelete(robot.getId());
                    return true;
                }
                return false;
            });
            menu.show();
        });
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView recordId;
        final TextView name;
        final TextView pairCode;
        final TextView ownerId;
        final View actions;

        Holder(View view) {
            super(view);
            recordId = view.findViewById(R.id.tv_admin_record_id);
            name = view.findViewById(R.id.tv_admin_record_name);
            pairCode = view.findViewById(R.id.tv_admin_robot_pair_code);
            ownerId = view.findViewById(R.id.tv_admin_robot_owner_id);
            actions = view.findViewById(R.id.btn_admin_record_actions);
        }
    }
}
