package com.ht.robotvacuumapp.api.dto;

import com.google.gson.annotations.SerializedName;

public final class TaskResponse {
    @SerializedName("id") private Long id;
    @SerializedName("robotId") private Long robotId;
    @SerializedName("type") private String type;
    @SerializedName("status") private String status;
    @SerializedName("startedAt") private String startedAt;
    @SerializedName("finishedAt") private String finishedAt;

    public long getId() { return id; }
    public long getRobotId() { return robotId; }
    public String getType() { return type; }
    public boolean isCompleted() { return "COMPLETED".equals(status); }
    public long getStartedAtMillis() {
        return JsonResponseValues.timestamp(startedAt).movePointRight(3).longValue();
    }
    public long getDurationMillis() {
        if (!isCompleted() || finishedAt == null) return 0;
        return JsonResponseValues.timestamp(finishedAt).movePointRight(3).longValue() - getStartedAtMillis();
    }

}
