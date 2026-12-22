package com.ht.robotvacuumapp.view.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.ht.robotvacuumapp.R;
import com.ht.robotvacuumapp.api.RetrofitClient;
import com.ht.robotvacuumapp.api.dto.AdminSummaryResponse;
import com.ht.robotvacuumapp.api.service.UserApiService;
import com.ht.robotvacuumapp.model.local.TokenManager;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Management overview displayed as the first tab of the admin home. */
public class AdminManagementFragment extends Fragment {
    private Call<AdminSummaryResponse> summaryCall;

    public AdminManagementFragment() { super(R.layout.activity_admin_management); }

    @Override public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.card_manage_robots).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminRobotsActivity.class)));
        view.findViewById(R.id.card_manage_users).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AdminUsersActivity.class)));
    }

    @Override public void onResume() {
        super.onResume();
        View view = requireView();
        TextView userCount = view.findViewById(R.id.tv_user_count);
        TextView robotCount = view.findViewById(R.id.tv_robot_count);
        UserApiService service = RetrofitClient.getRetrofitInstance(requireContext()).create(UserApiService.class);
        String authorization = TokenManager.getInstance(requireContext()).getAuthHeader();

        summaryCall = service.getAdminSummary(authorization);
        summaryCall.enqueue(new Callback<AdminSummaryResponse>() {
            @Override public void onResponse(Call<AdminSummaryResponse> call, Response<AdminSummaryResponse> response) {
                if (call.isCanceled() || !response.isSuccessful()) return;
                AdminSummaryResponse summary = response.body();
                userCount.setText(String.valueOf(summary.getTotalUsers()));
                robotCount.setText(String.valueOf(summary.getTotalRobots()));
            }

            @Override public void onFailure(Call<AdminSummaryResponse> call, Throwable error) { }
        });
    }

    @Override public void onPause() {
        if (summaryCall != null) {
            summaryCall.cancel();
            summaryCall = null;
        }
        super.onPause();
    }
}
