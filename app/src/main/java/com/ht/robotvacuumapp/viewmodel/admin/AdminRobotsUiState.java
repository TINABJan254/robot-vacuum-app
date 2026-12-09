package com.ht.robotvacuumapp.viewmodel.admin;

import com.ht.robotvacuumapp.api.dto.RobotResponse;
import java.util.Collections;
import java.util.List;

public final class AdminRobotsUiState {
    public enum Dialog {
        NONE,
        CREATE,
        EDIT,
        DELETE
    }

    public List<RobotResponse> robots = Collections.emptyList();
    public String query = "";
    public boolean loading;
    public boolean hasMore;
    public boolean writing;
    public boolean requiresLogin;
    public String listError;
    public String formError;
    public String nameError;
    public String codeError;
    public String userError;
    public String message;
    public Dialog dialog = Dialog.NONE;
    public Long selectedId;
    public String draftName = "";
    public String draftCode = "";
    public String draftUserId = "";

    public AdminRobotsUiState() {
    }

    public AdminRobotsUiState(AdminRobotsUiState source) {
        robots = source.robots;
        query = source.query;
        loading = source.loading;
        hasMore = source.hasMore;
        writing = source.writing;
        requiresLogin = source.requiresLogin;
        listError = source.listError;
        formError = source.formError;
        nameError = source.nameError;
        codeError = source.codeError;
        userError = source.userError;
        message = source.message;
        dialog = source.dialog;
        selectedId = source.selectedId;
        draftName = source.draftName;
        draftCode = source.draftCode;
        draftUserId = source.draftUserId;
    }
}
