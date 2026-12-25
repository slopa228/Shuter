package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class HeroClass(
    val id: String,
    val title: String,
    val ultName: String,
    val ultDesc: String,
    val cooldownSec: Float,
    val color: Long
) {
    ASSAULT(
        id = "assault",
        title = "Штурмовик",
        ultName = "Волна",
        ultDesc = "Взрывная волна вокруг героя: сильный урон и отталкивание врагов.",
        cooldownSec = 9.0f,
        color = 0xFFFF6D00L
    ),
    PHANTOM(
        id = "phantom",
        title = "Призрак",
        ultName = "Рывок",
        ultDesc = "Быстрый рывок вперёд с неуязвимостью на 0.85 секунды.",
        cooldownSec = 4.5f,
        color = 0xFF00E5FFL
    ),
    ENGINEER(
        id = "engineer",
        title = "Инженер",
        ultName = "Купол",
        ultDesc = "Защитный щит-купол на 4.5с и восстановление +70 щита.",
        cooldownSec = 11.0f,
        color = 0xFF22C55EL
    ),
    BLITZ(
        id = "blitz",
        title = "Шквал",
        ultName = "Ярость",
        ultDesc = "Двойная скорость стрельбы и бесконечные патроны на 4.5с.",
        cooldownSec = 12.0f,
        color = 0xFFA855F7L
    );

    companion object {
        fun byId(id: String): HeroClass = entries.firstOrNull { it.id == id } ?: ASSAULT
    }
}

data class DroneDef(
    val id: String,
    val name: String,
    val rarity: ItemRarity,
    val price: Int,
    val colorHex: Long,
    val fireCooldownSec: Float,
    val damage: Int,
    val coinBonusPct: Int,
    val shieldRegenBoost: Boolean = false,
    val chestPointer: Boolean = false,
    val description: String
)

enum class CosmeticSlot(val labelRu: String) {
    WINGS("Крылья"),
    AURA("Аура"),
    TRAIL("След")
}

data class CosmeticDef(
    val id: String,
    val name: String,
    val slot: CosmeticSlot,
    val rarity: ItemRarity,
    val price: Int,
    val colorHex: Long,
    val secondaryHex: Long,
    val description: String
)

data class QuestDef(
    val id: String,
    val title: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val metric: QuestMetric,
    val isDaily: Boolean
)

enum class QuestMetric {
    DAILY_KILLS,
    DAILY_CHESTS,
    DAILY_BOSSES,
    DAILY_WAVES,
    TOTAL_KILLS,
    TOTAL_BOSSES,
    TOTAL_CHESTS
}

data class TeleporterPair(
    val id: String,
    val ax: Float,
    val ay: Float,
    val bx: Float,
    val by: Float,
    val color: Long
)

data class TrapPad(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val cycleSec: Float = 3.2f,
    val phaseOffset: Float = 0f,
    val damage: Int = 18
)

data class BreakableWall(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val maxHp: Int,
    val rewardCoins: Int
)

object ExtraCatalog {
    val drones = listOf(
        DroneDef(
            id = "drone_spark",
            name = "Дрон «Искра»",
            rarity = ItemRarity.RARE,
            price = 650,
            colorHex = 0xFF38BDF8L,
            fireCooldownSec = 0.65f,
            damage = 16,
            coinBonusPct = 5,
            description = "Летает рядом и автоматически стреляет лазером по врагам."
        ),
        DroneDef(
            id = "drone_magnet",
            name = "Дрон «Магнит»",
            rarity = ItemRarity.EPIC,
            price = 1250,
            colorHex = 0xFFFFB800L,
            fireCooldownSec = 0.85f,
            damage = 20,
            coinBonusPct = 25,
            chestPointer = true,
            description = "Показывает стрелку к ближайшему сундуку и даёт +25% монет."
        ),
        DroneDef(
            id = "drone_omega",
            name = "Дрон «Жнец»",
            rarity = ItemRarity.LEGENDARY,
            price = 3200,
            colorHex = 0xFFDC2626L,
            fireCooldownSec = 0.32f,
            damage = 34,
            coinBonusPct = 35,
            shieldRegenBoost = true,
            chestPointer = true,
            description = "Боевой дрон: быстрый огонь, указатель сундуков, +35% монет и реген щита."
        )
    )

