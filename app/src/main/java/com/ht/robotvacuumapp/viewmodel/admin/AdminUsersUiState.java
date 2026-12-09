package com.ht.robotvacuumapp.viewmodel.admin;

import com.ht.robotvacuumapp.api.dto.UserDto;
import java.util.Collections;
import java.util.List;

public final class AdminUsersUiState {
    public List<UserDto> users = Collections.emptyList();
    public String query = "";
    public boolean loading;
    public boolean hasMore;
    public boolean writing;
    public boolean requiresLogin;
    public String listError;
    public String formError;
    public String nameError;
    public String usernameError;
    public String passwordError;
    public String message;

    public AdminUsersUiState() {
    }

    public AdminUsersUiState(AdminUsersUiState source) {
        users = source.users;
        query = source.query;
        loading = source.loading;
        hasMore = source.hasMore;
        writing = source.writing;
        requiresLogin = source.requiresLogin;
        listError = source.listError;
        formError = source.formError;
        nameError = source.nameError;
        usernameError = source.usernameError;
        passwordError = source.passwordError;
        message = source.message;
    }
}
