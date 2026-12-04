package com.ht.robotvacuumapp.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public final class TaskPageResponse {
    @SerializedName("content") private List<TaskResponse> content;
    @SerializedName("totalElements") private long totalElements;
    @SerializedName("last") private boolean last;

    public List<TaskResponse> getContent() { return content; }
    public long getTotalElements() { return totalElements; }
    public boolean isLast() { return last; }
}
