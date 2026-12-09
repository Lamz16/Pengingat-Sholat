package com.example.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiResponseDto<T>(
    @SerialName("code")
    val code: Int,
    @SerialName("message")
    val message: String = "",
    @SerialName("data")
    val data: T? = null,
)

@Serializable
data class MonthlyPrayerScheduleDto(
    @SerialName("provinsi")
    val provinsi: String,
    @SerialName("kabkota")
    val kabkota: String,
    @SerialName("bulan")
    val bulan: Int,
    @SerialName("tahun")
    val tahun: Int,
    @SerialName("bulan_nama")
    val bulanNama: String = "",
    @SerialName("jadwal")
    val jadwal: List<DailyScheduleItemDto> = emptyList(),
)

@Serializable
data class DailyScheduleItemDto(
    @SerialName("tanggal")
    val tanggal: Int,
    @SerialName("tanggal_lengkap")
    val tanggalLengkap: String = "",
    @SerialName("hari")
    val hari: String = "",
    @SerialName("imsak")
    val imsak: String,
    @SerialName("subuh")
    val subuh: String,
    @SerialName("terbit")
    val terbit: String,
    @SerialName("dhuha")
    val dhuha: String,
    @SerialName("dzuhur")
    val dzuhur: String,
    @SerialName("ashar")
    val ashar: String,
    @SerialName("maghrib")
    val maghrib: String,
    @SerialName("isya")
    val isya: String,
)
