package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalExtrasState(
    val heroClassId: String = "assault",
    val equippedDroneId: String = "",
    val equippedWingsId: String = "",
    val equippedAuraId: String = "",
    val equippedTrailId: String = "",
    val bestWave: Int = 0,
    val dailyKills: Int = 0,
    val dailyChests: Int = 0,
    val dailyBosses: Int = 0,
    val dailyWaves: Int = 0,
    val claimedQuestIds: Set<String> = emptySet(),
    val dayKey: String = ""
)

class PlayerExtrasStore(context: Context, userId: String) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("pixelstrike_extras_$userId", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<LocalExtrasState> = _state.asStateFlow()

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun load(): LocalExtrasState {
        val today = todayKey()
        val storedDay = prefs.getString("dayKey", "") ?: ""
        val isNewDay = storedDay != today
        val claimedAll = prefs.getStringSet("claimedQuests", emptySet())?.toSet() ?: emptySet()
        val keptClaimed = if (isNewDay) claimedAll.filterNot { it.startsWith("d_") }.toSet() else claimedAll
        if (isNewDay) {
            prefs.edit()
                .putString("dayKey", today)
                .putInt("dailyKills", 0)
                .putInt("dailyChests", 0)
                .putInt("dailyBosses", 0)
                .putInt("dailyWaves", 0)
                .putStringSet("claimedQuests", keptClaimed)
                .apply()
        }
        return LocalExtrasState(
            heroClassId = prefs.getString("heroClassId", "assault") ?: "assault",
            equippedDroneId = prefs.getString("equippedDroneId", "") ?: "",
            equippedWingsId = prefs.getString("equippedWingsId", "") ?: "",
            equippedAuraId = prefs.getString("equippedAuraId", "") ?: "",
            equippedTrailId = prefs.getString("equippedTrailId", "") ?: "",
            bestWave = prefs.getInt("bestWave", 0),
            dailyKills = if (isNewDay) 0 else prefs.getInt("dailyKills", 0),
            dailyChests = if (isNewDay) 0 else prefs.getInt("dailyChests", 0),
            dailyBosses = if (isNewDay) 0 else prefs.getInt("dailyBosses", 0),
            dailyWaves = if (isNewDay) 0 else prefs.getInt("dailyWaves", 0),
            claimedQuestIds = keptClaimed,
            dayKey = today
        )
    }

    private fun update(block: (LocalExtrasState) -> LocalExtrasState) {
        val next = block(_state.value)
        _state.value = next
        prefs.edit()
            .putString("heroClassId", next.heroClassId)
            .putString("equippedDroneId", next.equippedDroneId)
            .putString("equippedWingsId", next.equippedWingsId)
            .putString("equippedAuraId", next.equippedAuraId)
            .putString("equippedTrailId", next.equippedTrailId)
            .putInt("bestWave", next.bestWave)
            .putInt("dailyKills", next.dailyKills)
            .putInt("dailyChests", next.dailyChests)
            .putInt("dailyBosses", next.dailyBosses)
            .putInt("dailyWaves", next.dailyWaves)
            .putStringSet("claimedQuests", next.claimedQuestIds)
            .putString("dayKey", next.dayKey)
            .apply()
    }

    fun setHeroClass(id: String) = update { it.copy(heroClassId = id) }
    fun setDrone(id: String) = update { it.copy(equippedDroneId = id) }
    fun setWings(id: String) = update { it.copy(equippedWingsId = id) }
    fun setAura(id: String) = update { it.copy(equippedAuraId = id) }
    fun setTrail(id: String) = update { it.copy(equippedTrailId = id) }

    fun recordKill(delta: Int = 1) = update { it.copy(dailyKills = it.dailyKills + delta) }
    fun recordChest() = update { it.copy(dailyChests = it.dailyChests + 1) }
    fun recordBossKill() = update { it.copy(dailyBosses = it.dailyBosses + 1) }
    fun recordWaveCleared(wave: Int) = update {
        it.copy(
            dailyWaves = it.dailyWaves + 1,
            bestWave = maxOf(it.bestWave, wave)
        )
    }

    fun markQuestClaimed(questId: String) = update {
        it.copy(claimedQuestIds = it.claimedQuestIds + questId)
    }
}
