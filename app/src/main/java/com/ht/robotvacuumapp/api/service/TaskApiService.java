package com.ht.robotvacuumapp.api.service;

import com.ht.robotvacuumapp.api.dto.TaskPageResponse;
import com.ht.robotvacuumapp.api.dto.TaskSummaryResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Query;

public interface TaskApiService {
    @GET("api/v1/tasks/summary")
    Call<TaskSummaryResponse> getSummary(@Header("Authorization") String authorization,
                                        @Query("robotId") long robotId);

    @GET("api/v1/tasks")
    Call<TaskPageResponse> getTasks(@Header("Authorization") String authorization,
                                    @Query("robotId") long robotId,
                                    @Query("page") int page,
                                    @Query("size") int size,
                                    @Query("sort") String sort);
}
