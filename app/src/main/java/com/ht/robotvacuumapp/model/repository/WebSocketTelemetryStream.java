package com.ht.robotvacuumapp.model.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.ht.robotvacuumapp.api.ApiConfig;
import com.ht.robotvacuumapp.api.RetrofitClient;
import com.ht.robotvacuumapp.model.entity.RobotTelemetry;
import com.ht.robotvacuumapp.model.local.TokenManager;
import java.util.concurrent.TimeUnit;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class WebSocketTelemetryStream implements TelemetryStream {

    private static final long PING_INTERVAL_SECONDS = 15;
    private static final long RECONNECT_DELAY_MS = 3_000;
    private static final int CLOSE_NORMAL = 1000;
    private static final int CLOSE_TOKEN_EXPIRED = 4401;
    private static final int CLOSE_ACCESS_CHANGED = 4403;

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Gson gson = new Gson();
    private final Runnable reconnect = this::connect;

    private OkHttpClient client;
    private WebSocket socket;
    private Listener listener;
    private long robotId;

    public WebSocketTelemetryStream(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public void start(long robotId, Listener listener) {
        stop();
        this.robotId = robotId;
        this.listener = listener;
        connect();
    }

    @Override
    public void stop() {
        main.removeCallbacks(reconnect);
        listener = null;
        closeSocket();
    }

    private void connect() {
        if (listener == null || socket != null) return;
        String authorization = TokenManager.getInstance(context).getAuthHeader();
        if (authorization == null) {
            unauthorized();
            return;
        }
        HttpUrl base = HttpUrl.parse(ApiConfig.getBaseUrl(context));
        if (base == null) {
            reject("Địa chỉ máy chủ không hợp lệ.");
            return;
        }
        HttpUrl url = base.newBuilder()
                .addPathSegments("api/v1/robots/" + robotId + "/telemetry/ws")
                .build();
        Request request = new Request.Builder().url(url).header("Authorization", authorization).build();
        socket = client().newWebSocket(request, new WebSocketListener() {
            @Override public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
                TelemetryMessage message = gson.fromJson(text, TelemetryMessage.class);
                post(webSocket, () -> listener.onTelemetry(message.data));
            }

            @Override public void onClosing(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                webSocket.close(CLOSE_NORMAL, null);
            }

            @Override public void onClosed(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                post(webSocket, () -> closed(code));
            }

            @Override public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable error,
                                            @Nullable Response response) {
                int status = response == null ? 0 : response.code();
                if (response != null) response.close();
                post(webSocket, () -> failed(status));
            }
        });
    }

    private void closed(int code) {
        socket = null;
        if (code == CLOSE_TOKEN_EXPIRED || code == CLOSE_ACCESS_CHANGED) {
            // A 401 during the next handshake is handled by the shared Authenticator.
            main.postDelayed(reconnect, RECONNECT_DELAY_MS);
        } else {
            connectionLost();
        }
    }

    private void failed(int httpStatus) {
        socket = null;
        if (httpStatus == 401) {
            unauthorized();
        } else if (httpStatus == 403) {
            reject("Bạn không có quyền xem dữ liệu robot này.");
        } else if (httpStatus == 404) {
            reject("Robot không tồn tại hoặc bạn không còn quyền truy cập.");
        } else if (httpStatus == 400) {
            reject("ID robot không hợp lệ.");
        } else {
            connectionLost();
        }
    }

    private void connectionLost() {
        listener.onError("Mất kết nối thời gian thực. Đang kết nối lại…");
        main.removeCallbacks(reconnect);
        main.postDelayed(reconnect, RECONNECT_DELAY_MS);
    }

    private void unauthorized() {
        Listener current = listener;
        stop();
        if (current != null) current.onUnauthorized();
    }

    private void reject(String message) {
        Listener current = listener;
        stop();
        if (current != null) current.onError(message);
    }

    private void post(WebSocket source, Runnable action) {
        main.post(() -> {
            if (socket == source) action.run();
        });
    }

    private void closeSocket() {
        if (socket != null) {
            socket.close(CLOSE_NORMAL, null);
            socket = null;
        }
    }

    private OkHttpClient client() {
        if (client == null) {
            client = RetrofitClient.getHttpClient(context).newBuilder()
                    .readTimeout(0, TimeUnit.MILLISECONDS)
                    .pingInterval(PING_INTERVAL_SECONDS, TimeUnit.SECONDS)
                    .build();
        }
        return client;
    }

    private static final class TelemetryMessage {
        @SerializedName("data") RobotTelemetry data;
    }
}
