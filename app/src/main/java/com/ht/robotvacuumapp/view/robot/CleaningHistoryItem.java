package com.ht.robotvacuumapp.view.robot;

import com.ht.robotvacuumapp.api.dto.TaskResponse;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CleaningHistoryItem {
    private final long id;
    private final String dateTime;
    private final String details;
    private final boolean completed;

    public CleaningHistoryItem(TaskResponse task) {
        id = task.getId();
        dateTime = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(new Date(task.getStartedAtMillis()));
        completed = task.isCompleted();
        String type = "scheduled".equals(task.getType()) ? "Theo lịch"
                : "on_demand".equals(task.getType()) ? "Theo yêu cầu" : "Dọn dẹp";
        details = type + " | " + (completed
                ? "Hoàn thành | " + task.getDurationMillis() / 60_000 + " phút"
                : "Đang thực hiện");
    }

    public long getId() { return id; }
    public String getDateTime() { return dateTime; }
    public String getFormattedDetails() { return details; }
    public boolean isCompleted() { return completed; }
}
