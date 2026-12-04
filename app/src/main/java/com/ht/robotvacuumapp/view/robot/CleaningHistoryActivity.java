package com.ht.robotvacuumapp.view.robot;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ht.robotvacuumapp.R;
import com.ht.robotvacuumapp.api.dto.TaskResponse;
import com.ht.robotvacuumapp.model.repository.AuthRepository;
import com.ht.robotvacuumapp.model.repository.TaskRepository;
import com.ht.robotvacuumapp.view.auth.LoginActivity;
import com.ht.robotvacuumapp.viewmodel.robot.CleaningHistoryUiState;
import com.ht.robotvacuumapp.viewmodel.robot.CleaningHistoryViewModel;

import java.util.ArrayList;
import java.util.List;

public class CleaningHistoryActivity extends AppCompatActivity {

    public static final String EXTRA_ROBOT_NAME = "extra_robot_name";
    public static final String EXTRA_ROBOT_ID = "extra_robot_id";

    private TextView tvTotalTimes;
    private TextView tvTotalDuration;
    private RecyclerView rvCleaningHistory;
    private LinearLayoutManager layoutManager;
    private CleaningHistoryAdapter adapter;
    private CleaningHistoryViewModel viewModel;
    private View initialState, progress, retry, footer, moreProgress, moreRetry;
    private View refresh, summaryState, summaryProgress, summaryRetry;
    private TextView feedback, moreText, summaryFeedback;
    private boolean navigatingToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cleaning_history);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.cleaning_history_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @NonNull @Override public <T extends ViewModel> T create(@NonNull Class<T> type) {
                return type.cast(new CleaningHistoryViewModel(getIntent().getStringExtra(EXTRA_ROBOT_ID),
                        new TaskRepository(getApplicationContext()), new AuthRepository(getApplicationContext())));
            }
        }).get(CleaningHistoryViewModel.class);
        tvTotalTimes = findViewById(R.id.tv_total_times);
        tvTotalDuration = findViewById(R.id.tv_total_duration);
        initialState = findViewById(R.id.history_initial_state);
        progress = findViewById(R.id.history_progress);
        retry = findViewById(R.id.history_retry);
        feedback = findViewById(R.id.history_feedback);
        footer = findViewById(R.id.history_footer);
        moreProgress = findViewById(R.id.history_more_progress);
        moreRetry = findViewById(R.id.history_more_retry);
        moreText = findViewById(R.id.history_more_text);
        refresh = findViewById(R.id.history_refresh);
        summaryState = findViewById(R.id.history_summary_state);
        summaryProgress = findViewById(R.id.history_summary_progress);
        summaryRetry = findViewById(R.id.history_summary_retry);
        summaryFeedback = findViewById(R.id.history_summary_feedback);
        rvCleaningHistory = findViewById(R.id.rv_cleaning_history);
        layoutManager = new LinearLayoutManager(this);
        adapter = new CleaningHistoryAdapter();
        rvCleaningHistory.setLayoutManager(layoutManager);
        rvCleaningHistory.setAdapter(adapter);
        rvCleaningHistory.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView view, int dx, int dy) { maybeLoadMore(); }
        });
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        retry.setOnClickListener(v -> viewModel.retry());
        moreRetry.setOnClickListener(v -> viewModel.retry());
        refresh.setOnClickListener(v -> viewModel.refresh());
        summaryRetry.setOnClickListener(v -> viewModel.retrySummary());
        viewModel.getUiState().observe(this, this::render);
    }

    private void render(CleaningHistoryUiState state) {
        if (state.requiresLogin) {
            if (!navigatingToLogin) {
                navigatingToLogin = true;
                Toast.makeText(this, state.error, Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                finish();
            }
            return;
        }
        List<CleaningHistoryItem> items = new ArrayList<>();
        for (TaskResponse task : state.tasks) {
            items.add(new CleaningHistoryItem(task));
        }
        adapter.submitList(items, () -> rvCleaningHistory.post(this::maybeLoadMore));
        tvTotalTimes.setText(state.summary != null ? String.valueOf(state.summary.getCompletedTasks()) : "--");
        if (state.summary != null) {
            long seconds = state.summary.getTotalDurationSeconds();
            tvTotalDuration.setText(getString(R.string.history_duration_format, seconds / 3600, seconds / 60 % 60));
        } else {
            tvTotalDuration.setText("--");
        }
        summaryState.setVisibility(state.isLoadingSummary || state.summaryError != null ? View.VISIBLE : View.GONE);
        summaryProgress.setVisibility(state.isLoadingSummary ? View.VISIBLE : View.GONE);
        summaryFeedback.setText(state.summaryError != null ? state.summaryError : getString(R.string.history_summary_loading));
        summaryRetry.setVisibility(state.summaryError != null && !state.isLoadingSummary ? View.VISIBLE : View.GONE);
        refresh.setEnabled(viewModel.hasValidRobot() && !state.isLoading && !state.isLoadingSummary);
        boolean empty = state.tasks.isEmpty();
        initialState.setVisibility(empty ? View.VISIBLE : View.GONE);
        progress.setVisibility(empty && state.isLoading ? View.VISIBLE : View.GONE);
        feedback.setText(state.error != null ? state.error
                : getString(state.isLoading ? R.string.history_loading : R.string.history_empty));
        retry.setVisibility(empty && state.error != null && viewModel.hasValidRobot() ? View.VISIBLE : View.GONE);
        footer.setVisibility(!empty && (state.isLoading || state.error != null) ? View.VISIBLE : View.GONE);
        moreProgress.setVisibility(state.isLoading ? View.VISIBLE : View.GONE);
        moreText.setText(state.error != null ? state.error : getString(R.string.history_loading_more));
        moreRetry.setVisibility(state.error != null ? View.VISIBLE : View.GONE);
    }

    private void maybeLoadMore() {
        if (isFinishing() || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) return;
        CleaningHistoryUiState state = viewModel.getUiState().getValue();
        if (!state.tasks.isEmpty() && layoutManager.findLastVisibleItemPosition() >= adapter.getItemCount() - 4) {
            viewModel.loadNextPage();
        }
    }

    @Override protected void onStart() {
        super.onStart();
        rvCleaningHistory.post(this::maybeLoadMore);
    }
}
