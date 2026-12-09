package com.example.data.remote

import com.example.data.remote.dto.ApiResponseDto
import com.example.data.remote.dto.MonthlyPrayerScheduleDto
import retrofit2.http.GET
import retrofit2.http.Query

interface EquranApi {

    @GET("shalat/provinsi")
    suspend fun getProvinces(): ApiResponseDto<List<String>>

    @GET("shalat/kabkota")
    suspend fun getCities(
        @Query("provinsi") province: String,
    ): ApiResponseDto<List<String>>

    @GET("shalat")
    suspend fun getMonthlySchedule(
        @Query("provinsi") province: String,
        @Query("kabkota") city: String,
        @Query("bulan") month: Int,
        @Query("tahun") year: Int,
    ): ApiResponseDto<MonthlyPrayerScheduleDto>

    companion object {
        const val BASE_URL = "https://equran.id/api/v2/"
    }
}
