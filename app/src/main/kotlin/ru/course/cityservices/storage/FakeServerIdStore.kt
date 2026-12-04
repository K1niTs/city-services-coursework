package ru.course.cityservices.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

private val Context.fakeServerIds by preferencesDataStore(name = "fake_server_ids")

class FakeServerIdStore(private val context: Context) {
    suspend fun nextId(): Long {
        val updated = context.fakeServerIds.edit { preferences ->
            val previous = preferences[LAST_ID] ?: FIRST_ID - 1
            check(previous < Long.MAX_VALUE) { "Fake server request identifiers exhausted" }
            preferences[LAST_ID] = previous + 1
        }
        return checkNotNull(updated[LAST_ID])
    }

    private companion object {
        val LAST_ID = longPreferencesKey("last_request_id")
        const val FIRST_ID = 1L shl 62
    }
}
