package com.ht.robotvacuumapp.view.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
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
        holder.id.setText("#" + robot.getId());
        holder.name.setText(robot.getName());
        holder.code.setText(robot.getPairCode());
        holder.owner.setText(robot.getUserId() == null ? "Chưa có chủ" : String.valueOf(robot.getUserId()));
        holder.edit.setEnabled(enabled);
        holder.delete.setEnabled(enabled);
        holder.edit.setOnClickListener(v -> listener.onEdit(robot.getId()));
        holder.delete.setOnClickListener(v -> listener.onDelete(robot.getId()));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView id, name, code, owner;
        final View edit, delete;
        Holder(View view) {
            super(view);
            id = view.findViewById(R.id.tv_robot_id);
            name = view.findViewById(R.id.tv_robot_name);
            code = view.findViewById(R.id.tv_pair_code);
            owner = view.findViewById(R.id.tv_user_id);
            edit = view.findViewById(R.id.btn_edit_robot);
            delete = view.findViewById(R.id.btn_delete_robot);
        }
    }
}
