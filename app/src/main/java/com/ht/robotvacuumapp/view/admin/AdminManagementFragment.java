package com.ht.robotvacuumapp.view.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.ht.robotvacuumapp.R;

/** Management overview displayed as the first tab of the admin home. */
public class AdminManagementFragment extends Fragment {
    public AdminManagementFragment() { super(R.layout.activity_admin_management); }

    @Override public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.card_manage_robots).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminRobotsActivity.class)));
        view.findViewById(R.id.card_manage_users).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminUsersActivity.class)));
    }
}
