package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class ItemCategory { WEAPON, ARMOR, CONSUMABLE }

enum class ItemRarity(val labelRu: String, val color: Color) {
    COMMON("Обычный", Color(0xFF94A3B8)),
    RARE("Редкий", Color(0xFF38BDF8)),
    EPIC("Эпический", Color(0xFFA855F7)),
    LEGENDARY("Легендарный", Color(0xFFFFB800))
}

data class WeaponDef(
    val id: String,
    val name: String,
    val rarity: ItemRarity,
    val damage: Int,
    val magSize: Int,
    val reloadSec: Float,
    val fireCooldownSec: Float,
    val spreadDeg: Float,
    val pellets: Int,
    val bulletSpeed: Float,
    val bulletColor: Long,
    val price: Int,
    val piercing: Boolean = false,
    val frostSlow: Boolean = false,
    val description: String
)

data class ArmorDef(
    val id: String,
    val name: String,
    val rarity: ItemRarity,
    val defense: Int,
    val bonusHp: Int,
    val shieldPoints: Int,
    val price: Int,
    val colorHex: String,
    val description: String
)

data class ConsumableDef(
    val id: String,
    val name: String,
    val rarity: ItemRarity,
    val healHp: Int,
    val healArmor: Int,
    val price: Int,
    val description: String
)

data class WallRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val kind: Int = 0 // 0=stone, 1=pillar, 2=crate, 3=liquid/lava hazard
)

data class ChestSpawn(
    val id: String,
    val x: Float,
    val y: Float,
    val tier: String // WOOD, SILVER, GOLD
)

data class GameMapDef(
    val id: String,
    val name: String,
    val subtitle: String,
    val worldSize: Float,
    val floorColor: Long,
    val floorAltColor: Long,
    val wallColor: Long,
    val wallTopColor: Long,
    val accentColor: Long,
    val bossType: String,
    val bossName: String,
    val bossMaxHp: Int,
    val difficulty: Int,
    val walls: List<WallRect>,
    val chestSpawns: List<ChestSpawn>,
    val playerSpawnX: Float,
    val playerSpawnY: Float,
    val bossSpawnX: Float,
    val bossSpawnY: Float
)

object GameCatalog {
    val skinPalette = listOf("#FDE2C8", "#F1C27D", "#E0AC69", "#C68642", "#8D5524", "#5C3A21")
    val hairPalette = listOf("#1F2937", "#4A2C18", "#92400E", "#EAB308", "#DC2626", "#06B6D4", "#A855F7", "#E2E8F0")
    val outfitPalette = listOf("#00E5FF", "#FFB800", "#22C55E", "#FF3B5C", "#A855F7", "#3B82F6", "#F97316", "#CBD5E1")
    val hairStyleNames = listOf("Короткая", "Ирокез", "Ёжик", "Удлинённая", "Кепка", "Шлем")

    val weapons = listOf(
        WeaponDef(
            id = "rusty_pistol", name = "Пистолет «Искра»", rarity = ItemRarity.COMMON,
            damage = 18, magSize = 12, reloadSec = 1.0f, fireCooldownSec = 0.26f,
            spreadDeg = 2.0f, pellets = 1, bulletSpeed = 720f, bulletColor = 0xFFFFD54FL,
            price = 0, description = "Надёжный стартовый пистолет с быстрой перезарядкой."
        ),
        WeaponDef(
            id = "smg_viper", name = "ПП «Гадюка»", rarity = ItemRarity.RARE,
            damage = 12, magSize = 28, reloadSec = 1.35f, fireCooldownSec = 0.095f,
            spreadDeg = 7.5f, pellets = 1, bulletSpeed = 760f, bulletColor = 0xFF38BDF8L,
            price = 320, description = "Высокая скорострельность для ближнего и среднего боя."
        ),
        WeaponDef(
            id = "shotgun_boom", name = "Дробовик «Гром»", rarity = ItemRarity.RARE,
            damage = 14, magSize = 6, reloadSec = 1.7f, fireCooldownSec = 0.58f,
            spreadDeg = 19.0f, pellets = 5, bulletSpeed = 660f, bulletColor = 0xFFFF8A65L,
            price = 480, description = "Залп из 5 дробин — разносит толпы врагов в упор."
        ),
        WeaponDef(
            id = "plasma_rifle", name = "Плазма-винтовка", rarity = ItemRarity.EPIC,
            damage = 34, magSize = 18, reloadSec = 1.45f, fireCooldownSec = 0.20f,
            spreadDeg = 1.5f, pellets = 1, bulletSpeed = 900f, bulletColor = 0xFF00E5FFL,
            price = 880, description = "Энергетический импульс высокой точности и урона."
        ),
        WeaponDef(
            id = "frost_cannon", name = "Крио-пушка", rarity = ItemRarity.EPIC,
            damage = 44, magSize = 10, reloadSec = 1.8f, fireCooldownSec = 0.42f,
            spreadDeg = 2.5f, pellets = 1, bulletSpeed = 820f, bulletColor = 0xFF80DEEA,
            price = 1250, frostSlow = true, description = "Замедляет врагов и босса ледяными зарядами."
        ),
        WeaponDef(
            id = "solar_railgun", name = "Рельсотрон «Заря»", rarity = ItemRarity.LEGENDARY,
            damage = 88, magSize = 6, reloadSec = 1.95f, fireCooldownSec = 0.56f,
            spreadDeg = 0f, pellets = 1, bulletSpeed = 1200f, bulletColor = 0xFFFFB800L,
            price = 2100, piercing = true, description = "Пробивает врагов насквозь лучом солнечной энергии."
        )
    )

