package com.fitbandtracker.app.data.remote

import com.fitbandtracker.app.data.remote.dto.WgerExerciseInfoResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface WgerExerciseApi {
    @GET("exerciseinfo/")
    suspend fun getExercises(
        @Query("limit") limit: Int = 80,
        @Query("offset") offset: Int = 0,
        @Query("muscles") muscleId: Int? = null
    ): WgerExerciseInfoResponse
}
