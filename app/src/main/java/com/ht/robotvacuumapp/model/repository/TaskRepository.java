package com.ht.robotvacuumapp.model.repository;

import android.content.Context;
import com.ht.robotvacuumapp.api.RetrofitClient;
import com.ht.robotvacuumapp.api.dto.TaskPageResponse;
import com.ht.robotvacuumapp.api.dto.TaskSummaryResponse;
import com.ht.robotvacuumapp.api.service.TaskApiService;
import com.ht.robotvacuumapp.model.local.TokenManager;
import java.util.function.Supplier;
import retrofit2.Call;
import retrofit2.Response;

public class TaskRepository {
    public static final int PAGE_SIZE = 20;
    private final Supplier<TaskApiService> services;
    private final Supplier<String> authorization;
    private Call<TaskPageResponse> pendingRequest;

    public interface Callback {
        void onSuccess(TaskPageResponse page);
        void onError(int status, String message);
    }

    public interface SummaryCallback {
        void onSuccess(TaskSummaryResponse summary);
        void onError(int status, String message);
    }

    public TaskRepository(Context context) {
        Context app = context.getApplicationContext();
        services = () -> RetrofitClient.getRetrofitInstance(app).create(TaskApiService.class);
        authorization = () -> TokenManager.getInstance(app).getAuthHeader();
    }

    public TaskRepository(Supplier<TaskApiService> services, Supplier<String> authorization) {
        this.services = services;
        this.authorization = authorization;
    }

    public void getTasks(long robotId, int page, Callback callback) {
        if (robotId <= 0 || page < 0) {
            callback.onError(400, "Thông tin yêu cầu không hợp lệ.");
            return;
        }
        String header = authorization.get();
        if (header == null || header.trim().isEmpty()) {
            callback.onError(401, errorMessage(401));
            return;
        }
        Call<TaskPageResponse> request = services.get().getTasks(header, robotId, page, PAGE_SIZE, "startedAt,desc");
        pendingRequest = request;
        request.enqueue(new retrofit2.Callback<TaskPageResponse>() {
            @Override public void onResponse(Call<TaskPageResponse> call, Response<TaskPageResponse> response) {
                if (pendingRequest == call) pendingRequest = null;
                if (response.errorBody() != null) response.errorBody().close();
                if (call.isCanceled()) return;
                TaskPageResponse body = response.body();
                if (response.code() == 200 && body != null && body.getContent() != null) {
                    callback.onSuccess(body);
                } else if (response.isSuccessful()) {
                    callback.onError(0, "Dữ liệu lịch sử trả về không hợp lệ. Vui lòng thử lại.");
                } else {
                    callback.onError(response.code(), errorMessage(response.code()));
                }
            }

            @Override public void onFailure(Call<TaskPageResponse> call, Throwable error) {
                if (pendingRequest == call) pendingRequest = null;
                if (!call.isCanceled()) callback.onError(0, "Không tải được lịch sử. Vui lòng kiểm tra kết nối và thử lại.");
            }
        });
    }

    public void getSummary(long robotId, SummaryCallback callback) {
        if (robotId <= 0) {
            callback.onError(400, "Thông tin yêu cầu không hợp lệ.");
            return;
        }
        String header = authorization.get();
        if (header == null || header.trim().isEmpty()) {
            callback.onError(401, errorMessage(401));
            return;
        }
        services.get().getSummary(header, robotId).enqueue(new retrofit2.Callback<TaskSummaryResponse>() {
            @Override public void onResponse(Call<TaskSummaryResponse> call, Response<TaskSummaryResponse> response) {
                if (response.errorBody() != null) response.errorBody().close();
                TaskSummaryResponse body = response.body();
                if (response.code() == 200 && body != null) {
                    callback.onSuccess(body);
                } else if (response.isSuccessful()) {
                    callback.onError(0, "Dữ liệu thống kê trả về không hợp lệ. Vui lòng thử lại.");
                } else {
                    callback.onError(response.code(), summaryErrorMessage(response.code()));
                }
            }

            @Override public void onFailure(Call<TaskSummaryResponse> call, Throwable error) {
                callback.onError(0, "Không tải được thống kê. Vui lòng kiểm tra kết nối và thử lại.");
            }
        });
    }

    private String summaryErrorMessage(int status) {
        if (status == 400 || status == 401 || status == 404) return errorMessage(status);
        if (status == 403) return "Bạn không có quyền xem thống kê của robot này.";
        return "Không tải được thống kê (HTTP " + status + "). Vui lòng thử lại.";
    }

    private String errorMessage(int status) {
        switch (status) {
            case 400: return "Thông tin yêu cầu không hợp lệ.";
            case 401: return "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
            case 403: return "Bạn không có quyền xem lịch sử của robot này.";
            case 404: return "Robot không tồn tại hoặc bạn không còn quyền truy cập.";
            default: return "Không tải được lịch sử (HTTP " + status + "). Vui lòng thử lại.";
        }
    }

    public void cancelPendingRequests() {
        if (pendingRequest != null) pendingRequest.cancel();
        pendingRequest = null;
    }
}
