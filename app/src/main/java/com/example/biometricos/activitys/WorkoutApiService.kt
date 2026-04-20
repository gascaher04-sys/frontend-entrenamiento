package com.example.biometricos.activitys

import com.example.biometricos.dominios.Workout
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface WorkoutApiService {
    @GET("workouts")
    suspend fun getWorkouts(): List<Workout>

    @POST("workouts")
    suspend fun syncWorkout(@Body workout: Workout): Response<Unit>

    companion object {
        private const val BASE_URL = "https://back-entrenamiento.onrender.com/"

        fun create(): WorkoutApiService {
            val logger = HttpLoggingInterceptor().apply { 
                level = HttpLoggingInterceptor.Level.BODY 
            }
            
            val client = OkHttpClient.Builder()
                .addInterceptor(logger)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(WorkoutApiService::class.java)
        }
    }
}
