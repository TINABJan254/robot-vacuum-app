package com.ht.robotvacuumapp.view.admin;

import android.os.Bundle;
import android.app.AlertDialog;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.ht.robotvacuumapp.model.repository.AdminRobotRepository;
import com.ht.robotvacuumapp.model.repository.AuthRepository;
import com.ht.robotvacuumapp.view.auth.LoginActivity;
import com.ht.robotvacuumapp.viewmodel.admin.AdminRobotsUiState;
import com.ht.robotvacuumapp.viewmodel.admin.AdminRobotsUiState.Dialog;
import com.ht.robotvacuumapp.viewmodel.admin.AdminRobotsViewModel;

public class AdminRobotsActivity extends AppCompatActivity {
    private AdminRobotsViewModel viewModel;
    private AdminRobotAdapter adapter;
    private View add, refresh, retry, loadMore, progress, back;
    private EditText searchInput;
    private TextView feedback;
    private AlertDialog dialog;
    private View dialogContent;
    private EditText name, code, owner;
    private Dialog dialogType = Dialog.NONE;
    private final OnBackPressedCallback blockBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            /* Wait for the pending write. */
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
        setContentView(R.layout.activity_admin_robots);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.admin_robots_root), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        back = findViewById(R.id.btn_back);
        add = findViewById(R.id.btn_add_robot);
        refresh = findViewById(R.id.btn_refresh_admin_robots);
        retry = findViewById(R.id.btn_retry_admin_robots);
        loadMore = findViewById(R.id.btn_more_admin_robots);
        progress = findViewById(R.id.progress_admin_robots);
        feedback = findViewById(R.id.tv_admin_robots_feedback);
        searchInput = findViewById(R.id.edt_search_robot);
        RecyclerView list = findViewById(R.id.rv_admin_robots);
        LinearLayoutManager manager = new LinearLayoutManager(this);
        list.setLayoutManager(manager);
        MaterialDividerItemDecoration divider = new MaterialDividerItemDecoration(this, RecyclerView.VERTICAL);
        divider.setDividerColor(getColor(R.color.divider_line));
        divider.setLastItemDecorated(false);
        list.addItemDecoration(divider);
        adapter = new AdminRobotAdapter(new AdminRobotAdapter.Listener() {
            @Override
            public void onEdit(long id) {
                viewModel.openEdit(id);
            }

            @Override
            public void onDelete(long id) {
                viewModel.openDelete(id);
            }
        });
        list.setAdapter(adapter);
        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @NonNull
            @Override
            public <T extends ViewModel> T create(@NonNull Class<T> type) {
                return type.cast(new AdminRobotsViewModel(new AdminRobotRepository(getApplicationContext()),
                        new AuthRepository(getApplicationContext())));
            }
        }).get(AdminRobotsViewModel.class);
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
        add.setOnClickListener(v -> viewModel.openCreate());
        refresh.setOnClickListener(v -> viewModel.refresh());
        retry.setOnClickListener(v -> viewModel.retryList());
        loadMore.setOnClickListener(v -> viewModel.loadNextPage());
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recycler, int dx, int dy) {
                if (dy > 0 && manager.findLastVisibleItemPosition() >= adapter.getItemCount() - 3
                        && viewModel.getUiState().getValue().listError == null) {
                    viewModel.loadNextPage();
                }
            }
        });
        getOnBackPressedDispatcher().addCallback(this, blockBack);
        viewModel.getUiState().observe(this, this::render);
    }

    private void render(AdminRobotsUiState s) {
        if (s.requiresLogin) {
            openLogin(s.message);
            return;
        }
        boolean actions = !s.writing && s.dialog == Dialog.NONE;
        adapter.submit(s.robots, actions);
        searchInput.setEnabled(actions);
        add.setEnabled(actions);
        refresh.setEnabled(actions && !s.loading);
        back.setEnabled(!s.writing);
        blockBack.setEnabled(s.writing);
        progress.setVisibility(s.loading ? View.VISIBLE : View.GONE);
        boolean empty = s.robots.isEmpty() && !s.loading && s.listError == null;
        feedback.setVisibility(s.loading || s.listError != null || empty ? View.VISIBLE : View.GONE);
        if (s.listError != null) {
            feedback.setText(s.listError);
        } else if (s.loading) {
            feedback.setText("Đang tải…");
        } else if (!s.query.isEmpty()) {
            feedback.setText("Không tìm thấy kết quả");
        } else {
            feedback.setText("Chưa có robot");
        }
        retry.setVisibility(s.listError != null && !s.loading ? View.VISIBLE : View.GONE);
        retry.setEnabled(actions);
        loadMore.setVisibility(s.hasMore && s.listError == null ? View.VISIBLE : View.GONE);
        loadMore.setEnabled(actions && !s.loading);
        renderDialog(s);
        if (s.message != null) {
            viewModel.acknowledgeMessage();
            Toast.makeText(this, s.message, Toast.LENGTH_LONG).show();
        }
    }

    private void renderDialog(AdminRobotsUiState s) {
        if (s.dialog == Dialog.NONE) {
            dismissDialog();
            return;
        }
        if (dialog == null || dialogType != s.dialog) {
            dismissDialog();
            createDialog(s);
        }
        dialog.setCancelable(!s.writing);
        dialog.setCanceledOnTouchOutside(!s.writing);
        if (s.dialog == Dialog.DELETE) {
            showError(R.id.tv_confirm_error, s.formError);
            dialogContent.findViewById(R.id.btn_confirm_cancel).setEnabled(!s.writing);
            dialogContent.findViewById(R.id.btn_confirm_delete).setEnabled(!s.writing);
        } else {
            name.setEnabled(!s.writing);
            code.setEnabled(!s.writing);
            name.setError(s.nameError);
            code.setError(s.codeError);
            if (owner != null) {
                owner.setEnabled(!s.writing);
                owner.setError(s.userError);
            }
            showError(R.id.tv_form_error, s.formError);
            dialogContent.findViewById(R.id.btn_dialog_cancel).setEnabled(!s.writing);
            dialogContent.findViewById(R.id.btn_dialog_save).setEnabled(!s.writing);
        }
    }

    private void createDialog(AdminRobotsUiState s) {
        dialogType = s.dialog;
        int layout = s.dialog == Dialog.DELETE
                ? R.layout.dialog_admin_confirm_delete
                : s.dialog == Dialog.CREATE
                        ? R.layout.dialog_admin_add_robot
                        : R.layout.dialog_admin_edit_robot;
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        dialogContent = getLayoutInflater().inflate(layout, scroll, false);
        scroll.addView(dialogContent);
        if (s.dialog == Dialog.DELETE) {
            dialogContent.findViewById(R.id.btn_confirm_delete).setOnClickListener(v -> viewModel.confirmDelete());
            dialogContent.findViewById(R.id.btn_confirm_cancel).setOnClickListener(v -> viewModel.closeDialog());
        } else {
            name = dialogContent.findViewById(R.id.edt_robot_name);
            code = dialogContent.findViewById(R.id.edt_pair_code);
            owner = dialogContent.findViewById(R.id.edt_user_id);
            name.setText(s.draftName);
            code.setText(s.draftCode);
            if (owner != null) {
                owner.setText(s.draftUserId);
            }
            if (s.dialog == Dialog.EDIT) {
                ((TextView) dialogContent.findViewById(R.id.edt_robot_id)).setText(String.valueOf(s.selectedId));
            }
            TextWatcher watcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence text, int start, int before, int count) {
                    viewModel.updateDraft(name.getText().toString(), code.getText().toString(),
                            owner == null ? "" : owner.getText().toString());
                }

                @Override
                public void afterTextChanged(Editable text) {
                }
            };
            name.addTextChangedListener(watcher);
            code.addTextChangedListener(watcher);
            if (owner != null) {
                owner.addTextChangedListener(watcher);
            }
            dialogContent.findViewById(R.id.btn_dialog_save).setOnClickListener(v -> viewModel.save());
            dialogContent.findViewById(R.id.btn_dialog_cancel).setOnClickListener(v -> viewModel.closeDialog());
        }
        dialog = new AlertDialog.Builder(this).setView(scroll).create();
        dialog.setOnCancelListener(ignored -> viewModel.closeDialog());
        dialog.show();
    }

    private void showError(int id, String message) {
        TextView error = dialogContent.findViewById(id);
        error.setText(message);
        error.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private void dismissDialog() {
        if (dialog != null) {
            dialog.setOnCancelListener(null);
            dialog.dismiss();
        }
        dialog = null;
        dialogContent = null;
        name = code = owner = null;
        dialogType = Dialog.NONE;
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
