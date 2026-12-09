package com.ht.robotvacuumapp.api.service;

import com.ht.robotvacuumapp.api.dto.PairRobotRequest;
import com.ht.robotvacuumapp.api.dto.RobotPageResponse;
import com.ht.robotvacuumapp.api.dto.RobotResponse;
import com.ht.robotvacuumapp.api.dto.RobotTelemetryResponse;
import com.ht.robotvacuumapp.api.dto.RobotCommandRequest;
import com.ht.robotvacuumapp.api.dto.RobotCommandResponse;
import com.ht.robotvacuumapp.api.dto.UpdateRobotNameRequest;
import com.ht.robotvacuumapp.api.dto.RobotRequest;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface RobotApiService {
    @POST("api/v1/robots")
    Call<RobotResponse> createRobot(@Header("Authorization") String authorization, @Body RobotRequest request);

    @PUT("api/v1/robots/{id}")
    Call<RobotResponse> updateAdminRobot(@Header("Authorization") String authorization,
                                        @Path("id") long id, @Body RobotRequest request);

    @DELETE("api/v1/robots/{id}")
    Call<Void> deleteRobot(@Header("Authorization") String authorization, @Path("id") long id);

    @GET("api/v1/robots/{id}")
    Call<RobotResponse> getRobot(@Header("Authorization") String authorization, @Path("id") long id);

    @POST("api/v1/robots/{id}/commands")
    Call<RobotCommandResponse> sendCommand(@Header("Authorization") String authorization,
                                          @Path("id") long id, @Body RobotCommandRequest request);

    @GET("api/v1/robots/{id}/telemetry")
    Call<RobotTelemetryResponse> getTelemetry(@Header("Authorization") String authorization, @Path("id") long id);

    @POST("api/v1/robots/{id}/unpair")
    Call<RobotResponse> unpairRobot(@Header("Authorization") String authorization, @Path("id") long id);

    @PUT("api/v1/robots/{id}")
    Call<RobotResponse> renameRobot(@Header("Authorization") String authorization,
                                   @Path("id") long id, @Body UpdateRobotNameRequest request);

    @POST("api/v1/robots/pair")
    Call<RobotResponse> pairRobot(@Header("Authorization") String authorization, @Body PairRobotRequest request);

    @GET("api/v1/robots")
    Call<RobotPageResponse> getRobots(@Header("Authorization") String authorization,
                                     @Query("page") int page, @Query("size") int size, @Query("sort") String sort,
                                     @Query("q") String query);
}
