package com.ht.robotvacuumapp.viewmodel.admin;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.ht.robotvacuumapp.api.dto.*;
import com.ht.robotvacuumapp.model.repository.AdminRobotRepository;
import com.ht.robotvacuumapp.model.repository.AuthRepository;
import java.util.*;
import com.ht.robotvacuumapp.viewmodel.admin.AdminRobotsUiState.Dialog;

public class AdminRobotsViewModel extends ViewModel {
    private final AdminRobotRepository robots;
    private final AuthRepository auth;
    private final MutableLiveData<AdminRobotsUiState> state =
            new MutableLiveData<>(new AdminRobotsUiState());
    private long listOperation;
    private int nextPage;
    private boolean cleared, reloadAfterDialog;

    public AdminRobotsViewModel(AdminRobotRepository robots, AuthRepository auth) {
        this.robots = robots;
        this.auth = auth;
        refresh();
    }

    public LiveData<AdminRobotsUiState> getUiState() {
        return state;
    }

    private boolean usable() {
        return !cleared && !state.getValue().requiresLogin;
    }

    public void refresh() {
        search(state.getValue().query);
    }

    public void search(String query) {
        if (!usable() || state.getValue().writing || state.getValue().dialog != Dialog.NONE) {
            return;
        }
        reload(query.trim());
    }

    private void reload(String query) {
        reloadAfterDialog = false;
        invalidateReads();
        nextPage = 0;
        loadPage(0, query);
    }

    private void invalidateReads() {
        ++listOperation;
        robots.cancelListRequests();
    }

    public void loadNextPage() {
        AdminRobotsUiState s = state.getValue();
        if (usable() && s.hasMore && !s.loading && !s.writing && s.dialog == Dialog.NONE) {
            loadPage(nextPage, s.query);
        }
    }

    public void retryList() {
        AdminRobotsUiState s = state.getValue();
        if (usable() && !s.loading && !s.writing && s.dialog == Dialog.NONE) {
            loadPage(nextPage, s.query);
        }
    }

    private void loadPage(int page, String query) {
        long current = ++listOperation;
        AdminRobotsUiState b = new AdminRobotsUiState(state.getValue());
        if (!query.equals(b.query)) {
            b.query = query;
            b.robots = Collections.emptyList();
            b.hasMore = false;
        }
        b.loading = true;
        b.listError = null;
        state.setValue(b);
        robots.getRobots(page, query.isEmpty() ? null : query, new AdminRobotRepository.Callback<RobotPageResponse>() {
            @Override
            public void onSuccess(RobotPageResponse result) {
                if (!usable() || current != listOperation) {
                    return;
                }
                AdminRobotsUiState next = new AdminRobotsUiState(state.getValue());
                List<RobotResponse> items = new ArrayList<>();
                if (page != 0) {
                    items.addAll(next.robots);
                }
                items.addAll(result.getContent());
                next.robots = items;
                next.loading = false;
                next.hasMore = !result.getLast();
                nextPage = page + 1;
                state.setValue(next);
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
                AdminRobotsUiState next = new AdminRobotsUiState(state.getValue());
                next.loading = false;
                next.listError = message;
                state.setValue(next);
            }
        });
    }

    private RobotResponse find(long id) {
        for (RobotResponse robot : state.getValue().robots) {
            if (robot.getId() == id) {
                return robot;
            }
        }
        return null;
    }

    private boolean canOpen() {
        return usable() && state.getValue().dialog == Dialog.NONE && !state.getValue().writing;
    }

    public void openCreate() {
        if (!canOpen()) {
            return;
        }
        AdminRobotsUiState b = new AdminRobotsUiState(state.getValue());
        resetDialog(b);
        b.dialog = Dialog.CREATE;
        state.setValue(b);
    }

    public void openEdit(long id) {
        openExisting(id, Dialog.EDIT);
    }

    public void openDelete(long id) {
        openExisting(id, Dialog.DELETE);
    }

    private void openExisting(long id, Dialog dialog) {
        if (!canOpen()) {
            return;
        }
        RobotResponse robot = find(id);
        if (robot == null) {
            return;
        }
        AdminRobotsUiState b = new AdminRobotsUiState(state.getValue());
        resetDialog(b);
        b.dialog = dialog;
        b.selectedId = id;
        b.draftName = robot.getName();
        b.draftCode = robot.getPairCode();
        b.draftUserId = robot.getUserId() == null ? "" : String.valueOf(robot.getUserId());
        state.setValue(b);
    }

    public void updateDraft(String name, String code, String userId) {
        AdminRobotsUiState s = state.getValue();
        if (!usable() || s.writing || (s.dialog != Dialog.CREATE && s.dialog != Dialog.EDIT)) {
            return;
        }
        if (s.dialog == Dialog.CREATE) {
            userId = "";
        }
        if (s.draftName.equals(name) && s.draftCode.equals(code) && s.draftUserId.equals(userId)) {
            return;
        }
        AdminRobotsUiState b = new AdminRobotsUiState(s);
        b.draftName = name;
        b.draftCode = code;
        b.draftUserId = userId;
        b.formError = b.nameError = b.codeError = b.userError = null;
        state.setValue(b);
    }

