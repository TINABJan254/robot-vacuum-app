package com.ht.robotvacuumapp.api.service;

import com.ht.robotvacuumapp.api.dto.AdminSummaryResponse;
import com.ht.robotvacuumapp.api.dto.CreateUserRequest;
import com.ht.robotvacuumapp.api.dto.UpdateUserRequest;
import com.ht.robotvacuumapp.api.dto.UserDto;
import com.ht.robotvacuumapp.api.dto.UserPageResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface UserApiService {
    @GET("api/v1/admin/summary")
    Call<AdminSummaryResponse> getAdminSummary(@Header("Authorization") String authorization);

    @GET("api/v1/users")
    Call<UserPageResponse> getUsers(@Header("Authorization") String authorization,
            @Query("page") int page, @Query("size") int size, @Query("sort") String sort,
            @Query("q") String query);

    @POST("api/v1/users")
    Call<UserDto> createUser(@Header("Authorization") String authorization, @Body CreateUserRequest request);

    @PUT("api/v1/users/{id}")
    Call<UserDto> updateUser(@Header("Authorization") String authorization,
            @Path("id") long id, @Body UpdateUserRequest request);

    @DELETE("api/v1/users/{id}")
    Call<Void> deleteUser(@Header("Authorization") String authorization, @Path("id") long id);
}