    val cosmetics = listOf(
        CosmeticDef(
            id = "wings_neon",
            name = "Тактические крылья",
            slot = CosmeticSlot.WINGS,
            rarity = ItemRarity.RARE,
            price = 420,
            colorHex = 0xFF65A30DL,
            secondaryHex = 0xFF9CA3AFL,
            description = "Укреплённый ранец с крыльями разведчика."
        ),
        CosmeticDef(
            id = "wings_flame",
            name = "Огненные крылья",
            slot = CosmeticSlot.WINGS,
            rarity = ItemRarity.EPIC,
            price = 950,
            colorHex = 0xFFFF6D00L,
            secondaryHex = 0xFFFDE047L,
            description = "Пылающие крылья Феникса с анимацией взмаха."
        ),
        CosmeticDef(
            id = "wings_abyss",
            name = "Костяные крылья",
            slot = CosmeticSlot.WINGS,
            rarity = ItemRarity.LEGENDARY,
            price = 2200,
            colorHex = 0xFFE5E7EBL,
            secondaryHex = 0xFFDC2626L,
            description = "Легендарные тёмно-костяные крылья охотника на мертвецов."
        ),
        CosmeticDef(
            id = "aura_storm",
            name = "Аура молний",
            slot = CosmeticSlot.AURA,
            rarity = ItemRarity.RARE,
            price = 480,
            colorHex = 0xFF38BDF8L,
            secondaryHex = 0xFFFFFFFFL,
            description = "Электрическое кольцо искр вокруг персонажа."
        ),
        CosmeticDef(
            id = "aura_gold",
            name = "Золотая аура",
            slot = CosmeticSlot.AURA,
            rarity = ItemRarity.LEGENDARY,
            price = 1800,
            colorHex = 0xFFFFB800L,
            secondaryHex = 0xFFFDE047L,
            description = "Сияние чемпиона, заметное всем игрокам на карте."
        ),
        CosmeticDef(
            id = "aura_frost",
            name = "Ледяной вихрь",
            slot = CosmeticSlot.AURA,
            rarity = ItemRarity.EPIC,
            price = 920,
            colorHex = 0xFF7DD3FCL,
            secondaryHex = 0xFFE0F2FEL,
            description = "Вращающиеся морозные частицы вокруг героя."
        ),
        CosmeticDef(
            id = "trail_neon",
            name = "Токсичный след",
            slot = CosmeticSlot.TRAIL,
            rarity = ItemRarity.RARE,
            price = 320,
            colorHex = 0xFF84CC16L,
            secondaryHex = 0xFF65A30DL,
            description = "Кислотно-зелёные следы при беге."
        ),
        CosmeticDef(
            id = "trail_lava",
            name = "Огненный след",
            slot = CosmeticSlot.TRAIL,
            rarity = ItemRarity.EPIC,
            price = 750,
            colorHex = 0xFFF97316L,
            secondaryHex = 0xFFFDE047L,
            description = "Тлеющие угли за каждым шагом."
        )
    )

    val quests = listOf(
        QuestDef("d_kills_20", "Охотник дня: победи 20 врагов", 20, 260, 120, QuestMetric.DAILY_KILLS, true),
        QuestDef("d_chests_4", "Кладоискатель: открой 4 сундука", 4, 220, 100, QuestMetric.DAILY_CHESTS, true),
        QuestDef("d_boss_1", "Гроза боссов: победи 1 босса", 1, 450, 220, QuestMetric.DAILY_BOSSES, true),
        QuestDef("d_wave_3", "Выживание: пройди 3 волны", 3, 380, 180, QuestMetric.DAILY_WAVES, true),
        QuestDef("a_kills_100", "Ветеран: 100 убийств всего", 100, 900, 350, QuestMetric.TOTAL_KILLS, false),
        QuestDef("a_boss_5", "Убийца титанов: 5 боссов всего", 5, 1600, 500, QuestMetric.TOTAL_BOSSES, false),
        QuestDef("a_chests_20", "Мародёр: 20 сундуков всего", 20, 1100, 400, QuestMetric.TOTAL_CHESTS, false)
    )

    val quickPings = listOf(
        "Иду к боссу!" to 0xFFA855F7L,
        "Тут сундук!" to 0xFFFFB800L,
        "Помогите!" to 0xFFFF3B5CL,
        "Сюда!" to 0xFF00E5FFL
    )

    fun droneById(id: String): DroneDef? = drones.firstOrNull { it.id == id }
    fun cosmeticById(id: String): CosmeticDef? = cosmetics.firstOrNull { it.id == id }

