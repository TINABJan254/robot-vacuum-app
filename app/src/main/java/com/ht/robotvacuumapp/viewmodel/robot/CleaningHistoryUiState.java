package com.ht.robotvacuumapp.viewmodel.robot;

import com.ht.robotvacuumapp.api.dto.TaskResponse;
import com.ht.robotvacuumapp.api.dto.TaskSummaryResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CleaningHistoryUiState {
    public final List<TaskResponse> tasks;
    public final long totalElements;
    public final boolean isLoading, loaded, hasMore, requiresLogin;
    public final String error;
    public final TaskSummaryResponse summary;
    public final boolean isLoadingSummary;
    public final String summaryError;

    private CleaningHistoryUiState(Builder b) {
        tasks = Collections.unmodifiableList(new ArrayList<>(b.tasks));
        totalElements = b.totalElements;
        isLoading = b.isLoading;
        loaded = b.loaded;
        hasMore = b.hasMore;
        requiresLogin = b.requiresLogin;
        error = b.error;
        summary = b.summary;
        isLoadingSummary = b.isLoadingSummary;
        summaryError = b.summaryError;
    }

    Builder toBuilder() {
        Builder b = new Builder();
        b.tasks = tasks;
        b.totalElements = totalElements;
        b.isLoading = isLoading;
        b.loaded = loaded;
        b.hasMore = hasMore;
        b.requiresLogin = requiresLogin;
        b.error = error;
        b.summary = summary;
        b.isLoadingSummary = isLoadingSummary;
        b.summaryError = summaryError;
        return b;
    }

    static final class Builder {
        List<TaskResponse> tasks = Collections.emptyList();
        long totalElements;
        boolean isLoading, loaded, hasMore = true, requiresLogin;
        String error, summaryError;
        TaskSummaryResponse summary;
        boolean isLoadingSummary;

        CleaningHistoryUiState build() { return new CleaningHistoryUiState(this); }
    }
}
