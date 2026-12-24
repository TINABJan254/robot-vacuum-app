package com.ht.robotvacuumapp.api;

import android.content.Context;
import com.ht.robotvacuumapp.api.dto.LoginResponse;
import com.ht.robotvacuumapp.api.dto.RefreshTokenRequest;
import com.ht.robotvacuumapp.api.service.AuthApiService;
import com.ht.robotvacuumapp.model.local.TokenManager;
import java.io.IOException;
import okhttp3.Authenticator;
import okhttp3.HttpUrl;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Retrofit;

public class TokenAuthenticator implements Authenticator {
    private final Context context;
    private final TokenManager tokens;
    private final HttpUrl baseUrl;

    public TokenAuthenticator(Context context) {
        this.context = context.getApplicationContext();
        this.tokens = TokenManager.getInstance(this.context);
        this.baseUrl = HttpUrl.get(ApiConfig.getBaseUrl(this.context));
    }

    @Override
    public synchronized Request authenticate(Route route, Response response) throws IOException {
        Request request = response.request();
        String authorization = request.header("Authorization");

        if (authorization == null) return null;

        for (Response prior = response.priorResponse(); prior != null; prior = prior.priorResponse()) {
            if (prior.code() == 401) return null;
        }

        String refreshToken;
        synchronized (tokens) {
            String currentAuthorization = tokens.getAuthHeader();
            refreshToken = tokens.getRefreshToken();
            if (currentAuthorization == null) return null;

            if (!authorization.equals(currentAuthorization)) {
                return request.newBuilder().header("Authorization", currentAuthorization).build();
            }

            if (refreshToken == null || refreshToken.isEmpty()) {
                tokens.clearSession();
                return null;
            }
        }

        Retrofit retrofit = RetrofitClient.getRetrofitInstance(context);
        if (!baseUrl.equals(retrofit.baseUrl())) throw new IOException("Server changed");
        AuthApiService authService = retrofit.create(AuthApiService.class);
        retrofit2.Response<LoginResponse> refreshed = authService.refresh(new RefreshTokenRequest(refreshToken)).execute();
        if (refreshed.errorBody() != null) refreshed.errorBody().close();

        synchronized (tokens) {

            if (!refreshToken.equals(tokens.getRefreshToken()) || !authorization.equals(tokens.getAuthHeader())) {
                throw new IOException("Session changed");
            }
            if (refreshed.code() == 401) {
                tokens.clearSession();
                return null;
            }

            if (!refreshed.isSuccessful()) {
                throw new IOException("Unable to refresh token (HTTP " + refreshed.code() + ")");
            }

            LoginResponse session = refreshed.body();
            tokens.saveSession(session);
            return request.newBuilder().header("Authorization", tokens.getAuthHeader()).build();
        }
    }
}
