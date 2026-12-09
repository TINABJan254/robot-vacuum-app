package com.ht.robotvacuumapp.model.repository;

import android.content.Context;
import com.google.gson.Gson;
import com.ht.robotvacuumapp.api.RetrofitClient;
import com.ht.robotvacuumapp.api.dto.CreateUserRequest;
import com.ht.robotvacuumapp.api.dto.ErrorResponse;
import com.ht.robotvacuumapp.api.dto.FieldError;
import com.ht.robotvacuumapp.api.dto.UpdateUserRequest;
import com.ht.robotvacuumapp.api.dto.UserDto;
import com.ht.robotvacuumapp.api.dto.UserPageResponse;
import com.ht.robotvacuumapp.api.service.UserApiService;
import com.ht.robotvacuumapp.model.local.TokenManager;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

public class AdminUserRepository {
    public static final int PAGE_SIZE = 20;
    private final UserApiService service;
    private final TokenManager tokenManager;
    private final Map<Call<?>, Boolean> requests = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(int status, String message, Map<String, String> fields);
    }

    public AdminUserRepository(Context context) {
        Context app = context.getApplicationContext();
        service = RetrofitClient.getRetrofitInstance(app).create(UserApiService.class);
        tokenManager = TokenManager.getInstance(app);
    }

    public AdminUserRepository(UserApiService service, TokenManager tokenManager) {
        this.service = service;
        this.tokenManager = tokenManager;
    }

    public void getUsers(int page, String query, Callback<UserPageResponse> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.getUsers(header, page, PAGE_SIZE, "id,asc", query), true, false, callback);
        }
    }

    public void createUser(CreateUserRequest body, Callback<UserDto> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.createUser(header, body), false, false, callback);
        }
    }

    public void updateUser(long id, UpdateUserRequest body, Callback<UserDto> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.updateUser(header, id, body), false, false, callback);
        }
    }

    public void deleteUser(long id, Callback<Void> callback) {
        String header = header(callback);
        if (header != null) {
            enqueue(service.deleteUser(header, id), false, true, callback);
        }
    }

    private String header(Callback<?> callback) {
        String value = tokenManager.getAuthHeader();
        if (value == null || value.trim().isEmpty()) {
            callback.onError(401, "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", Collections.emptyMap());
            return null;
        }
        return value;
    }

    private <T> void enqueue(Call<T> request, boolean list, boolean deleting, Callback<T> callback) {
        requests.put(request, list);
        request.enqueue(new retrofit2.Callback<T>() {
            @Override
            public void onResponse(Call<T> call, Response<T> response) {
                requests.remove(call);
                if (!response.isSuccessful()) {
                    readError(response.code(), response.errorBody(), deleting, callback);
                } else {
                    callback.onSuccess(response.body());
                }
            }

            @Override
            public void onFailure(Call<T> call, Throwable error) {
                requests.remove(call);
                callback.onError(0,
                        list ? "Không tải được danh sách người dùng. Kiểm tra kết nối rồi thử lại."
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
                    fields.put(field.getField(), field.getMessage());
                }
            }
        } catch (Exception ignored) {
        }
        String message;
        switch (status) {
            case 400:
                message = "Thông tin người dùng không hợp lệ. Vui lòng kiểm tra lại.";
                break;
            case 401:
                message = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
                break;
            case 403:
                message = "Bạn không có quyền quản lý người dùng.";
                break;
            case 404:
                message = "Người dùng không tồn tại. Vui lòng tải lại danh sách.";
                break;
            case 409:
                message = deleting
                        ? "Không thể xóa người dùng còn robot. Hãy chuyển hoặc xóa robot trước."
                        : "Tên đăng nhập đã tồn tại. Vui lòng chọn tên khác.";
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