    public void closeDialog() {
        if (!usable() || state.getValue().writing) {
            return;
        }
        AdminRobotsUiState b = new AdminRobotsUiState(state.getValue());
        resetDialog(b);
        state.setValue(b);
        // A failed or timed-out write may have reached the backend. Reconcile when leaving the form.
        if (reloadAfterDialog) {
            reload(b.query);
        }
    }

    private void resetDialog(AdminRobotsUiState b) {
        b.dialog = Dialog.NONE;
        b.selectedId = null;
        b.draftName = b.draftCode = b.draftUserId = "";
        b.formError = b.nameError = b.codeError = b.userError = null;
    }

    private static boolean validText(String value) {
        return value != null && !value.trim().isEmpty() && value.length() <= 255;
    }

    public void save() {
        AdminRobotsUiState s = state.getValue();
        if (!usable() || s.writing || (s.dialog != Dialog.CREATE && s.dialog != Dialog.EDIT)) {
            return;
        }
        String name = s.draftName.trim();
        String code = s.draftCode;
        String owner = s.draftUserId.trim();
        AdminRobotsUiState b = new AdminRobotsUiState(s);
        b.nameError = validText(name) ? null : "Tên robot cần từ 1 đến 255 ký tự.";
        b.codeError = validText(code) ? null : "Mã ghép nối cần từ 1 đến 255 ký tự.";
        b.userError = null;
        Long userId = null;
        if (s.dialog == Dialog.EDIT && !owner.isEmpty()) {
            try {
                if (!owner.matches("[0-9]+")) {
                    throw new NumberFormatException();
                }
                userId = Long.parseLong(owner);
                if (userId <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException error) {
                b.userError = "ID người dùng phải là số nguyên dương hợp lệ.";
            }
        }
        if (b.nameError != null || b.codeError != null || b.userError != null) {
            state.setValue(b);
            return;
        }
        RobotRequest request = new RobotRequest(name, code, userId);
        invalidateReads();
        reloadAfterDialog = true;
        b.writing = true;
        b.loading = false;
        b.formError = null;
        b.message = null;
        state.setValue(b);
        AdminRobotRepository.Callback<RobotResponse> callback = new AdminRobotRepository.Callback<RobotResponse>() {
            @Override
            public void onSuccess(RobotResponse result) {
                if (!usable()) {
                    return;
                }
                writeSucceeded(s.dialog == Dialog.CREATE ? "Đã thêm robot." : "Đã cập nhật robot.");
            }

            @Override
            public void onError(int status, String message, Map<String, String> fields) {
                writeFailed(status, message, fields);
            }
        };
        if (s.dialog == Dialog.CREATE) {
            robots.createRobot(request, callback);
        } else {
            robots.updateRobot(s.selectedId, request, callback);
        }
    }

    public void confirmDelete() {
        AdminRobotsUiState s = state.getValue();
        if (!usable() || s.writing || s.dialog != Dialog.DELETE || s.selectedId == null) {
            return;
        }
        invalidateReads();
        reloadAfterDialog = true;
        AdminRobotsUiState b = new AdminRobotsUiState(s);
        b.writing = true;
        b.loading = false;
        b.formError = null;
        b.message = null;
        state.setValue(b);
        robots.deleteRobot(s.selectedId, new AdminRobotRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void ignored) {
                if (!usable()) {
                    return;
                }
                writeSucceeded("Đã xóa robot.");
            }

            @Override
            public void onError(int status, String message, Map<String, String> fields) {
                writeFailed(status, message, fields);
            }
        });
    }

    private void writeSucceeded(String message) {
        AdminRobotsUiState next = new AdminRobotsUiState(state.getValue());
        next.writing = false;
        resetDialog(next);
        next.message = message;
        state.setValue(next);
        reload(next.query);
    }

    private void writeFailed(int status, String message, Map<String, String> fields) {
        if (!usable()) {
            return;
        }
        if (status == 401) {
            expire(message);
            return;
        }
        AdminRobotsUiState b = new AdminRobotsUiState(state.getValue());
        b.writing = false;
        b.formError = message;
        b.nameError = fields.get("name");
        b.codeError = fields.get("pairCode");
        b.userError = fields.containsKey("user.id") ? fields.get("user.id") : fields.get("user");
        state.setValue(b);
    }

    private void expire(String message) {
        ++listOperation;
        robots.cancelPendingRequests();
        auth.cancelPendingRequests();
        auth.logout();
        AdminRobotsUiState b = new AdminRobotsUiState();
        b.requiresLogin = true;
        b.message = message;
        state.setValue(b);
    }

    public void acknowledgeMessage() {
        AdminRobotsUiState b = new AdminRobotsUiState(state.getValue());
        b.message = null;
        state.setValue(b);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        ++listOperation;
        robots.cancelPendingRequests();
        auth.cancelPendingRequests();
    }
}
