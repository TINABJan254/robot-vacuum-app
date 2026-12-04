package com.ht.robotvacuumapp.api.dto;

import com.google.gson.annotations.SerializedName;

public final class TaskSummaryResponse {
    @SerializedName("completedTasks") private long completedTasks;
    @SerializedName("totalDurationSeconds") private long totalDurationSeconds;

    public long getCompletedTasks() { return completedTasks; }
    public long getTotalDurationSeconds() { return totalDurationSeconds; }
}
