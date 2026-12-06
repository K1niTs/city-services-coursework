package ru.course.cityservices.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

private val Context.localRequestIds by preferencesDataStore(name = "local_request_ids")

class LocalRequestIdStore(private val context: Context) {
    suspend fun nextId(): Long {
        val updated = context.localRequestIds.edit { preferences ->
            val previous = preferences[LAST_ID] ?: 0L
            check(previous > Long.MIN_VALUE) { "Local request identifiers exhausted" }
            preferences[LAST_ID] = previous - 1
        }
        return checkNotNull(updated[LAST_ID])
    }

    private companion object {
        val LAST_ID = longPreferencesKey("last_request_id")
    }
}