    fun teleportersForMap(mapId: String): List<TeleporterPair> {
        val s = MapExpander.scaleFactorFor(mapId)
        val base = when (mapId) {
            "ruins" -> listOf(
                TeleporterPair("r_tp1", 340f, 1820f, 2440f, 1820f, 0xFF22C55EL),
                TeleporterPair("r_tp2", 520f, 520f, 1980f, 580f, 0xFF38BDF8L),
                TeleporterPair("r_tp3", 1400f, 2500f, 1400f, 340f, 0xFFFFB800L)
            )
            "cyber_city" -> listOf(
                TeleporterPair("c_tp1", 340f, 1160f, 2460f, 1160f, 0xFF00E5FFL),
                TeleporterPair("c_tp2", 340f, 2440f, 1920f, 1920f, 0xFFA855F7L),
                TeleporterPair("c_tp3", 1400f, 340f, 2460f, 2460f, 0xFF22C55EL)
            )
            "lava_core" -> listOf(
                TeleporterPair("l_tp1", 360f, 2420f, 360f, 440f, 0xFFF97316L),
                TeleporterPair("l_tp2", 2440f, 2420f, 2440f, 440f, 0xFFFDE047L),
                TeleporterPair("l_tp3", 360f, 1400f, 2440f, 1400f, 0xFFEF4444L)
            )
            "frozen_citadel" -> listOf(
                TeleporterPair("i_tp1", 380f, 2360f, 2380f, 2360f, 0xFF7DD3FCL),
                TeleporterPair("i_tp2", 900f, 420f, 2120f, 420f, 0xFF38BDF8L),
                TeleporterPair("i_tp3", 380f, 1400f, 2380f, 1400f, 0xFFA855F7L)
            )
            "void_station" -> listOf(
                TeleporterPair("v_tp1", 360f, 420f, 2420f, 420f, 0xFFD946EFL),
                TeleporterPair("v_tp2", 1400f, 2440f, 1400f, 360f, 0xFF00E5FFL),
                TeleporterPair("v_tp3", 360f, 2440f, 2420f, 2440f, 0xFF22C55EL)
            )
            "shadow_abyss" -> listOf(
                TeleporterPair("s_tp1", 360f, 2460f, 2440f, 420f, 0xFFFF1744L),
                TeleporterPair("s_tp2", 2440f, 2460f, 360f, 420f, 0xFFA855F7L),
                TeleporterPair("s_tp3", 1400f, 2460f, 1400f, 340f, 0xFF00E5FFL)
            )
            "survival_arena" -> listOf(
                TeleporterPair("sv_tp1", 260f, 260f, 1740f, 1740f, 0xFF00E5FFL),
                TeleporterPair("sv_tp2", 1740f, 260f, 260f, 1740f, 0xFFFFB800L),
                TeleporterPair("sv_tp3", 240f, 1000f, 1760f, 1000f, 0xFF22C55EL)
            )
            else -> emptyList()
        }
        return base.map { it.copy(ax = it.ax * s, ay = it.ay * s, bx = it.bx * s, by = it.by * s) }
    }

