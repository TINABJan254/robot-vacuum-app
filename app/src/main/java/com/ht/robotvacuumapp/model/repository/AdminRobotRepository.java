package com.ht.robotvacuumapp.model.repository;

import android.content.Context;
import com.google.gson.Gson;
import com.ht.robotvacuumapp.api.RetrofitClient;
import com.ht.robotvacuumapp.api.dto.*;
import com.ht.robotvacuumapp.api.service.RobotApiService;
import com.ht.robotvacuumapp.model.local.TokenManager;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

public class AdminRobotRepository {
    public static final int PAGE_SIZE = 20;
    private final RobotApiService service;
    private final TokenManager tokenManager;
    private final Map<Call<?>, Boolean> requests = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(int status, String message, Map<String, String> fields);
    }

    public AdminRobotRepository(Context context) {
        Context app = context.getApplicationContext();
        service = RetrofitClient.getRetrofitInstance(app).create(RobotApiService.class);
        tokenManager = TokenManager.getInstance(app);
    }

    public AdminRobotRepository(RobotApiService service, TokenManager tokenManager) {
        this.service = service;
        this.tokenManager = tokenManager;
    }

    public void getRobots(int page, String query, Callback<RobotPageResponse> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.getRobots(header, page, PAGE_SIZE, "id,asc", query), 200, true, false, callback,
                    AdminRobotRepository::validPage);
        }
    }

    public void createRobot(RobotRequest body, Callback<RobotResponse> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.createRobot(header, body), 201, false, false, callback,
                    AdminRobotRepository::validRobot);
        }
    }

    public void updateRobot(long id, RobotRequest body, Callback<RobotResponse> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.updateAdminRobot(header, id, body), 200, false, false, callback,
                    robot -> validRobot(robot) && robot.getId() == id);
        }
    }

    public void deleteRobot(long id, Callback<Void> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.deleteRobot(header, id), 204, false, true, callback, ignored -> true);
        }
    }

    private static boolean validRobot(RobotResponse robot) {
        return robot != null
                && robot.getId() != null
                && robot.getId() > 0
                && robot.getName() != null
                && robot.getPairCode() != null;
    }

    private static boolean validPage(RobotPageResponse response) {
        if (response == null || response.getContent() == null || response.getLast() == null) {
            return false;
        }
        for (RobotResponse robot : response.getContent()) {
            if (!validRobot(robot)) {
                return false;
            }
        }
        return true;
    }

    private String header(Callback<?> callback) {
        String value = tokenManager.getAuthHeader();
        if (value == null || value.trim().isEmpty()) {
            callback.onError(401, "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", Collections.emptyMap());
            return null;
        }
        return value;
    }

    private <T> void enqueue(Call<T> request, int expectedStatus, boolean list, boolean deleting, Callback<T> callback,
                             Predicate<T> valid) {
        requests.put(request, list);
        request.enqueue(new retrofit2.Callback<T>() {
            @Override
            public void onResponse(Call<T> call, Response<T> response) {
                requests.remove(call);
                if (!response.isSuccessful()) {
                    readError(response.code(), response.errorBody(), deleting, callback);
                } else if (response.code() == expectedStatus
                        && (deleting || response.body() != null && valid.test(response.body()))) {
                    callback.onSuccess(response.body());
                } else {
                    callback.onError(0,
                            "Chưa xác nhận được kết quả từ máy chủ. Vui lòng tải lại danh sách để kiểm tra.",
                            Collections.emptyMap());
                }
            }

            @Override
            public void onFailure(Call<T> call, Throwable error) {
                requests.remove(call);
                // The ViewModel decides whether the result still belongs to the current screen/request.
                callback.onError(0,
                        list ? "Không tải được danh sách robot. Kiểm tra kết nối rồi thử lại."
                             : "Chưa xác nhận được kết quả. Hãy tải lại danh sách trước khi thực hiện lại thao tác.",
                        Collections.emptyMap());
            }
        });
    }

    private void readError(int status, ResponseBody body, boolean deleting, Callback<?> callback) {
        Map<String, String> fields = new LinkedHashMap<>();
        try (ResponseBody errorBody = body) {
            ErrorResponse error = errorBody == null ? null : gson.fromJson(errorBody.string(), ErrorResponse.class);
            if (error != null && error.getFieldErrors() != null) {
                for (FieldError field : error.getFieldErrors()) {
                    if (field != null && field.getField() != null && field.getMessage() != null) {
                        fields.put(field.getField(), field.getMessage());
                    }
                }
            }
        } catch (Exception ignored) {
        }
        String message;
        switch (status) {
            case 400:
                message = "Thông tin robot không hợp lệ. Vui lòng kiểm tra lại.";
                break;
            case 401:
                message = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
                break;
            case 403:
                message = "Bạn không có quyền quản lý robot.";
                break;
            case 404:
                message = "Robot hoặc tài khoản được chỉ định không tồn tại. Vui lòng kiểm tra và tải lại danh sách.";
                break;
            case 409:
                message = deleting
                        ? "Không thể xóa robot còn lịch sử làm việc, cảnh báo, lịch làm việc hoặc dữ liệu liên quan."
                        : "Mã ghép nối có thể đã tồn tại hoặc dữ liệu đang xung đột. Vui lòng kiểm tra lại.";
                break;
            default:
                message = "Máy chủ gặp lỗi (HTTP " + status + "). Vui lòng thử lại.";
        }
        callback.onError(status, message, Collections.unmodifiableMap(fields));
    }

    public void cancelListRequests() {
        for (Map.Entry<Call<?>, Boolean> entry : requests.entrySet()) {
            if (entry.getValue() && requests.remove(entry.getKey()) != null) {
                entry.getKey().cancel();
            }
        }
    }

    public void cancelPendingRequests() {
        for (Call<?> request : requests.keySet()) {
            request.cancel();
        }
        requests.clear();
    }
}
