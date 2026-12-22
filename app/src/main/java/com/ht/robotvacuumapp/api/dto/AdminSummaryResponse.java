package com.ht.robotvacuumapp.api.dto;

import com.google.gson.annotations.SerializedName;

public final class AdminSummaryResponse {
    @SerializedName("totalUsers") private long totalUsers;
    @SerializedName("totalRobots") private long totalRobots;

    public long getTotalUsers() { return totalUsers; }
    public long getTotalRobots() { return totalRobots; }
}