    fun trapsForMap(mapId: String): List<TrapPad> {
        val s = MapExpander.scaleFactorFor(mapId)
        val base = when (mapId) {
            "ruins" -> listOf(
                TrapPad(1220f, 1080f, 96f, 96f, 3.4f, 0f, 14),
                TrapPad(1480f, 1620f, 96f, 96f, 3.4f, 1.7f, 14),
                TrapPad(1980f, 1340f, 96f, 96f, 3.0f, 0.8f, 16),
                TrapPad(740f, 1180f, 96f, 96f, 3.2f, 0.4f, 15),
                TrapPad(1640f, 680f, 96f, 96f, 3.1f, 1.9f, 16)
            )
            "cyber_city" -> listOf(
                TrapPad(1180f, 1360f, 88f, 88f, 2.8f, 0f, 18),
                TrapPad(1540f, 1360f, 88f, 88f, 2.8f, 1.4f, 18),
                TrapPad(1980f, 2000f, 92f, 92f, 3.0f, 0.7f, 20),
                TrapPad(760f, 760f, 92f, 92f, 2.9f, 1.1f, 18),
                TrapPad(2140f, 760f, 92f, 92f, 2.9f, 2.1f, 20)
            )
            "lava_core" -> listOf(
                TrapPad(1350f, 1180f, 100f, 100f, 2.6f, 0f, 22),
                TrapPad(1350f, 1520f, 100f, 100f, 2.6f, 1.3f, 22),
                TrapPad(600f, 1340f, 92f, 92f, 3.0f, 0.5f, 22),
                TrapPad(2160f, 1340f, 92f, 92f, 2.8f, 1.6f, 24),
                TrapPad(1350f, 660f, 96f, 96f, 2.7f, 0.9f, 22)
            )
            "frozen_citadel" -> listOf(
                TrapPad(1200f, 1200f, 96f, 96f, 2.8f, 0.3f, 24),
                TrapPad(1500f, 1500f, 96f, 96f, 2.8f, 1.7f, 24),
                TrapPad(760f, 1980f, 96f, 96f, 3.0f, 0.8f, 24),
                TrapPad(2060f, 1160f, 96f, 96f, 2.9f, 1.2f, 26)
            )
            "void_station" -> listOf(
                TrapPad(1140f, 1350f, 96f, 96f, 2.5f, 0f, 28),
                TrapPad(1560f, 1350f, 96f, 96f, 2.5f, 1.25f, 28),
                TrapPad(1350f, 1140f, 96f, 96f, 2.5f, 0.6f, 28),
                TrapPad(720f, 1350f, 96f, 96f, 2.7f, 1.9f, 28),
                TrapPad(2060f, 1350f, 96f, 96f, 2.7f, 0.4f, 28)
            )
            "shadow_abyss" -> listOf(
                TrapPad(1200f, 1200f, 100f, 100f, 2.4f, 0f, 34),
                TrapPad(1500f, 1200f, 100f, 100f, 2.4f, 1.2f, 34),
                TrapPad(1200f, 1500f, 100f, 100f, 2.4f, 0.6f, 34),
                TrapPad(1500f, 1500f, 100f, 100f, 2.4f, 1.8f, 34),
                TrapPad(700f, 700f, 100f, 100f, 2.8f, 0.9f, 34),
                TrapPad(2000f, 2000f, 100f, 100f, 2.8f, 1.5f, 34)
            )
            "survival_arena" -> listOf(
                TrapPad(600f, 600f, 88f, 88f, 3.0f, 0f, 20),
                TrapPad(1312f, 600f, 88f, 88f, 3.0f, 1.5f, 20),
                TrapPad(600f, 1312f, 88f, 88f, 3.0f, 1.0f, 20),
                TrapPad(1312f, 1312f, 88f, 88f, 3.0f, 2.0f, 20),
                TrapPad(956f, 360f, 88f, 88f, 3.2f, 0.6f, 20),
                TrapPad(956f, 1552f, 88f, 88f, 3.2f, 1.8f, 20)
            )
            else -> emptyList()
        }
        return base.map { it.copy(x = it.x * s, y = it.y * s) }
    }

    fun breakablesForMap(mapId: String): List<BreakableWall> {
        val s = MapExpander.scaleFactorFor(mapId)
        val (hp, coins) = when (mapId) {
            "ruins" -> 70 to 45
            "cyber_city" -> 90 to 70
            "lava_core" -> 110 to 95
            "frozen_citadel" -> 140 to 135
            "void_station" -> 180 to 190
            "shadow_abyss" -> 230 to 260
            else -> 95 to 85
        }
        val base = if (mapId == "survival_arena") {
            listOf(
                BreakableWall("${mapId}_b1", 460f, 960f, 68f, 68f, hp, coins),
                BreakableWall("${mapId}_b2", 1472f, 960f, 68f, 68f, hp, coins),
                BreakableWall("${mapId}_b3", 960f, 460f, 68f, 68f, hp, coins),
                BreakableWall("${mapId}_b4", 960f, 1472f, 68f, 68f, hp, coins),
                BreakableWall("${mapId}_b5", 420f, 420f, 68f, 68f, hp, coins * 2),
                BreakableWall("${mapId}_b6", 1500f, 420f, 68f, 68f, hp, coins * 2),
                BreakableWall("${mapId}_b7", 420f, 1500f, 68f, 68f, hp, coins * 2),
                BreakableWall("${mapId}_b8", 1500f, 1500f, 68f, 68f, hp, coins * 2)
            )
        } else {
            listOf(
                BreakableWall("${mapId}_b1", 860f, 1360f, 76f, 76f, hp, coins),
                BreakableWall("${mapId}_b2", 1860f, 1360f, 76f, 76f, hp, coins),
                BreakableWall("${mapId}_b3", 1360f, 860f, 76f, 76f, hp, coins),
                BreakableWall("${mapId}_b4", 1360f, 1860f, 76f, 76f, hp, coins),
                BreakableWall("${mapId}_b5", 460f, 1460f, 76f, 76f, hp, coins * 2),
                BreakableWall("${mapId}_b6", 2260f, 1460f, 76f, 76f, hp, coins * 2),
                BreakableWall("${mapId}_b7", 620f, 620f, 76f, 76f, hp, coins * 2),
                BreakableWall("${mapId}_b8", 2160f, 620f, 76f, 76f, hp, coins * 2),
                BreakableWall("${mapId}_b9", 620f, 2160f, 76f, 76f, hp, coins * 2),
                BreakableWall("${mapId}_b10", 2160f, 2160f, 76f, 76f, hp, coins * 2),
                BreakableWall("${mapId}_b11", 1360f, 440f, 76f, 76f, hp, coins * 2),
                BreakableWall("${mapId}_b12", 1360f, 2320f, 76f, 76f, hp, coins * 2)
            )
        }
        return base.map { it.copy(x = it.x * s, y = it.y * s) }
    }

