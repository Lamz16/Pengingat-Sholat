package com.example.data.remote.mapper

import com.example.data.remote.dto.DailyScheduleItemDto
import com.example.data.remote.dto.MonthlyPrayerScheduleDto
import com.example.domain.model.City
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.Province
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object RemotePrayerMapper {

    private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    private val TIME_REGEX = Regex("""(\d{1,2}):(\d{2})""")
    private val ISO_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun mapProvinces(rawList: List<String>): List<Province> =
        rawList
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .map(::Province)

    fun mapCities(provinceName: String, rawList: List<String>): List<City> =
        rawList
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .map { cityName -> City(name = cityName, provinceName = provinceName) }

    fun mapMonthlySchedule(dto: MonthlyPrayerScheduleDto): List<DailyPrayerSchedule> =
        dto.jadwal.map { item ->
            mapDailyItem(
                item = item,
                province = dto.provinsi,
                city = dto.kabkota,
                month = dto.bulan,
                year = dto.tahun,
            )
        }

    fun mapDailyItem(
        item: DailyScheduleItemDto,
        province: String,
        city: String,
        month: Int,
        year: Int,
    ): DailyPrayerSchedule {
        val date = parseDate(
            tanggalLengkap = item.tanggalLengkap,
            year = year,
            month = month,
            day = item.tanggal,
        )
        val dayName = item.hari.trim().ifEmpty {
            date.dayOfWeek.getDisplayName(TextStyle.FULL, INDONESIAN_LOCALE)
        }

        return DailyPrayerSchedule(
            date = date,
            dayName = dayName,
            province = province.trim(),
            city = city.trim(),
            imsak = parsePrayerTime(item.imsak),
            subuh = parsePrayerTime(item.subuh),
            terbit = parsePrayerTime(item.terbit),
            dhuha = parsePrayerTime(item.dhuha),
            dzuhur = parsePrayerTime(item.dzuhur),
            ashar = parsePrayerTime(item.ashar),
            maghrib = parsePrayerTime(item.maghrib),
            isya = parsePrayerTime(item.isya),
        )
    }

    internal fun parseDate(
        tanggalLengkap: String,
        year: Int,
        month: Int,
        day: Int,
    ): LocalDate {
        val cleaned = tanggalLengkap.trim()
        if (cleaned.isNotEmpty()) {
            runCatching { LocalDate.parse(cleaned, ISO_DATE_FORMATTER) }
                .getOrNull()
                ?.let { return it }
        }
        return LocalDate.of(year, month, day)
    }

    internal fun parsePrayerTime(raw: String): LocalTime {
        val match = TIME_REGEX.find(raw.trim())
            ?: throw IllegalArgumentException("Format waktu sholat tidak valid: '$raw'")
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        return LocalTime.of(hour, minute)
    }
}
