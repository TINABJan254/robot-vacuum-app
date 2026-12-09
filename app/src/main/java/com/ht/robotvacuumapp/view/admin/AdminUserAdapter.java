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
import com.ht.robotvacuumapp.api.dto.UserDto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.Holder> {
    public interface Listener {
        void onEdit(UserDto user);

        void onDelete(UserDto user);
    }

    private final Listener listener;
    private List<UserDto> users = Collections.emptyList();
    private boolean enabled = true;

    public AdminUserAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<UserDto> users, boolean enabled) {
        if (this.users.equals(users) && this.enabled == enabled) {
            return;
        }
        this.users = new ArrayList<>(users);
        this.enabled = enabled;
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return users.get(position).getId();
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        UserDto user = users.get(position);
        holder.recordId.setText("#" + user.getId());
        holder.name.setText(user.getName());
        holder.username.setText(user.getUsername());
        holder.role.setText(user.getRole());
        holder.actions.setEnabled(enabled);
        holder.actions.setOnClickListener(anchor -> {
            PopupMenu menu = new PopupMenu(anchor.getContext(), anchor, Gravity.END);
            menu.inflate(R.menu.admin_record_actions);
            menu.setOnMenuItemClickListener(item -> {
                int currentPosition = holder.getBindingAdapterPosition();
                if (!enabled || currentPosition == RecyclerView.NO_POSITION || holder.getItemId() != user.getId()) {
                    return false;
                }
                UserDto current = users.get(currentPosition);
                if (item.getItemId() == R.id.action_admin_edit) {
                    listener.onEdit(current);
                    return true;
                }
                if (item.getItemId() == R.id.action_admin_delete) {
                    listener.onDelete(current);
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
        final TextView username;
        final TextView role;
        final View actions;

        Holder(View view) {
            super(view);
            recordId = view.findViewById(R.id.tv_admin_record_id);
            name = view.findViewById(R.id.tv_admin_record_name);
            username = view.findViewById(R.id.tv_admin_user_username);
            role = view.findViewById(R.id.tv_admin_user_role);
            actions = view.findViewById(R.id.btn_admin_record_actions);
        }
    }
}
