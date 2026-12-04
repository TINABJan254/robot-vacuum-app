package com.ht.robotvacuumapp.view.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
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
        holder.id.setText("#" + user.getId());
        holder.name.setText(user.getName());
        holder.username.setText(user.getUsername());
        holder.role.setText(user.getRole());
        holder.edit.setEnabled(enabled);
        holder.delete.setEnabled(enabled);
        holder.edit.setOnClickListener(v -> listener.onEdit(user));
        holder.delete.setOnClickListener(v -> listener.onDelete(user));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView id;
        final TextView name;
        final TextView username;
        final TextView role;
        final View edit;
        final View delete;

        Holder(View view) {
            super(view);
            id = view.findViewById(R.id.tv_user_id);
            name = view.findViewById(R.id.tv_user_name);
            username = view.findViewById(R.id.tv_username);
            role = view.findViewById(R.id.tv_user_role);
            edit = view.findViewById(R.id.btn_edit_user);
            delete = view.findViewById(R.id.btn_delete_user);
        }
    }
}