    fun buildSurvivalArenaMap(): GameMapDef {
        val roads = listOf(
            MapRoad(160f, 880f, 1680f, 240f, 0xFF1A2232L, 0xFFFFB800L, true),
            MapRoad(880f, 160f, 240f, 1680f, 0xFF1A2232L, 0xFFFFB800L, true),
            MapRoad(640f, 640f, 720f, 720f, 0xFF131926L, 0xFF00E5FFL, false)
        )
        val decors = listOf(
            MapDecor(1000f, 1000f, 340f, 340f, DecorKind.HAZARD_PAD),
            MapDecor(260f, 260f, 140f, 140f, DecorKind.RUNE_CIRCLE),
            MapDecor(1740f, 260f, 140f, 140f, DecorKind.RUNE_CIRCLE),
            MapDecor(260f, 1740f, 140f, 140f, DecorKind.RUNE_CIRCLE),
            MapDecor(1740f, 1740f, 140f, 140f, DecorKind.RUNE_CIRCLE),
            MapDecor(720f, 720f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1280f, 720f, 26f, 26f, DecorKind.TORCH),
            MapDecor(720f, 1280f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1280f, 1280f, 26f, 26f, DecorKind.TORCH)
        )
        return GameMapDef(
            id = "survival_arena",
            name = "Арена Выживания",
            subtitle = "Бесконечные волны зомби и скелетов, боссы каждые 3 волны (×3 монет)",
            worldSize = 2000f,
            floorColor = 0xFF1B2118L,
            floorAltColor = 0xFF222A1EL,
            wallColor = 0xFF3A3E38L,
            wallTopColor = 0xFFE5A93BL,
            accentColor = 0xFFE5A93BL,
            bossType = "TITAN",
            bossName = "Вожак Орды",
            bossMaxHp = 3200,
            difficulty = 5,
            coinMultiplier = 3.0f,
            playerSpawnX = 1000f,
            playerSpawnY = 1000f,
            bossSpawnX = 1000f,
            bossSpawnY = 260f,
            roads = roads,
            decors = decors,
            walls = listOf(
                WallRect(520f, 520f, 100f, 100f, 1),
                WallRect(1380f, 520f, 100f, 100f, 1),
                WallRect(520f, 1380f, 100f, 100f, 1),
                WallRect(1380f, 1380f, 100f, 100f, 1),
                WallRect(260f, 940f, 110f, 64f, 2),
                WallRect(1630f, 940f, 110f, 64f, 2),
                WallRect(940f, 260f, 64f, 110f, 2),
                WallRect(940f, 1630f, 64f, 110f, 2)
            ),
            chestSpawns = listOf(
                ChestSpawn("sv_c1", 260f, 520f, "SILVER"),
                ChestSpawn("sv_c2", 1740f, 520f, "SILVER"),
                ChestSpawn("sv_c3", 260f, 1480f, "GOLD"),
                ChestSpawn("sv_c4", 1740f, 1480f, "GOLD")
            )
        )
    }

    fun formatCoins(value: Int): String =
        value.toString().reversed().chunked(3).joinToString(" ").reversed()

    fun formatCoins(value: Long): String =
        value.toString().reversed().chunked(3).joinToString(" ").reversed()

    fun colorFromLong(hex: Long): Color = Color(hex)
}
