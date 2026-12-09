package com.lamz.data.repository

import com.lamz.data.local.datastore.LocationPreferencesDataStore
import com.lamz.domain.model.AlarmRingtonePreference
import com.lamz.domain.repository.AlarmSoundRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmSoundRepositoryImpl @Inject constructor(
    private val preferencesDataStore: LocationPreferencesDataStore,
) : AlarmSoundRepository {

    override fun observeRingtonePreference(): Flow<AlarmRingtonePreference> =
        preferencesDataStore.observeAlarmRingtonePreference()

    override suspend fun getRingtonePreference(): AlarmRingtonePreference =
        preferencesDataStore.getAlarmRingtonePreference()

    override suspend fun saveRingtonePreference(preference: AlarmRingtonePreference) {
        preferencesDataStore.saveAlarmRingtonePreference(preference)
    }
}
