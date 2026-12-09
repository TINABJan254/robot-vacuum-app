package com.ht.robotvacuumapp.model.repository;

import android.content.Context;
import com.google.gson.Gson;
import com.ht.robotvacuumapp.api.RetrofitClient;
import com.ht.robotvacuumapp.api.dto.ErrorResponse;
import com.ht.robotvacuumapp.api.dto.FieldError;
import com.ht.robotvacuumapp.api.dto.PairRobotRequest;
import com.ht.robotvacuumapp.api.dto.RobotPageResponse;
import com.ht.robotvacuumapp.api.dto.RobotResponse;
import com.ht.robotvacuumapp.api.dto.UpdateRobotNameRequest;
import com.ht.robotvacuumapp.api.dto.RobotCommandRequest;
import com.ht.robotvacuumapp.api.service.RobotApiService;
import com.ht.robotvacuumapp.model.entity.RobotDevice;
import com.ht.robotvacuumapp.model.entity.RobotTelemetry;
import com.ht.robotvacuumapp.model.entity.RobotCommand;
import com.ht.robotvacuumapp.api.dto.RobotCommandResponse;
import com.ht.robotvacuumapp.model.local.TokenManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Supplier;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

/** Backend robot data and requests owned by one screen's ViewModel. */
public class RobotRepository {
    private enum Operation { PAIR, READ, DETAIL, RENAME, UNPAIR, TELEMETRY, COMMAND }
    private final Supplier<RobotApiService> services;
    private final Supplier<String> authorization;
    private final Set<Call<?>> requests = ConcurrentHashMap.newKeySet();
    private final AtomicLong generation = new AtomicLong();
    private final Gson gson = new Gson();

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(int httpStatus, String message, Map<String, String> fieldErrors);
    }

    /** A successful read can explicitly contain no snapshot (HTTP 204). */
    public static final class TelemetryResult {
        public final RobotTelemetry snapshot;
        private TelemetryResult(RobotTelemetry snapshot) { this.snapshot = snapshot; }
        public static TelemetryResult noData() { return new TelemetryResult(null); }
        public static TelemetryResult data(RobotTelemetry snapshot) {
            return new TelemetryResult(java.util.Objects.requireNonNull(snapshot));
        }
    }

    public void getTelemetry(long id, Callback<TelemetryResult> callback) {
        if (id <= 0) {
            callback.onError(400, "ID robot không hợp lệ.", Collections.emptyMap());
            return;
        }
        String header = requireAuthorization(callback);
        if (header == null) return;
        enqueue(services.get().getTelemetry(header, id), generation.get(), Operation.TELEMETRY, callback, response -> {
            RobotTelemetry snapshot = response.toSnapshot(id);
            if (snapshot == null) invalidTelemetry(callback);
            else callback.onSuccess(TelemetryResult.data(snapshot));
        }, () -> callback.onSuccess(TelemetryResult.noData()));
    }

    public void sendCommand(long id, RobotCommand command, Callback<RobotCommandResponse> callback) {
        if (id <= 0 || command == null) {
            callback.onError(400, "Lệnh điều khiển hoặc ID robot không hợp lệ.", Collections.emptyMap());
            return;
        }
        String header = requireAuthorization(callback);
        if (header == null) return;
        enqueue(services.get().sendCommand(header, id, new RobotCommandRequest(command)), generation.get(),
                Operation.COMMAND, callback, response -> {
                    if (!response.isValidFor(id, command)) invalidCommand(callback);
                    else callback.onSuccess(response);
                });
    }

    public RobotRepository(Context context) {
        Context application = context.getApplicationContext();
        services = () -> RetrofitClient.getRetrofitInstance(application).create(RobotApiService.class);
        authorization = () -> TokenManager.getInstance(application).getAuthHeader();
    }

    /** Allows HTTP service and session substitutes without an Android context. */
    public RobotRepository(Supplier<RobotApiService> services, Supplier<String> authorization) {
        this.services = services;
        this.authorization = authorization;
    }

    public void pairRobot(long id, String pairCode, Callback<RobotDevice> callback) {
        String header = requireAuthorization(callback);
        if (header == null) return;
        long current = generation.get();
        enqueue(services.get().pairRobot(header, new PairRobotRequest(id, pairCode)), current, Operation.PAIR, callback, response -> {
            if (!validRobot(response) || response.getId() != id
                    || response.getUserId() == null || response.getUserId() <= 0) {
                invalidResponse(callback);
                return;
            }
            callback.onSuccess(toDevice(response));
        });
    }

    public void getRobots(Callback<List<RobotDevice>> callback) {
        loadPage(0, generation.get(), new LinkedHashMap<>(), callback);
    }

    public void getRobot(long id, Callback<RobotResponse> callback) {
        if (id <= 0) {
            callback.onError(400, "ID robot không hợp lệ.", Collections.emptyMap());
            return;
        }
        String header = requireAuthorization(callback);
        if (header == null) return;
        enqueue(services.get().getRobot(header, id), generation.get(), Operation.DETAIL, callback, response -> {
            if (!validRobot(response) || response.getId() != id || response.getName().length() > 255
                    || response.getPairCode() == null || response.getPairCode().trim().isEmpty()
                    || response.getPairCode().length() > 255) {
                invalidRobotDetails(callback);
                return;
            }
            callback.onSuccess(response);
        });
    }

    public void unpairRobot(long id, Callback<RobotDevice> callback) {
        String header = requireAuthorization(callback);
        if (header == null) return;
        enqueue(services.get().unpairRobot(header, id), generation.get(), Operation.UNPAIR, callback, response -> {
            if (!validRobot(response) || response.getId() != id || !response.isUnpaired()) {
                invalidResponse(callback);
                return;
            }
            callback.onSuccess(toDevice(response));
        });
    }

    public void renameRobot(long id, String name, Callback<RobotDevice> callback) {
        String header = requireAuthorization(callback);
        if (header == null) return;
        enqueue(services.get().renameRobot(header, id, new UpdateRobotNameRequest(name)), generation.get(),
                Operation.RENAME, callback, response -> {
                    if (!validRobot(response) || response.getId() != id || response.getName().length() > 255) {
                        invalidResponse(callback);
                        return;
                    }
                    callback.onSuccess(toDevice(response));
                });
    }

    private void loadPage(int page, long current, Map<Long, RobotDevice> collected,
                          Callback<List<RobotDevice>> callback) {
        if (current != generation.get()) return;
        String header = requireAuthorization(callback);
        if (header == null) return;
        enqueue(services.get().getRobots(header, page, 100, "id,asc", null), current, Operation.READ, callback, response -> {
            if (!validPage(response, page)) {
                invalidResponse(callback);
                return;
            }
            for (RobotResponse robot : response.getContent()) {
                if (!validRobot(robot)) {
                    invalidResponse(callback);
                    return;
                }
                collected.put(robot.getId(), toDevice(robot));
            }
            if (response.getLast()) {
                callback.onSuccess(Collections.unmodifiableList(new ArrayList<>(collected.values())));
            } else {
                loadPage(page + 1, current, collected, callback);
            }
        });
    }

    private boolean validPage(RobotPageResponse response, int expectedPage) {
        return response.getContent() != null && response.getPage() != null && response.getPage() == expectedPage
                && response.getTotalPages() != null && response.getTotalPages() >= 0
                && expectedPage < Math.max(1, response.getTotalPages()) && response.getLast() != null
                && (response.getLast() ? expectedPage + 1 == Math.max(1, response.getTotalPages())
                : expectedPage + 1 < response.getTotalPages());
    }

    private boolean validRobot(RobotResponse robot) {
        return robot != null && robot.getId() != null && robot.getId() > 0
                && robot.getName() != null && !robot.getName().trim().isEmpty();
    }

    private RobotDevice toDevice(RobotResponse response) {
        return new RobotDevice(String.valueOf(response.getId()), response.getName());
    }

    private String requireAuthorization(Callback<?> callback) {
        String header = authorization.get();
        if (header == null || header.trim().isEmpty()) {
            callback.onError(401, "Vui lòng đăng nhập lại để tiếp tục.", Collections.emptyMap());
            return null;
        }
        return header;
    }

    private <T> void enqueue(Call<T> request, long current, Operation operation, Callback<?> callback, Consumer<T> success) {
        enqueue(request, current, operation, callback, success, null);
    }

    private <T> void enqueue(Call<T> request, long current, Operation operation, Callback<?> callback,
                             Consumer<T> success, Runnable noContent) {
        requests.add(request);
        request.enqueue(new retrofit2.Callback<T>() {
            @Override public void onResponse(Call<T> call, Response<T> response) {
                requests.remove(call);
                if (call.isCanceled() || current != generation.get()) return;
                if (response.code() == 204 && noContent != null) {
                    noContent.run();
                } else if (response.code() == (operation == Operation.COMMAND ? 202 : 200) && response.body() != null) {
                    success.accept(response.body());
                } else if (response.isSuccessful()) {
                    if (operation == Operation.COMMAND) invalidCommand(callback);
                    else if (operation == Operation.DETAIL) invalidRobotDetails(callback);
                    else if (operation == Operation.TELEMETRY) invalidTelemetry(callback);
                    else invalidResponse(callback);
                } else {
                    readError(response.code(), response.errorBody(), operation, callback);
                }
            }
            @Override public void onFailure(Call<T> call, Throwable error) {
                requests.remove(call);
                if (call.isCanceled() || current != generation.get()) return;
                callback.onError(0, operation == Operation.COMMAND
                                ? "Chưa xác nhận được kết quả gửi lệnh. Vui lòng kiểm tra kết nối và trạng thái robot."
                                : operation == Operation.DETAIL
                                ? "Không tải được thông tin thiết bị. Vui lòng kiểm tra kết nối và thử lại."
                                : operation == Operation.TELEMETRY
                                ? "Không tải được dữ liệu robot. Vui lòng kiểm tra kết nối và thử lại."
                                : "Không thể xác nhận kết quả từ máy chủ. Kiểm tra kết nối rồi tải lại danh sách hoặc thử lại.",
                        Collections.emptyMap());
            }
        });
    }

    private void invalidResponse(Callback<?> callback) {
        callback.onError(0, "Chưa xác nhận được kết quả từ máy chủ. Vui lòng tải lại danh sách hoặc thử lại.", Collections.emptyMap());
    }

    private void invalidTelemetry(Callback<?> callback) {
        callback.onError(0, "Dữ liệu robot trả về không hợp lệ. Vui lòng thử lại.", Collections.emptyMap());
    }

    private void invalidCommand(Callback<?> callback) {
        callback.onError(0, "Chưa xác nhận được kết quả gửi lệnh từ máy chủ.", Collections.emptyMap());
    }

    private void invalidRobotDetails(Callback<?> callback) {
        callback.onError(0, "Thông tin thiết bị trả về không hợp lệ. Vui lòng thử lại.", Collections.emptyMap());
    }

    private void readError(int status, ResponseBody body, Operation operation, Callback<?> callback) {
        Map<String, String> fields = new LinkedHashMap<>();
        try (ResponseBody errorBody = body) {
            if (errorBody != null) {
                ErrorResponse response = gson.fromJson(errorBody.string(), ErrorResponse.class);
                if (response != null && response.getFieldErrors() != null) {
                    for (FieldError field : response.getFieldErrors()) {
                        if (field != null && field.getField() != null && field.getMessage() != null) {
                            fields.put(field.getField(), field.getMessage());
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // HTML/empty errors still keep their HTTP status for the ViewModel.
        }
        String message;
        switch (status) {
            case 400: message = "Thông tin gửi lên không hợp lệ. Vui lòng kiểm tra lại."; break;
            case 401: message = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."; break;
            case 403: message = "Bạn không có quyền thực hiện thao tác này."; break;
            case 404:
                message = operation == Operation.PAIR ? "ID robot hoặc mã ghép nối không chính xác."
                        : "Robot không tồn tại hoặc bạn không còn quyền truy cập.";
                break;
            case 409:
                message = operation == Operation.PAIR ? "Robot đã thuộc một tài khoản khác."
                        : operation == Operation.UNPAIR ? "Chưa thể gỡ robot khỏi tài khoản do xung đột dữ liệu. Vui lòng thử lại."
                        : operation == Operation.COMMAND ? "Không thể gửi lệnh do xung đột dữ liệu. Vui lòng thử lại."
                        : "Không thể cập nhật robot do xung đột dữ liệu. Vui lòng thử lại.";
                break;
            case 503:
                message = operation == Operation.COMMAND ? "Chưa gửi được lệnh tới robot. Vui lòng thử lại."
                        : "Máy chủ gặp lỗi (HTTP 503). Vui lòng thử lại.";
                break;
            default: message = "Máy chủ gặp lỗi (HTTP " + status + "). Vui lòng thử lại.";
        }
        callback.onError(status, message, Collections.unmodifiableMap(fields));
    }

    public void cancelPendingRequests() {
        generation.incrementAndGet();
        for (Call<?> request : requests) request.cancel();
        requests.clear();
    }
}
