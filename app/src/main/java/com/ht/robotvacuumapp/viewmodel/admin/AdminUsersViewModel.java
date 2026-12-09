package com.ht.robotvacuumapp.viewmodel.admin;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.ht.robotvacuumapp.api.dto.CreateUserRequest;
import com.ht.robotvacuumapp.api.dto.UpdateUserRequest;
import com.ht.robotvacuumapp.api.dto.UserDto;
import com.ht.robotvacuumapp.api.dto.UserPageResponse;
import com.ht.robotvacuumapp.model.repository.AdminUserRepository;
import com.ht.robotvacuumapp.model.repository.AuthRepository;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class AdminUsersViewModel extends ViewModel {
    private final AdminUserRepository users;
    private final AuthRepository auth;
    private final MutableLiveData<AdminUsersUiState> state =
            new MutableLiveData<>(new AdminUsersUiState());
    private long listOperation;
    private int nextPage;
    private boolean cleared;

    public AdminUsersViewModel(AdminUserRepository users, AuthRepository auth) {
        this.users = users;
        this.auth = auth;
        refresh();
    }

    public LiveData<AdminUsersUiState> getUiState() {
        return state;
    }

    private boolean usable() {
        return !cleared && !state.getValue().requiresLogin;
    }

    public void refresh() {
        search(state.getValue().query);
    }

    public void search(String query) {
        if (!usable() || state.getValue().writing) {
            return;
        }
        reload(query.trim());
    }

    private void reload(String query) {
        invalidateReads();
        nextPage = 0;
        loadPage(0, query);
    }

    private void invalidateReads() {
        ++listOperation;
        users.cancelListRequests();
    }

    public void loadNextPage() {
        AdminUsersUiState currentState = state.getValue();
        if (usable() && currentState.hasMore && !currentState.loading
                && !currentState.writing) {
            loadPage(nextPage, currentState.query);
        }
    }

    public void retryList() {
        AdminUsersUiState currentState = state.getValue();
        if (usable() && !currentState.loading && !currentState.writing) {
            loadPage(nextPage, currentState.query);
        }
    }

    private void loadPage(int page, String query) {
        long current = ++listOperation;
        AdminUsersUiState updatedState = new AdminUsersUiState(state.getValue());
        if (!query.equals(updatedState.query)) {
            updatedState.query = query;
            updatedState.users = Collections.emptyList();
            updatedState.hasMore = false;
        }
        updatedState.loading = true;
        updatedState.listError = null;
        state.setValue(updatedState);
        users.getUsers(page, query.isEmpty() ? null : query, new AdminUserRepository.Callback<UserPageResponse>() {
            @Override
            public void onSuccess(UserPageResponse result) {
                if (!usable() || current != listOperation) {
                    return;
                }
                AdminUsersUiState updatedState = new AdminUsersUiState(state.getValue());
                List<UserDto> items = new ArrayList<>();
                if (page != 0) {
                    items.addAll(updatedState.users);
                }
                items.addAll(result.getContent());
                updatedState.users = items;
                updatedState.loading = false;
                updatedState.hasMore = !result.getLast();
                nextPage = page + 1;
                state.setValue(updatedState);
            }

            @Override
            public void onError(int status, String message, Map<String, String> fields) {
                if (!usable() || current != listOperation) {
                    return;
                }
                if (status == 401) {
                    expire(message);
                    return;
                }
                AdminUsersUiState updatedState = new AdminUsersUiState(state.getValue());
                updatedState.loading = false;
                updatedState.listError = message;
                state.setValue(updatedState);
            }
        });
    }

    public void clearFormErrors() {
        AdminUsersUiState updatedState = new AdminUsersUiState(state.getValue());
        updatedState.formError = null;
        updatedState.nameError = null;
        updatedState.usernameError = null;
        updatedState.passwordError = null;
        state.setValue(updatedState);
    }

    private static boolean validText(String value) {
        return value != null && !value.trim().isEmpty() && value.length() <= 255;
    }

    public void createUser(String name, String username, String password) {
        save(null, name, username, password);
    }

    public void updateUser(long id, String name, String username) {
        save(id, name, username, "");
    }

    private void save(Long id, String name, String username, String password) {
        AdminUsersUiState currentState = state.getValue();
        if (!usable() || currentState.writing) {
            return;
        }
        AdminUsersUiState updatedState = new AdminUsersUiState(currentState);
        updatedState.formError = null;
        name = name.trim();
        username = username.trim();
        updatedState.nameError = validText(name) ? null : "Họ tên cần từ 1 đến 255 ký tự.";
        updatedState.usernameError = validText(username) ? null : "Tên đăng nhập cần từ 1 đến 255 ký tự.";
        updatedState.passwordError = null;
        if (id == null
                && (password.trim().isEmpty() || password.getBytes(StandardCharsets.UTF_8).length > 72)) {
            updatedState.passwordError = "Mật khẩu không được trống và không quá 72 byte UTF-8.";
        }
        if (updatedState.nameError != null || updatedState.usernameError != null || updatedState.passwordError != null) {
            state.setValue(updatedState);
            return;
        }
        invalidateReads();
        updatedState.writing = true;
        updatedState.loading = false;
        updatedState.message = null;
        state.setValue(updatedState);
        AdminUserRepository.Callback<UserDto> callback = new AdminUserRepository.Callback<UserDto>() {
            @Override
            public void onSuccess(UserDto result) {
                if (!usable()) {
                    return;
                }
                writeSucceeded(id == null ? "Đã thêm người dùng." : "Đã cập nhật người dùng.");
            }

            @Override
            public void onError(int status, String message, Map<String, String> fields) {
                writeFailed(status, message, fields);
            }
        };
        if (id == null) {
            users.createUser(new CreateUserRequest(name, username, password), callback);
        } else {
            users.updateUser(id, new UpdateUserRequest(name, username), callback);
        }
    }

    public void deleteUser(long id) {
        AdminUsersUiState currentState = state.getValue();
        if (!usable() || currentState.writing) {
            return;
        }
        invalidateReads();
        AdminUsersUiState updatedState = new AdminUsersUiState(currentState);
        updatedState.writing = true;
        updatedState.loading = false;
        updatedState.formError = null;
        updatedState.message = null;
        state.setValue(updatedState);
        users.deleteUser(id, new AdminUserRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void ignored) {
                if (!usable()) {
                    return;
                }
                writeSucceeded("Đã xóa người dùng.");
            }

            @Override
            public void onError(int status, String message, Map<String, String> fields) {
                writeFailed(status, message, fields);
            }
        });
    }

    private void writeSucceeded(String message) {
        AdminUsersUiState updatedState = new AdminUsersUiState(state.getValue());
        updatedState.writing = false;
        updatedState.message = message;
        state.setValue(updatedState);
        reload(updatedState.query);
    }

    private void writeFailed(int status, String message, Map<String, String> fields) {
        if (!usable()) {
            return;
        }
        if (status == 401) {
            expire(message);
            return;
        }
        AdminUsersUiState updatedState = new AdminUsersUiState(state.getValue());
        updatedState.writing = false;
        updatedState.formError = message;
        updatedState.nameError = fields.get("name");
        updatedState.usernameError = fields.get("username");
        updatedState.passwordError = fields.get("password");
        state.setValue(updatedState);
        if (status == 0) {
            refresh();
        }
    }

    private void expire(String message) {
        ++listOperation;
        users.cancelPendingRequests();
        auth.logout();
        AdminUsersUiState updatedState = new AdminUsersUiState();
        updatedState.requiresLogin = true;
        updatedState.message = message;
        state.setValue(updatedState);
    }

    public void acknowledgeMessage() {
        AdminUsersUiState updatedState = new AdminUsersUiState(state.getValue());
        updatedState.message = null;
        state.setValue(updatedState);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        ++listOperation;
        users.cancelPendingRequests();
    }
}
