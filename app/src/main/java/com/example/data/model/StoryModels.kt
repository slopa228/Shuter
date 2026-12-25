package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StoryObjectiveType {
    DIALOGUE,
    KILLS,
    CHESTS,
    BOSS_KILLS
}

data class StoryCheckpointDef(
    val id: String,
    val title: String,
    val speaker: String,
    val dialogue: String,
    val mapId: String,
    val objectiveType: StoryObjectiveType,
    val goalCount: Int,
    val rewardCoins: Int,
    val rewardXp: Int
)

data class StoryChapterDef(
    val index: Int,
    val title: String,
    val subtitle: String,
    val mapId: String,
    val checkpoints: List<StoryCheckpointDef>
)

@Keep
@IgnoreExtraProperties
data class StoryProgress(
    val userId: String = "",
    val chapterIndex: Int = 0,
    val checkpointIndex: Int = 0,
    val currentCheckpointId: String = "ch1_cp1",
    val currentProgress: Int = 0,
    val completedIds: List<String> = emptyList(),
    val lastSavedLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object StoryCatalog {
    val chapters: List<StoryChapterDef> = listOf(
        StoryChapterDef(
            index = 0,
            title = "Глава 1 • Застава на рассвете",
            subtitle = "Древние руины",
            mapId = "ruins",
            checkpoints = listOf(
                StoryCheckpointDef(
                    id = "ch1_cp1",
                    title = "Пробуждение у костра",
                    speaker = "Командир Волк",
                    dialogue = "Боец, связь с внешним миром оборвалась. Укрепим периметр руин — сначала сохрани координаты на нашей точке.",
                    mapId = "ruins",
                    objectiveType = StoryObjectiveType.DIALOGUE,
                    goalCount = 1,
                    rewardCoins = 80,
                    rewardXp = 40
                ),
                StoryCheckpointDef(
                    id = "ch1_cp2",
                    title = "Первая зачистка",
                    speaker = "Командир Волк",
                    dialogue = "Зомби и стреляющие скелеты лезут из-за стен. Устрани 5 врагов на арене и возвращайся за наградой.",
                    mapId = "ruins",
                    objectiveType = StoryObjectiveType.KILLS,
                    goalCount = 5,
                    rewardCoins = 150,
                    rewardXp = 80
                ),
                StoryCheckpointDef(
                    id = "ch1_cp3",
                    title = "Забытый тайник",
                    speaker = "Разведчица Кира",
                    dialogue = "Я видела отблеск золота в руинах! Открой 1 сундук, чтобы пополнить припасы перед переходом в город.",
                    mapId = "ruins",
                    objectiveType = StoryObjectiveType.CHESTS,
                    goalCount = 1,
                    rewardCoins = 180,
                    rewardXp = 90
                )
            )
        ),
        StoryChapterDef(
            index = 1,
            title = "Глава 2 • Неоновый карантин",
            subtitle = "Кибер-город",
            mapId = "cyber_city",
            checkpoints = listOf(
                StoryCheckpointDef(
                    id = "ch2_cp1",
                    title = "Сигнал с вышки",
                    speaker = "Разведчица Кира",
                    dialogue = "В кибер-городе поймали зашифрованный маяк. Зафиксируй точку сохранения — здесь полно снайперов и скелетов.",
                    mapId = "cyber_city",
                    objectiveType = StoryObjectiveType.DIALOGUE,
                    goalCount = 1,
                    rewardCoins = 100,
                    rewardXp = 60
                ),
                StoryCheckpointDef(
                    id = "ch2_cp2",
                    title = "Снайперы пустоши",
                    speaker = "Разведчица Кира",
                    dialogue = "Прорвись через кварталы: победи 12 врагов. Помни, скелеты держат дистанцию — зажимай их к стенам!",
                    mapId = "cyber_city",
                    objectiveType = StoryObjectiveType.KILLS,
                    goalCount = 12,
                    rewardCoins = 260,
                    rewardXp = 130
                ),
                StoryCheckpointDef(
                    id = "ch2_cp3",
                    title = "Конвой снабжения",
                    speaker = "Инженер Громов",
                    dialogue = "Бронетранспорт оставил запечатанные ящики. Открой 2 сундука на карте кибер-города.",
                    mapId = "cyber_city",
                    objectiveType = StoryObjectiveType.CHESTS,
                    goalCount = 2,
                    rewardCoins = 300,
                    rewardXp = 150
                )
            )
        ),
        StoryChapterDef(
            index = 2,
            title = "Глава 3 • Пепел реактора",
            subtitle = "Огненное ядро",
            mapId = "lava_core",
            checkpoints = listOf(
                StoryCheckpointDef(
                    id = "ch3_cp1",
                    title = "Огненный рубеж",
                    speaker = "Инженер Громов",
                    dialogue = "Источник заразы питается от реактора. Активируй точку сохранения — дальше будет жарко.",
                    mapId = "lava_core",
                    objectiveType = StoryObjectiveType.DIALOGUE,
                    goalCount = 1,
                    rewardCoins = 140,
                    rewardXp = 80
                ),
                StoryCheckpointDef(
                    id = "ch3_cp2",
                    title = "Охота на титана",
                    speaker = "Инженер Громов",
                    dialogue = "Внутри комплекса бродит босс. Повергни 1 босса, чтобы открыть путь к главному серверу.",
                    mapId = "lava_core",
                    objectiveType = StoryObjectiveType.BOSS_KILLS,
                    goalCount = 1,
                    rewardCoins = 420,
                    rewardXp = 220
                ),
                StoryCheckpointDef(
                    id = "ch3_cp3",
                    title = "Эвакуация данных",
                    speaker = "Командир Волк",
                    dialogue = "Пока идёт копирование ключей, удерживай сектор — одолей 15 врагов!",
                    mapId = "lava_core",
                    objectiveType = StoryObjectiveType.KILLS,
                    goalCount = 15,
                    rewardCoins = 380,
                    rewardXp = 190
                )
            )
        ),
        StoryChapterDef(
            index = 3,
            title = "Глава 4 • Сердце вируса",
            subtitle = "Финальный штурм",
            mapId = "ruins",
            checkpoints = listOf(
                StoryCheckpointDef(
                    id = "ch4_cp1",
                    title = "Последний брифинг",
                    speaker = "Командир Волк",
                    dialogue = "Мы почти у цели. Это последняя точка сохранения перед финальным штурмом — проверь броню и аптечки!",
                    mapId = "ruins",
                    objectiveType = StoryObjectiveType.DIALOGUE,
                    goalCount = 1,
                    rewardCoins = 200,
                    rewardXp = 120
                ),
                StoryCheckpointDef(
                    id = "ch4_cp2",
                    title = "Перехват орды",
                    speaker = "Разведчица Кира",
                    dialogue = "Все заражённые стягиваются к руинам. Продержись и уничтожь 20 врагов!",
                    mapId = "ruins",
                    objectiveType = StoryObjectiveType.KILLS,
                    goalCount = 20,
                    rewardCoins = 500,
                    rewardXp = 250
                ),
                StoryCheckpointDef(
                    id = "ch4_cp3",
                    title = "Конец карантина",
                    speaker = "Командир Волк",
                    dialogue = "Срази главного босса и спаси выживших. Эта победа войдёт в историю PixelStrike!",
                    mapId = "ruins",
                    objectiveType = StoryObjectiveType.BOSS_KILLS,
                    goalCount = 1,
                    rewardCoins = 750,
                    rewardXp = 400
                )
            )
        )
    )

    val allCheckpoints: List<Pair<StoryChapterDef, StoryCheckpointDef>>
        get() = chapters.flatMap { ch -> ch.checkpoints.map { cp -> ch to cp } }

    fun activeChapter(progress: StoryProgress): StoryChapterDef? =
        chapters.getOrNull(progress.chapterIndex)

    fun activeCheckpoint(progress: StoryProgress): StoryCheckpointDef? =
        activeChapter(progress)?.checkpoints?.getOrNull(progress.checkpointIndex)

    fun isCampaignComplete(progress: StoryProgress): Boolean =
        progress.chapterIndex >= chapters.size

    fun nextPosition(chapterIndex: Int, checkpointIndex: Int): Pair<Int, Int> {
        val ch = chapters.getOrNull(chapterIndex) ?: return chapters.size to 0
        return if (checkpointIndex + 1 < ch.checkpoints.size) {
            chapterIndex to (checkpointIndex + 1)
        } else {
            (chapterIndex + 1) to 0
        }
    }

    fun objectiveLabel(cp: StoryCheckpointDef, current: Int): String = when (cp.objectiveType) {
        StoryObjectiveType.DIALOGUE -> "Сохранить точку и принять брифинг"
        StoryObjectiveType.KILLS -> "Уничтожить врагов: ${current.coerceAtMost(cp.goalCount)} / ${cp.goalCount}"
        StoryObjectiveType.CHESTS -> "Открыть сундуки: ${current.coerceAtMost(cp.goalCount)} / ${cp.goalCount}"
        StoryObjectiveType.BOSS_KILLS -> "Победить босса: ${current.coerceAtMost(cp.goalCount)} / ${cp.goalCount}"
    }
}
