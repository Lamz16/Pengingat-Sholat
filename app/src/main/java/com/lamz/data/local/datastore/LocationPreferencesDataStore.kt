package com.lamz.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lamz.domain.model.AlarmRingtonePreference
import com.lamz.domain.model.UserLocation
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.locationPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pengingat_sholat_prefs",
)

@Singleton
class LocationPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore: DataStore<Preferences>
        get() = context.locationPreferencesDataStore

    private val safePreferences: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    fun observeSavedLocation(): Flow<UserLocation?> = safePreferences.map { prefs ->
        val province = prefs[KEY_PROVINCE]?.takeIf { it.isNotBlank() }
        val city = prefs[KEY_CITY]?.takeIf { it.isNotBlank() }
        if (province != null && city != null) {
            UserLocation(province = province, city = city)
        } else {
            null
        }
    }

    suspend fun getSavedLocation(): UserLocation? = observeSavedLocation().first()

    fun observeOnboardingCompleted(): Flow<Boolean> = safePreferences.map { prefs ->
        val completed = prefs[KEY_ONBOARDING_COMPLETED] ?: false
        val hasProvince = !prefs[KEY_PROVINCE].isNullOrBlank()
        val hasCity = !prefs[KEY_CITY].isNullOrBlank()
        completed && hasProvince && hasCity
    }

    suspend fun saveLocation(location: UserLocation) {
        dataStore.edit { prefs ->
            prefs[KEY_PROVINCE] = location.province.trim()
            prefs[KEY_CITY] = location.city.trim()
            prefs[KEY_ONBOARDING_COMPLETED] = true
        }
    }

    fun observeLastSyncEpochMillis(): Flow<Long?> = safePreferences.map { prefs ->
        prefs[KEY_LAST_SYNC_EPOCH_MILLIS]
    }

    suspend fun updateLastSyncEpochMillis(epochMillis: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNC_EPOCH_MILLIS] = epochMillis
        }
    }

    fun observeAlarmRingtonePreference(): Flow<AlarmRingtonePreference> = safePreferences.map { prefs ->
        AlarmRingtonePreference(
            uri = prefs[KEY_ALARM_RINGTONE_URI]?.takeIf { it.isNotBlank() },
            title = prefs[KEY_ALARM_RINGTONE_TITLE]?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun getAlarmRingtonePreference(): AlarmRingtonePreference =
        observeAlarmRingtonePreference().first()

    suspend fun saveAlarmRingtonePreference(preference: AlarmRingtonePreference) {
        dataStore.edit { prefs ->
            val cleanUri = preference.uri?.trim()?.takeIf { it.isNotBlank() }
            val cleanTitle = preference.title?.trim()?.takeIf { it.isNotBlank() }
            if (cleanUri != null) {
                prefs[KEY_ALARM_RINGTONE_URI] = cleanUri
            } else {
                prefs.remove(KEY_ALARM_RINGTONE_URI)
            }
            if (cleanTitle != null) {
                prefs[KEY_ALARM_RINGTONE_TITLE] = cleanTitle
            } else {
                prefs.remove(KEY_ALARM_RINGTONE_TITLE)
            }
        }
    }

    private companion object {
        val KEY_PROVINCE = stringPreferencesKey("selected_province")
        val KEY_CITY = stringPreferencesKey("selected_city")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_LAST_SYNC_EPOCH_MILLIS = longPreferencesKey("last_sync_epoch_millis")
        val KEY_ALARM_RINGTONE_URI = stringPreferencesKey("alarm_ringtone_uri")
        val KEY_ALARM_RINGTONE_TITLE = stringPreferencesKey("alarm_ringtone_title")
    }
}
