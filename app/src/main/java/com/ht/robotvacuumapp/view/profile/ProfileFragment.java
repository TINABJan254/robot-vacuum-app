package com.ht.robotvacuumapp.view.profile;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import com.ht.robotvacuumapp.R;
import com.ht.robotvacuumapp.api.dto.UserDto;
import com.ht.robotvacuumapp.model.repository.AuthRepository;
import com.ht.robotvacuumapp.view.home.MainActivity;
import com.ht.robotvacuumapp.viewmodel.profile.ProfileUiState;
import com.ht.robotvacuumapp.viewmodel.profile.ProfileViewModel;

public class ProfileFragment extends Fragment {
    private ProfileViewModel viewModel;
    private View feedback, progress, retry, logout;
    private TextView feedbackText;

    public ProfileFragment() { super(R.layout.fragment_profile); }

    @Override public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        feedback = view.findViewById(R.id.layout_profile_feedback);
        progress = view.findViewById(R.id.progress_profile);
        feedbackText = view.findViewById(R.id.tv_profile_feedback);
        retry = view.findViewById(R.id.btn_retry_profile);
        logout = view.findViewById(R.id.btn_profile_logout);
        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @NonNull @Override public <T extends ViewModel> T create(@NonNull Class<T> type) {
                return type.cast(new ProfileViewModel(new AuthRepository(requireContext())));
            }
        }).get(ProfileViewModel.class);
        retry.setOnClickListener(v -> viewModel.loadProfile());
        logout.setOnClickListener(v -> viewModel.logout());
        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
    }

    private void render(ProfileUiState state) {
        if (state.requiresLogin) {
            ((MainActivity) requireActivity()).openLogin(state.error);
            return;
        }
        UserDto account = state.account;
        String name = account == null ? null : account.getName();
        String username = account == null ? null : account.getUsername();
        String role = account == null ? null : account.getRole();
        if ("ADMIN".equals(role)) role = "Quản trị viên";
        else if ("USER".equals(role)) role = "Người dùng";
        setText(R.id.tv_profile_name, name);
        setText(R.id.tv_profile_full_name, name);
        setText(R.id.tv_profile_login_name, username);
        setText(R.id.tv_profile_role_badge, role);
        setText(R.id.tv_profile_role, role);
        boolean busy = state.isLoading || state.isLoggingOut;
        feedback.setVisibility(busy || state.error != null ? View.VISIBLE : View.GONE);
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        feedbackText.setText(state.error != null ? state.error
                : state.isLoggingOut ? "Đang đăng xuất…" : "Đang tải thông tin tài khoản…");
        retry.setVisibility(state.error != null && !busy ? View.VISIBLE : View.GONE);
        logout.setEnabled(!state.isLoggingOut);
        ((MainActivity) requireActivity()).setNavigationEnabled(!state.isLoggingOut);
    }

    private void setText(int id, String value) {
        ((TextView) requireView().findViewById(id)).setText(value == null || value.trim().isEmpty() ? "—" : value);
    }

    @Override public void onDestroyView() {
        feedback = progress = retry = logout = null;
        feedbackText = null;
        super.onDestroyView();
    }
}
