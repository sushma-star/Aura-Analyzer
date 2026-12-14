package com.sushma.auraanalyzer.domain

import android.content.Context
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.HistoryRepository
import com.sushma.auraanalyzer.data.model.Measurement
import com.sushma.auraanalyzer.data.model.ScanRecord
import com.sushma.auraanalyzer.data.model.ScanType
import java.util.UUID

/** Builds the aura reading for a finished scan and saves it to history. Returns the record id. */
class ScanRecorder(private val context: Context, private val history: HistoryRepository) {

    suspend fun finish(type: ScanType, durationMs: Long, measurements: List<Measurement>, photoPath: String? = null): String {
        val number = history.count() + 1
        val record = ScanRecord(
            id = UUID.randomUUID().toString(),
            name = context.getString(R.string.person_default_name, number),
            timestamp = System.currentTimeMillis(),
            type = type,
            durationMs = durationMs,
            measurements = measurements,
            aura = AuraEngine.compute(measurements),
            photoPath = photoPath,
        )
        history.save(record)
        return record.id
    }
}