    val armors = listOf(
        ArmorDef(
            id = "cloth_vest", name = "Тканевый жилет", rarity = ItemRarity.COMMON,
            defense = 8, bonusHp = 15, shieldPoints = 30, price = 0, colorHex = "#64748B",
            description = "Лёгкая стартовая защита для новобранцев."
        ),
        ArmorDef(
            id = "tactical_rig", name = "Тактический броник", rarity = ItemRarity.RARE,
            defense = 20, bonusHp = 45, shieldPoints = 60, price = 300, colorHex = "#38BDF8",
            description = "Усиленные кевларовые пластины и подсумки."
        ),
        ArmorDef(
            id = "exo_shell", name = "Экзо-панцирь", rarity = ItemRarity.EPIC,
            defense = 34, bonusHp = 85, shieldPoints = 100, price = 780, colorHex = "#A855F7",
            description = "Силовой каркас с энерго-полем поглощения урона."
        ),
        ArmorDef(
            id = "cyber_aegis", name = "Кибер-Эгида", rarity = ItemRarity.EPIC,
            defense = 46, bonusHp = 120, shieldPoints = 135, price = 1300, colorHex = "#00E5FF",
            description = "Адаптивная нано-броня сектора Омега."
        ),
        ArmorDef(
            id = "titan_core", name = "Броня Титана", rarity = ItemRarity.LEGENDARY,
            defense = 62, bonusHp = 180, shieldPoints = 190, price = 2300, colorHex = "#FFB800",
            description = "Легендарный экзо-костюм, созданный для охоты на боссов."
        )
    )

