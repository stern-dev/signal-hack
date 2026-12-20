package com.example.game

import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class SectorRecord(
    val level: Int,
    val fewestTurns: Int,
    val bestIntegrity: Int,
    val seedCode: String,
)

@Immutable
data class HighScoresSummary(
    val bestLevel: Int = 1,
    val globalFewestTurns: Int? = null,
    val totalCleared: Int = 0,
    val sectorRecords: List<SectorRecord> = emptyList(),
)

data class RecordUpdateResult(
    val summary: HighScoresSummary,
    val isNewRecord: Boolean,
)

/**
 * Local-only persistence layer for Signal Hack high scores using SharedPreferences + org.json.
 * Stores best sector reached, total cleared count, and per-sector fewest-turns records.
 */
class HighScoreRepository(private val prefs: SharedPreferences) {

    fun getSummary(): HighScoresSummary {
        val records = readRecords().sortedBy { it.level }
        val savedBest = prefs.getInt(KEY_BEST_LEVEL, 1).coerceAtLeast(1)
        val highestFromRecords = records.maxOfOrNull { it.level } ?: 1
        val totalCleared = prefs.getInt(KEY_TOTAL_CLEARED, 0).coerceAtLeast(0)
        val globalFewest = records.minOfOrNull { it.fewestTurns }
        return HighScoresSummary(
            bestLevel = maxOf(savedBest, highestFromRecords),
            globalFewestTurns = globalFewest,
            totalCleared = totalCleared,
            sectorRecords = records,
        )
    }

    fun recordSectorClear(
        level: Int,
        turns: Int,
        integrity: Int,
        seedCode: String,
    ): RecordUpdateResult {
        val currentSummary = getSummary()
        val existingMap = currentSummary.sectorRecords.associateBy { it.level }.toMutableMap()
        val existing = existingMap[level]

        val improvedSector = existing == null ||
            turns < existing.fewestTurns ||
            (turns == existing.fewestTurns && integrity > existing.bestIntegrity)

        if (improvedSector) {
            existingMap[level] = SectorRecord(
                level = level,
                fewestTurns = turns,
                bestIntegrity = integrity,
                seedCode = seedCode,
            )
        }

        val unlockedNextBest = level + 1
        val newBestLevel = maxOf(currentSummary.bestLevel, unlockedNextBest)
        val beatBestLevel = unlockedNextBest > currentSummary.bestLevel
        val newTotalCleared = currentSummary.totalCleared + 1

        val sortedRecords = existingMap.values.sortedBy { it.level }
        prefs.edit()
            .putInt(KEY_BEST_LEVEL, newBestLevel)
            .putInt(KEY_TOTAL_CLEARED, newTotalCleared)
            .putString(KEY_SECTOR_RECORDS_JSON, encodeRecords(sortedRecords))
            .apply()

        val updatedSummary = HighScoresSummary(
            bestLevel = newBestLevel,
            globalFewestTurns = sortedRecords.minOfOrNull { it.fewestTurns },
            totalCleared = newTotalCleared,
            sectorRecords = sortedRecords,
        )

        return RecordUpdateResult(
            summary = updatedSummary,
            isNewRecord = improvedSector || beatBestLevel,
        )
    }

    /**
     * Clears only high-score keys, leaving audio, CRT, and tutorial preferences intact.
     */
    fun clearAllScores(): HighScoresSummary {
        prefs.edit()
            .remove(KEY_BEST_LEVEL)
            .remove(KEY_TOTAL_CLEARED)
            .remove(KEY_SECTOR_RECORDS_JSON)
            .apply()
        return HighScoresSummary(
            bestLevel = 1,
            globalFewestTurns = null,
            totalCleared = 0,
            sectorRecords = emptyList(),
        )
    }

    private fun readRecords(): List<SectorRecord> {
        val raw = prefs.getString(KEY_SECTOR_RECORDS_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val level = obj.optInt(FIELD_LEVEL, -1)
                    val turns = obj.optInt(FIELD_TURNS, -1)
                    val integrity = obj.optInt(FIELD_INTEGRITY, 0).coerceIn(0, MAX_INTEGRITY)
                    val seed = obj.optString(FIELD_SEED, "0000")
                    if (level >= 1 && turns >= 0) {
                        add(
                            SectorRecord(
                                level = level,
                                fewestTurns = turns,
                                bestIntegrity = integrity,
                                seedCode = seed,
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeRecords(records: List<SectorRecord>): String {
        val array = JSONArray()
        for (record in records) {
            val obj = JSONObject()
                .put(FIELD_LEVEL, record.level)
                .put(FIELD_TURNS, record.fewestTurns)
                .put(FIELD_INTEGRITY, record.bestIntegrity)
                .put(FIELD_SEED, record.seedCode)
            array.put(obj)
        }
        return array.toString()
    }

    companion object {
        const val KEY_BEST_LEVEL = "best_level"
        const val KEY_TOTAL_CLEARED = "total_cleared"
        const val KEY_SECTOR_RECORDS_JSON = "sector_records_json"

        private const val FIELD_LEVEL = "level"
        private const val FIELD_TURNS = "fewestTurns"
        private const val FIELD_INTEGRITY = "bestIntegrity"
        private const val FIELD_SEED = "seedCode"
    }
}
