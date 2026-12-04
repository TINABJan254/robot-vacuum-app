package com.ht.robotvacuumapp.viewmodel.robot;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.ht.robotvacuumapp.api.dto.TaskPageResponse;
import com.ht.robotvacuumapp.api.dto.TaskResponse;
import com.ht.robotvacuumapp.api.dto.TaskSummaryResponse;
import com.ht.robotvacuumapp.model.repository.AuthRepository;
import com.ht.robotvacuumapp.model.repository.TaskRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class CleaningHistoryViewModel extends ViewModel {
    private final TaskRepository repository;
    private final AuthRepository auth;
    private final Long robotId;
    private final MutableLiveData<CleaningHistoryUiState> state;
    private int nextPage;
    private boolean cleared;
    private long listOperation, summaryOperation;

    public CleaningHistoryViewModel(String id, TaskRepository repository, AuthRepository auth) {
        this.repository = repository;
        this.auth = auth;
        robotId = parseId(id);
        CleaningHistoryUiState.Builder initial = new CleaningHistoryUiState.Builder();
        initial.hasMore = robotId != null;
        if (robotId == null) initial.error = "Thiếu ID robot hợp lệ. Vui lòng chọn lại robot từ danh sách.";
        state = new MutableLiveData<>(initial.build());
        loadNextPage();
        retrySummary();
    }

    private Long parseId(String value) {
        try {
            if (value == null || !value.matches("[0-9]+")) return null;
            long id = Long.parseLong(value);
            return id > 0 ? id : null;
        } catch (NumberFormatException error) { return null; }
    }

    public LiveData<CleaningHistoryUiState> getUiState() { return state; }
    public boolean hasValidRobot() { return robotId != null; }

    public void loadNextPage() {
        if (state.getValue().error == null) loadPage();
    }

    public void retry() { loadPage(); }

    public void refresh() {
        CleaningHistoryUiState current = state.getValue();
        if (!usable() || current.isLoading || current.isLoadingSummary) return;
        ++listOperation;
        ++summaryOperation;
        repository.cancelPendingRequests();
        nextPage = 0;
        state.setValue(new CleaningHistoryUiState.Builder().build());
        loadPage();
        retrySummary();
    }

    private boolean usable() { return !cleared && robotId != null && !state.getValue().requiresLogin; }

    public void retrySummary() {
        if (!usable() || state.getValue().isLoadingSummary) return;
        long operation = ++summaryOperation;
        CleaningHistoryUiState.Builder b = state.getValue().toBuilder();
        b.isLoadingSummary = true;
        b.summaryError = null;
        state.setValue(b.build());
        repository.getSummary(robotId, new TaskRepository.SummaryCallback() {
            @Override public void onSuccess(TaskSummaryResponse summary) {
                if (!usable() || operation != summaryOperation) return;
                CleaningHistoryUiState.Builder next = state.getValue().toBuilder();
                next.summary = summary;
                next.isLoadingSummary = false;
                next.summaryError = null;
                state.setValue(next.build());
            }

            @Override public void onError(int status, String message) {
                if (!usable() || operation != summaryOperation) return;
                if (status == 401) { expireSession(message); return; }
                CleaningHistoryUiState.Builder next = state.getValue().toBuilder();
                next.isLoadingSummary = false;
                next.summaryError = message;
                state.setValue(next.build());
            }
        });
    }

    private void loadPage() {
        CleaningHistoryUiState current = state.getValue();
        if (!usable() || current.isLoading || !current.hasMore) return;
        long operation = ++listOperation;
        CleaningHistoryUiState.Builder b = current.toBuilder();
        b.isLoading = true;
        b.error = null;
        state.setValue(b.build());
        repository.getTasks(robotId, nextPage, new TaskRepository.Callback() {
            @Override public void onSuccess(TaskPageResponse page) {
                if (!usable() || operation != listOperation) return;
                Map<Long, TaskResponse> merged = new LinkedHashMap<>();
                for (TaskResponse task : state.getValue().tasks) merged.put(task.getId(), task);
                for (TaskResponse task : page.getContent()) merged.put(task.getId(), task);
                nextPage++;
                CleaningHistoryUiState.Builder next = state.getValue().toBuilder();
                next.tasks = new ArrayList<>(merged.values());
                next.totalElements = page.getTotalElements();
                next.isLoading = false;
                next.loaded = true;
                next.hasMore = !page.isLast();
                next.error = null;
                state.setValue(next.build());
            }

            @Override public void onError(int status, String message) {
                if (!usable() || operation != listOperation) return;
                if (status == 401) { expireSession(message); return; }
                CleaningHistoryUiState.Builder next = state.getValue().toBuilder();
                next.isLoading = false;
                next.error = message;
                state.setValue(next.build());
            }
        });
    }

    private void expireSession(String message) {
        ++listOperation;
        ++summaryOperation;
        repository.cancelPendingRequests();
        auth.logout();
        CleaningHistoryUiState.Builder b = new CleaningHistoryUiState.Builder();
        b.hasMore = false;
        b.requiresLogin = true;
        b.error = message;
        state.setValue(b.build());
    }

    @Override protected void onCleared() {
        cleared = true;
        ++listOperation;
        ++summaryOperation;
        repository.cancelPendingRequests();
    }
}
