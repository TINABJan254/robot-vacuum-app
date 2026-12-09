package com.ht.robotvacuumapp.view.admin;

import android.os.Bundle;
import android.app.AlertDialog;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.ht.robotvacuumapp.R;
import com.ht.robotvacuumapp.model.local.TokenManager;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.divider.MaterialDividerItemDecoration;
import com.ht.robotvacuumapp.model.repository.AdminUserRepository;
import com.ht.robotvacuumapp.model.repository.AuthRepository;
import com.ht.robotvacuumapp.view.auth.LoginActivity;
import com.ht.robotvacuumapp.viewmodel.admin.AdminUsersUiState;
import com.ht.robotvacuumapp.api.dto.UserDto;
import com.ht.robotvacuumapp.viewmodel.admin.AdminUsersViewModel;

public class AdminUsersActivity extends AppCompatActivity {
    private AdminUsersViewModel viewModel;
    private AdminUserAdapter adapter;
    private View add;
    private View refresh;
    private View retry;
    private View loadMore;
    private View progress;
    private View back;
    private EditText searchInput;
    private TextView feedback;
    private AlertDialog dialog;
    private View dialogContent;
    private EditText name;
    private EditText username;
    private EditText password;
    private final OnBackPressedCallback blockBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            // Chờ request ghi hoàn tất trước khi rời màn hình.
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TokenManager tokens = TokenManager.getInstance(this);
        if (!tokens.isLoggedIn() || !"ADMIN".equals(tokens.getUserRole())) {
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_users);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.admin_users_root), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        back = findViewById(R.id.btn_back);
        add = findViewById(R.id.btn_add_user);
        refresh = findViewById(R.id.btn_refresh_admin_users);
        retry = findViewById(R.id.btn_retry_admin_users);
        loadMore = findViewById(R.id.btn_more_admin_users);
        progress = findViewById(R.id.progress_admin_users);
        feedback = findViewById(R.id.tv_admin_users_feedback);
        searchInput = findViewById(R.id.edt_search_user);
        RecyclerView list = findViewById(R.id.rv_admin_users);
        LinearLayoutManager manager = new LinearLayoutManager(this);
        list.setLayoutManager(manager);
        MaterialDividerItemDecoration divider = new MaterialDividerItemDecoration(this, RecyclerView.VERTICAL);
        divider.setDividerColor(getColor(R.color.divider_line));
        divider.setLastItemDecorated(false);
        list.addItemDecoration(divider);
        adapter = new AdminUserAdapter(new AdminUserAdapter.Listener() {
            @Override
            public void onEdit(UserDto user) {
                showUserForm(user);
            }

            @Override
            public void onDelete(UserDto user) {
                showDeleteDialog(user);
            }
        });
        list.setAdapter(adapter);
        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @NonNull
            @Override
            public <T extends ViewModel> T create(@NonNull Class<T> type) {
                return type.cast(new AdminUsersViewModel(new AdminUserRepository(getApplicationContext()),
                        new AuthRepository(getApplicationContext())));
            }
        }).get(AdminUsersViewModel.class);
        searchInput.setText(viewModel.getUiState().getValue().query);
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER) {
                if (event.getAction() != KeyEvent.ACTION_UP) {
                    return true;
                }
            } else if (actionId != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }
            viewModel.search(v.getText().toString());
            WindowCompat.getInsetsController(getWindow(), v).hide(WindowInsetsCompat.Type.ime());
            v.clearFocus();
            return true;
        });
        back.setOnClickListener(v -> finish());
        add.setOnClickListener(v -> showUserForm(null));
        refresh.setOnClickListener(v -> viewModel.refresh());
        retry.setOnClickListener(v -> viewModel.retryList());
        loadMore.setOnClickListener(v -> viewModel.loadNextPage());
        getOnBackPressedDispatcher().addCallback(this, blockBack);
        viewModel.getUiState().observe(this, this::render);
    }

    private void render(AdminUsersUiState uiState) {
        if (uiState.requiresLogin) {
            openLogin(uiState.message);
            return;
        }
        if (uiState.message != null) {
            dismissDialog();
            viewModel.acknowledgeMessage();
            Toast.makeText(this, uiState.message, Toast.LENGTH_LONG).show();
        }
        boolean actions = !uiState.writing && dialog == null;
        adapter.submit(uiState.users, actions);
        searchInput.setEnabled(actions);
        add.setEnabled(actions);
        refresh.setEnabled(actions && !uiState.loading);
        back.setEnabled(!uiState.writing);
        blockBack.setEnabled(uiState.writing);
        progress.setVisibility(uiState.loading ? View.VISIBLE : View.GONE);
        String error = uiState.listError;
        if (dialog == null && uiState.formError != null) {
            error = uiState.formError;
        }
        boolean empty = uiState.users.isEmpty() && !uiState.loading && error == null;
        feedback.setVisibility(uiState.loading || error != null || empty ? View.VISIBLE : View.GONE);
        if (error != null) {
            feedback.setText(error);
        } else if (uiState.loading) {
            feedback.setText("Đang tải…");
        } else if (!uiState.query.isEmpty()) {
            feedback.setText("Không tìm thấy kết quả");
        } else {
            feedback.setText("Chưa có người dùng");
        }
        retry.setVisibility(uiState.listError != null && !uiState.loading ? View.VISIBLE : View.GONE);
        retry.setEnabled(actions);
        loadMore.setVisibility(uiState.hasMore && uiState.listError == null ? View.VISIBLE : View.GONE);
        loadMore.setEnabled(actions && !uiState.loading);
        renderDialog(uiState);
    }

    private void renderDialog(AdminUsersUiState uiState) {
        if (dialog == null) {
            return;
        }
        boolean enabled = !uiState.writing;
        dialog.setCancelable(enabled);
        dialog.setCanceledOnTouchOutside(enabled);
        dialogContent.findViewById(R.id.btn_dialog_cancel).setEnabled(enabled);
        dialogContent.findViewById(R.id.btn_dialog_confirm).setEnabled(enabled);

        TextView error = dialogContent.findViewById(R.id.tv_dialog_error);
        error.setText(uiState.formError);
        error.setVisibility(uiState.formError == null ? View.GONE : View.VISIBLE);

        if (name != null) {
            name.setEnabled(enabled);
            username.setEnabled(enabled);
            name.setError(uiState.nameError);
            username.setError(uiState.usernameError);
        }
        if (password != null) {
            password.setEnabled(enabled);
            password.setError(uiState.passwordError);
        }
    }

    private void showUserForm(UserDto user) {
        if (dialog != null || viewModel.getUiState().getValue().writing) {
            return;
        }
        viewModel.clearFormErrors();
        int layout = user == null ? R.layout.dialog_admin_add_user : R.layout.dialog_admin_edit_user;
        createDialog(layout);
        name = dialogContent.findViewById(R.id.edt_user_name);
        username = dialogContent.findViewById(R.id.edt_username);
        password = dialogContent.findViewById(R.id.edt_user_password);
        if (user != null) {
            name.setText(user.getName());
            username.setText(user.getUsername());
            ((TextView) dialogContent.findViewById(R.id.edt_user_id)).setText(String.valueOf(user.getId()));
            ((TextView) dialogContent.findViewById(R.id.edt_user_role)).setText(user.getRole());
        }
        dialogContent.findViewById(R.id.btn_dialog_confirm).setOnClickListener(v -> {
            String enteredName = name.getText().toString();
            String enteredUsername = username.getText().toString();
            if (user == null) {
                String enteredPassword = password.getText().toString();
                viewModel.createUser(enteredName, enteredUsername, enteredPassword);
            } else {
                viewModel.updateUser(user.getId(), enteredName, enteredUsername);
            }
        });
        showDialog();
    }

    private void showDeleteDialog(UserDto user) {
        if (dialog != null || viewModel.getUiState().getValue().writing) {
            return;
        }
        viewModel.clearFormErrors();
        createDialog(R.layout.dialog_admin_delete_user);
        TextView message = dialogContent.findViewById(R.id.tv_confirm_message);
        message.setText("Xóa người dùng " + user.getName() + " (ID: " + user.getId() + ")?");
        dialogContent.findViewById(R.id.btn_dialog_confirm).setOnClickListener(v -> viewModel.deleteUser(user.getId()));
        showDialog();
    }

    private void createDialog(int layout) {
        ScrollView scroll = new ScrollView(this);
        dialogContent = getLayoutInflater().inflate(layout, scroll, false);
        scroll.addView(dialogContent);
        dialog = new AlertDialog.Builder(this).setView(scroll).create();
    }

    private void showDialog() {
        dialogContent.findViewById(R.id.btn_dialog_cancel).setOnClickListener(v -> dialog.dismiss());
        dialog.setOnDismissListener(ignored -> {
            clearDialog();
            viewModel.clearFormErrors();
        });
        dialog.show();
        render(viewModel.getUiState().getValue());
    }

    private void dismissDialog() {
        if (dialog != null) {
            dialog.setOnDismissListener(null);
            dialog.dismiss();
        }
        clearDialog();
    }

    private void clearDialog() {
        dialog = null;
        dialogContent = null;
        name = null;
        username = null;
        password = null;
    }

    private void openLogin(String message) {
        if (isFinishing()) {
            return;
        }
        dismissDialog();
        if (message != null) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    @Override
    protected void onDestroy() {
        dismissDialog();
        super.onDestroy();
    }
}