    val consumables = listOf(
        ConsumableDef(
            id = "medkit_s", name = "Аптечка", rarity = ItemRarity.COMMON,
            healHp = 60, healArmor = 0, price = 60,
            description = "Мгновенно восстанавливает +60 здоровья в бою."
        ),
        ConsumableDef(
            id = "shield_cell", name = "Батарея щита", rarity = ItemRarity.RARE,
            healHp = 0, healArmor = 65, price = 75,
            description = "Мгновенно восстанавливает +65 очков брони."
        )
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun armorById(id: String): ArmorDef? = armors.firstOrNull { it.id == id }
    fun consumableById(id: String): ConsumableDef? = consumables.firstOrNull { it.id == id }

    fun upgradeCost(currentTier: Int): Int = 80 + currentTier * 95

    val maps = listOf(
        GameMapDef(
            id = "ruins",
            name = "Древние Руины",
            subtitle = "Храмовый двор, факелы и Каменный Голем",
            worldSize = 1600f,
            floorColor = 0xFF1E3326L,
            floorAltColor = 0xFF253D2EL,
            wallColor = 0xFF475569L,
            wallTopColor = 0xFF64748BL,
            accentColor = 0xFF22C55EL,
            bossType = "GOLEM",
            bossName = "Каменный Голем",
            bossMaxHp = 1200,
            difficulty = 1,
            playerSpawnX = 240f,
            playerSpawnY = 1340f,
            bossSpawnX = 1180f,
            bossSpawnY = 380f,
            walls = listOf(
                WallRect(260f, 980f, 220f, 44f, 0),
                WallRect(620f, 1080f, 52f, 220f, 0),
                WallRect(460f, 620f, 96f, 96f, 1),
                WallRect(820f, 660f, 200f, 48f, 0),
                WallRect(1020f, 660f, 48f, 200f, 0),
                WallRect(220f, 340f, 180f, 48f, 2),
                WallRect(680f, 260f, 96f, 96f, 1),
                WallRect(1180f, 980f, 180f, 56f, 0),
                WallRect(1280f, 700f, 64f, 140f, 2),
                WallRect(220f, 680f, 64f, 120f, 2)
            ),
            chestSpawns = listOf(
                ChestSpawn("ruins_c1", 180f, 1140f, "WOOD"),
                ChestSpawn("ruins_c2", 520f, 880f, "WOOD"),
                ChestSpawn("ruins_c3", 200f, 200f, "SILVER"),
                ChestSpawn("ruins_c4", 880f, 780f, "SILVER"),
                ChestSpawn("ruins_c5", 1380f, 1180f, "SILVER"),
                ChestSpawn("ruins_c6", 1380f, 200f, "GOLD")
            )
        ),
        GameMapDef(
            id = "cyber_city",
            name = "Неоновый Сектор",
            subtitle = "Улицы мегаполиса и Меха-Дрон Омега",
            worldSize = 1600f,
            floorColor = 0xFF131B2EL,
            floorAltColor = 0xFF18223AL,
            wallColor = 0xFF1E3A5FL,
            wallTopColor = 0xFF00E5FFL,
            accentColor = 0xFF00E5FFL,
            bossType = "MECHA",
            bossName = "Меха-Дрон Омега",
            bossMaxHp = 1800,
            difficulty = 2,
            playerSpawnX = 220f,
            playerSpawnY = 220f,
            bossSpawnX = 1220f,
            bossSpawnY = 1220f,
            walls = listOf(
                WallRect(420f, 180f, 48f, 260f, 0),
                WallRect(180f, 540f, 240f, 48f, 2),
                WallRect(700f, 440f, 180f, 64f, 1),
                WallRect(680f, 840f, 220f, 52f, 0),
                WallRect(420f, 920f, 64f, 220f, 2),
                WallRect(1080f, 260f, 220f, 48f, 0),
                WallRect(1140f, 540f, 56f, 240f, 0),
                WallRect(780f, 1220f, 140f, 64f, 2),
                WallRect(260f, 1240f, 180f, 64f, 1),
                WallRect(1320f, 780f, 120f, 52f, 2)
            ),
            chestSpawns = listOf(
                ChestSpawn("cyber_c1", 280f, 420f, "WOOD"),
                ChestSpawn("cyber_c2", 900f, 220f, "SILVER"),
                ChestSpawn("cyber_c3", 200f, 1080f, "SILVER"),
                ChestSpawn("cyber_c4", 780f, 680f, "GOLD"),
                ChestSpawn("cyber_c5", 1360f, 300f, "SILVER"),
                ChestSpawn("cyber_c6", 1380f, 1380f, "GOLD")
            )
        ),
        GameMapDef(
            id = "lava_core",
            name = "Лавовый Реактор",
            subtitle = "Базальтовые мосты и Огненный Титан",
            worldSize = 1600f,
            floorColor = 0xFF281619L,
            floorAltColor = 0xFF331C1FL,
            wallColor = 0xFF451A1AL,
            wallTopColor = 0xFFF97316L,
            accentColor = 0xFFFF6D00L,
            bossType = "TITAN",
            bossName = "Огненный Титан",
            bossMaxHp = 2600,
            difficulty = 3,
            playerSpawnX = 800f,
            playerSpawnY = 1400f,
            bossSpawnX = 800f,
            bossSpawnY = 340f,
            walls = listOf(
                WallRect(240f, 460f, 260f, 64f, 3),
                WallRect(1100f, 460f, 260f, 64f, 3),
                WallRect(520f, 820f, 140f, 100f, 1),
                WallRect(940f, 820f, 140f, 100f, 1),
                WallRect(240f, 1040f, 240f, 64f, 3),
                WallRect(1120f, 1040f, 240f, 64f, 3),
                WallRect(720f, 600f, 160f, 48f, 0),
                WallRect(360f, 700f, 64f, 120f, 2),
                WallRect(1176f, 700f, 64f, 120f, 2),
                WallRect(680f, 1180f, 240f, 48f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("lava_c1", 200f, 1340f, "WOOD"),
                ChestSpawn("lava_c2", 1400f, 1340f, "SILVER"),
                ChestSpawn("lava_c3", 200f, 760f, "SILVER"),
                ChestSpawn("lava_c4", 1400f, 760f, "GOLD"),
                ChestSpawn("lava_c5", 220f, 220f, "GOLD"),
                ChestSpawn("lava_c6", 1380f, 220f, "GOLD")
            )
        )
    )

    fun mapById(id: String): GameMapDef = maps.firstOrNull { it.id == id } ?: maps.first()
}
