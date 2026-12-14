package com.sushma.auraanalyzer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sushma.auraanalyzer.data.model.ScanRecord
import com.sushma.auraanalyzer.domain.AuraEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.historyStore by preferencesDataStore(name = "aura_history")

/** Stores every scan locally on the phone (nothing leaves the device). */
class HistoryRepository(private val context: Context) {

    private val key = stringPreferencesKey("records")
    private val json = Json { ignoreUnknownKeys = true }

    val records: Flow<List<ScanRecord>> = context.historyStore.data
        .map { prefs -> decode(prefs[key]).sortedByDescending { it.timestamp } }
        .distinctUntilChanged()

    fun record(id: String): Flow<ScanRecord?> = records.map { list -> list.firstOrNull { it.id == id } }

    suspend fun count(): Int = records.first().size

    suspend fun save(record: ScanRecord) = update { list -> list.filterNot { it.id == record.id } + record }

    suspend fun delete(id: String) = update { list ->
        list.firstOrNull { it.id == id }?.photoPath?.let { runCatching { java.io.File(it).delete() } }
        list.filterNot { it.id == id }
    }

    suspend fun rename(id: String, name: String) =
        update { list -> list.map { if (it.id == id) it.copy(name = name) else it } }

    private suspend fun update(transform: (List<ScanRecord>) -> List<ScanRecord>) {
        context.historyStore.edit { prefs ->
            prefs[key] = json.encodeToString(transform(decode(prefs[key])))
        }
    }

    private fun decode(raw: String?): List<ScanRecord> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<ScanRecord>>(raw) }.getOrDefault(emptyList())
            .map { if (it.aura.positiveEnergy < 0) it.copy(aura = AuraEngine.compute(it.measurements)) else it }
}
