package com.anvil.meetingindicator.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "anvil")

/**
 * Persists the resolved device host (IP or `.local` hostname) across app
 * launches. Settings (#15) gains a "forget device" action that clears this.
 */
class HostStore(private val context: Context) {

    private val keyHost = stringPreferencesKey("host")
    private val keyPort = stringPreferencesKey("port")

    val host: Flow<String?> = context.preferencesDataStore.data.map { it[keyHost] }
    val port: Flow<Int?> = context.preferencesDataStore.data.map { it[keyPort]?.toIntOrNull() }

    suspend fun save(host: String, port: Int = 80) {
        context.preferencesDataStore.edit {
            it[keyHost] = host
            it[keyPort] = port.toString()
        }
    }

    suspend fun clear() {
        context.preferencesDataStore.edit { prefs ->
            prefs.remove(keyHost)
            prefs.remove(keyPort)
        }
    }
}
