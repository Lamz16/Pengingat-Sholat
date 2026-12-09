package com.lamz.domain.repository

import com.lamz.domain.model.AlarmRingtonePreference
import kotlinx.coroutines.flow.Flow

interface AlarmSoundRepository {
    fun observeRingtonePreference(): Flow<AlarmRingtonePreference>
    suspend fun getRingtonePreference(): AlarmRingtonePreference
    suspend fun saveRingtonePreference(preference: AlarmRingtonePreference)
}
