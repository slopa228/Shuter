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
    val oneShot: Boolean = false,
    val mapWipe: Boolean = false,
    val adminOnly: Boolean = false,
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
    val kind: Int = 0 // 0=wall, 1=pillar, 2=crate, 3=liquid/lava hazard
)

data class ChestSpawn(
    val id: String,
    val x: Float,
    val y: Float,
    val tier: String // WOOD, SILVER, GOLD
)

enum class DecorKind {
    TORCH,
    STREET_LAMP,
    RUNE_CIRCLE,
    FOUNTAIN,
    HELIPAD,
    GRASS_TUFT,
    CRACK,
    VENT_GRATE,
    MAGMA_VENT,
    RUBBLE,
    HAZARD_PAD,
    BRIDGE_GRATE
}

data class MapDecor(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val kind: DecorKind
)

data class MapRoad(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val color: Long,
    val borderColor: Long,
    val dashed: Boolean = false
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
    val coinMultiplier: Float = 1f,
    val walls: List<WallRect>,
    val chestSpawns: List<ChestSpawn>,
    val roads: List<MapRoad> = emptyList(),
    val decors: List<MapDecor> = emptyList(),
    val playerSpawnX: Float,
    val playerSpawnY: Float,
    val bossSpawnX: Float,
    val bossSpawnY: Float,
    val isStoryMap: Boolean = false
)

object GameCatalog {
    val skinPalette = listOf("#FDE2C8", "#F1C27D", "#E0AC69", "#C68642", "#8D5524", "#5C3A21")
    val hairPalette = listOf("#1F2937", "#4A2C18", "#92400E", "#EAB308", "#DC2626", "#06B6D4", "#A855F7", "#E2E8F0")
    val outfitPalette = listOf("#00E5FF", "#FFB800", "#22C55E", "#FF3B5C", "#A855F7", "#3B82F6", "#F97316", "#CBD5E1")
    val hairStyleNames = listOf("Короткая", "Ирокез", "Ёжик", "Удлинённая", "Кепка", "Шлем")

    val weapons = listOf(
        WeaponDef(
            id = "rusty_pistol", name = "Пистолет «Кольт»", rarity = ItemRarity.COMMON,
            damage = 18, magSize = 12, reloadSec = 1.0f, fireCooldownSec = 0.32f,
            spreadDeg = 2.0f, pellets = 1, bulletSpeed = 720f, bulletColor = 0xFFFFD54FL,
            price = 0, description = "Потёртый армейский пистолет выжившего. Надёжный и быстрый."
        ),
        WeaponDef(
            id = "hunting_rifle", name = "Винтовка «Охотник»", rarity = ItemRarity.COMMON,
            damage = 30, magSize = 6, reloadSec = 1.4f, fireCooldownSec = 0.62f,
            spreadDeg = 1.0f, pellets = 1, bulletSpeed = 960f, bulletColor = 0xFFFCD34DL,
            price = 140, description = "Простая охотничья винтовка — отличный точный урон на старте."
        ),
        WeaponDef(
            id = "smg_viper", name = "ПП «Узи»", rarity = ItemRarity.RARE,
            damage = 12, magSize = 28, reloadSec = 1.35f, fireCooldownSec = 0.08f,
            spreadDeg = 7.5f, pellets = 1, bulletSpeed = 760f, bulletColor = 0xFFFDE047L,
            price = 320, description = "Шквальный огонь от толпы зомби на ближней дистанции."
        ),
        WeaponDef(
            id = "dual_glocks", name = "Парные «Глоки»", rarity = ItemRarity.RARE,
            damage = 15, magSize = 24, reloadSec = 1.25f, fireCooldownSec = 0.14f,
            spreadDeg = 5.5f, pellets = 2, bulletSpeed = 790f, bulletColor = 0xFFE5A93BL,
            price = 420, description = "Два пистолета сразу: двойная очередь на средней дистанции."
        ),
        WeaponDef(
            id = "shotgun_boom", name = "Дробовик «Обрез»", rarity = ItemRarity.RARE,
            damage = 14, magSize = 6, reloadSec = 1.7f, fireCooldownSec = 0.75f,
            spreadDeg = 19.0f, pellets = 5, bulletSpeed = 660f, bulletColor = 0xFFFB923CL,
            price = 480, description = "Мощный залп картечи из 5 дробин — разносит нежить в клочья."
        ),
        WeaponDef(
            id = "plasma_rifle", name = "Автомат «АК-47»", rarity = ItemRarity.EPIC,
            damage = 34, magSize = 18, reloadSec = 1.45f, fireCooldownSec = 0.18f,
            spreadDeg = 1.5f, pellets = 1, bulletSpeed = 900f, bulletColor = 0xFFFBBF24L,
            price = 880, description = "Легендарный штурмовой автомат с убойной очередью."
        ),
        WeaponDef(
            id = "combat_saiga", name = "Дробовик «Сайга-12»", rarity = ItemRarity.EPIC,
            damage = 18, magSize = 10, reloadSec = 1.65f, fireCooldownSec = 0.36f,
            spreadDeg = 16.0f, pellets = 5, bulletSpeed = 740f, bulletColor = 0xFFF97316L,
            price = 980, description = "Скорострельный магазинный дробовик для зачистки коридоров."
        ),
        WeaponDef(
            id = "frost_cannon", name = "Крио-ружьё «Азот»", rarity = ItemRarity.EPIC,
            damage = 44, magSize = 10, reloadSec = 1.8f, fireCooldownSec = 0.52f,
            spreadDeg = 2.5f, pellets = 1, bulletSpeed = 820f, bulletColor = 0xFF7DD3FCL,
            price = 1250, frostSlow = true, description = "Баллон с жидким азотом: замедляет зомби и огромных боссов."
        ),
        WeaponDef(
            id = "flamethrower_mk1", name = "Огнемёт «Инферно»", rarity = ItemRarity.EPIC,
            damage = 22, magSize = 32, reloadSec = 2.0f, fireCooldownSec = 0.11f,
            spreadDeg = 14.0f, pellets = 3, bulletSpeed = 540f, bulletColor = 0xFFFF5722L,
            price = 1480, piercing = true, description = "Широкая струя пламени, прожигающая сразу всю орду зомби."
        ),
        WeaponDef(
            id = "solar_railgun", name = "Снайперка «СВД»", rarity = ItemRarity.LEGENDARY,
            damage = 88, magSize = 6, reloadSec = 1.95f, fireCooldownSec = 1.05f,
            spreadDeg = 0f, pellets = 1, bulletSpeed = 1200f, bulletColor = 0xFFE5A93BL,
            price = 2100, piercing = true, description = "Тяжёлый бронебойный выстрел, пробивающий зомби насквозь."
        ),
        WeaponDef(
            id = "vss_vintorez", name = "Винтовка «Винторез»", rarity = ItemRarity.LEGENDARY,
            damage = 52, magSize = 16, reloadSec = 1.4f, fireCooldownSec = 0.24f,
            spreadDeg = 0.6f, pellets = 1, bulletSpeed = 1120f, bulletColor = 0xFF22D3EEL,
            price = 2450, piercing = true, description = "Бесшумная спец-винтовка с пробивными патронами и высокой точностью."
        ),
        WeaponDef(
            id = "m249_saw", name = "Пулемёт «Шторм»", rarity = ItemRarity.LEGENDARY,
            damage = 32, magSize = 60, reloadSec = 2.4f, fireCooldownSec = 0.095f,
            spreadDeg = 4.5f, pellets = 1, bulletSpeed = 980f, bulletColor = 0xFFF59E0BL,
            price = 3400, description = "Армейский ручной пулемёт на 60 патронов — идеален против боссов."
        ),
        WeaponDef(
            id = "barrett_50", name = "Калибр «Барретт .50»", rarity = ItemRarity.LEGENDARY,
            damage = 175, magSize = 5, reloadSec = 2.2f, fireCooldownSec = 1.25f,
            spreadDeg = 0f, pellets = 1, bulletSpeed = 1450f, bulletColor = 0xFFFBBF24L,
            price = 4800, piercing = true, description = "Антиматериальная винтовка для обычных игроков: прошивает любую толпу."
        ),
        WeaponDef(
            id = "omega_annihilator", name = "Пулемёт «Мясорубка»", rarity = ItemRarity.LEGENDARY,
            damage = 500, magSize = 10, reloadSec = 1.1f, fireCooldownSec = 0.90f,
            spreadDeg = 0f, pellets = 1, bulletSpeed = 1600f, bulletColor = 0xFFDC2626L,
            price = 1_000_000, piercing = true, oneShot = true,
            description = "Тяжёлый многоствольный пулемёт. Уничтожает любого зомби и босса с одного выстрела."
        ),
        WeaponDef(
            id = "admin_reaper", name = "Гранатомёт «Судный День» [АДМИН]", rarity = ItemRarity.LEGENDARY,
            damage = 500, magSize = 20, reloadSec = 0.6f, fireCooldownSec = 0.15f,
            spreadDeg = 0f, pellets = 1, bulletSpeed = 1800f, bulletColor = 0xFFD946EFL,
            price = 0, piercing = true, oneShot = true, mapWipe = true, adminOnly = true,
            description = "Эксклюзивное оружие администратора: каждый выстрел зачищает всю карту."
        )
    )

    val armors = listOf(
        ArmorDef(
            id = "cloth_vest", name = "Кожанка выжившего", rarity = ItemRarity.COMMON,
            defense = 8, bonusHp = 15, shieldPoints = 30, price = 0, colorHex = "#6B7280",
            description = "Потрёпанная плотная куртка — базовая защита от укусов."
        ),
        ArmorDef(
            id = "scout_jacket", name = "Куртка разведчика", rarity = ItemRarity.COMMON,
            defense = 14, bonusHp = 28, shieldPoints = 42, price = 120, colorHex = "#64748B",
            description = "Лёгкая тактическая ветровка с усиленными накладками."
        ),
        ArmorDef(
            id = "tactical_rig", name = "Бронежилет полиции", rarity = ItemRarity.RARE,
            defense = 20, bonusHp = 45, shieldPoints = 60, price = 300, colorHex = "#3B82F6",
            description = "Кевларовые пластины и подсумки для патронов."
        ),
        ArmorDef(
            id = "biker_vest", name = "Байкерская броня", rarity = ItemRarity.RARE,
            defense = 26, bonusHp = 62, shieldPoints = 78, price = 480, colorHex = "#78350F",
            description = "Плотная кожа с металлическими щитками на плечах."
        ),
        ArmorDef(
            id = "stalker_suit", name = "Костюм «Сталкер»", rarity = ItemRarity.RARE,
            defense = 30, bonusHp = 74, shieldPoints = 88, price = 620, colorHex = "#4D7C0F",
            description = "Защитный комбинезон для вылазок в заражённые зоны."
        ),
        ArmorDef(
            id = "exo_shell", name = "Костюм спецназа", rarity = ItemRarity.EPIC,
            defense = 34, bonusHp = 85, shieldPoints = 100, price = 780, colorHex = "#57534E",
            description = "Усиленная тяжёлая броня для рейдов в заражённый сектор."
        ),
        ArmorDef(
            id = "riot_armor", name = "Броня «ОМОН»", rarity = ItemRarity.EPIC,
            defense = 40, bonusHp = 102, shieldPoints = 120, price = 1050, colorHex = "#1E3A8A",
            description = "Штурмовой комплект со стальными пластинами против картечи."
        ),
        ArmorDef(
            id = "cyber_aegis", name = "Комплект химзащиты", rarity = ItemRarity.EPIC,
            defense = 46, bonusHp = 120, shieldPoints = 135, price = 1300, colorHex = "#65A30D",
            description = "Герметичный бронекостюм с защитой от пуль скелетов."
        ),
        ArmorDef(
            id = "titan_core", name = "Экзоскелет «Гризли»", rarity = ItemRarity.LEGENDARY,
            defense = 62, bonusHp = 180, shieldPoints = 190, price = 2300, colorHex = "#E5A93B",
            description = "Легендарная армейская броня для охоты на мутантов-боссов."
        ),
        ArmorDef(
            id = "juggernaut_mk1", name = "Броня «Джаггернаут»", rarity = ItemRarity.LEGENDARY,
            defense = 78, bonusHp = 235, shieldPoints = 240, price = 3200, colorHex = "#991B1B",
            description = "Тяжёлый штурмовой панцирь сапёра — держит удар орды."
        ),
        ArmorDef(
            id = "bunker_titan", name = "Комплект «Бункер-X»", rarity = ItemRarity.LEGENDARY,
            defense = 98, bonusHp = 310, shieldPoints = 300, price = 4500, colorHex = "#0F766E",
            description = "Секретная разработка из бункера с композитной бронёй."
        ),
        ArmorDef(
            id = "valkyrie_exo", name = "Экзоброня «Авангард»", rarity = ItemRarity.LEGENDARY,
            defense = 122, bonusHp = 400, shieldPoints = 380, price = 6500, colorHex = "#B45309",
            description = "Вершина защиты для обычных игроков: +400 HP и титановый панцирь."
        )
    )

    val consumables = listOf(
        ConsumableDef(
            id = "medkit_s", name = "Аптечка и бинты", rarity = ItemRarity.COMMON,
            healHp = 60, healArmor = 0, price = 60,
            description = "Перевязка ранений: мгновенно +60 здоровья в бою."
        ),
        ConsumableDef(
            id = "shield_cell", name = "Бронепластина", rarity = ItemRarity.RARE,
            healHp = 0, healArmor = 65, price = 75,
            description = "Стальная вставка в жилет: мгновенно +65 брони."
        )
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun armorById(id: String): ArmorDef? = armors.firstOrNull { it.id == id }
    fun consumableById(id: String): ConsumableDef? = consumables.firstOrNull { it.id == id }

    fun upgradeCost(currentTier: Int): Int = 80 + currentTier * 95

    val maps = listOf(
        buildRuinsMap(),
        buildCyberCityMap(),
        buildLavaCoreMap(),
        ExtraMaps.buildFrozenCitadelMap(),
        ExtraMaps.buildVoidStationMap(),
        ExtraMaps.buildShadowAbyssMap(),
        ExtraCatalog.buildSurvivalArenaMap()
    )

    val storyMaps = listOf(
        StoryMaps.buildStoryOutpostMap(),
        StoryMaps.buildStoryMetroMap(),
        StoryMaps.buildStoryReactorMap(),
        StoryMaps.buildStoryCitadelMap()
    )

    val allMaps: List<GameMapDef> get() = maps + storyMaps

    fun mapById(id: String): GameMapDef =
        allMaps.firstOrNull { it.id == id } ?: maps.first()

    // --- 1. ДРЕВНИЕ РУИНЫ (2800x2800) ---
    private fun buildRuinsMap(): GameMapDef {
        val roads = listOf(
            // Grand stone crossways connecting SW spawn, central fountain, SE camp, NW garden & NE boss temple
            MapRoad(280f, 1310f, 2240f, 180f, 0xFF3A493FL, 0xFF536658L, false),
            MapRoad(1310f, 280f, 180f, 2240f, 0xFF3A493FL, 0xFF536658L, false),
            // Diagonal connector path from spawn courtyard to central plaza
            MapRoad(260f, 2120f, 1220f, 140f, 0xFF36453BL, 0xFF4F6254L, false),
            MapRoad(2120f, 280f, 160f, 1200f, 0xFF3A483FL, 0xFF5A6D5EL, false),
            // Boss sanctuary stone floor
            MapRoad(1780f, 180f, 840f, 820f, 0xFF2E3B33L, 0xFF6B806FL, false),
            // Spawn temple courtyard
            MapRoad(160f, 2100f, 520f, 520f, 0xFF2E3B33L, 0xFF5B705FL, false)
        )
        val decors = listOf(
            // Central plaza fountain & runes
            MapDecor(1400f, 1400f, 240f, 240f, DecorKind.FOUNTAIN),
            MapDecor(2200f, 580f, 420f, 420f, DecorKind.RUNE_CIRCLE),
            MapDecor(420f, 2360f, 220f, 220f, DecorKind.RUNE_CIRCLE),
            // Torches lining roads & temple entrance
            MapDecor(200f, 2060f, 28f, 28f, DecorKind.TORCH),
            MapDecor(640f, 2060f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1240f, 1240f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1560f, 1240f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1240f, 1560f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1560f, 1560f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1860f, 260f, 28f, 28f, DecorKind.TORCH),
            MapDecor(2540f, 260f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1860f, 920f, 28f, 28f, DecorKind.TORCH),
            MapDecor(2540f, 920f, 28f, 28f, DecorKind.TORCH),
            MapDecor(520f, 1280f, 28f, 28f, DecorKind.TORCH),
            MapDecor(2280f, 1280f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1280f, 520f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1280f, 2280f, 28f, 28f, DecorKind.TORCH),
            // Overgrown grass tufts & rubble
            MapDecor(360f, 440f, 54f, 54f, DecorKind.GRASS_TUFT),
            MapDecor(720f, 820f, 64f, 64f, DecorKind.GRASS_TUFT),
            MapDecor(920f, 360f, 48f, 48f, DecorKind.RUBBLE),
            MapDecor(520f, 1780f, 60f, 60f, DecorKind.GRASS_TUFT),
            MapDecor(980f, 1940f, 52f, 52f, DecorKind.RUBBLE),
            MapDecor(1760f, 1760f, 62f, 62f, DecorKind.GRASS_TUFT),
            MapDecor(2340f, 1840f, 58f, 58f, DecorKind.RUBBLE),
            MapDecor(2020f, 2380f, 68f, 68f, DecorKind.GRASS_TUFT),
            MapDecor(840f, 2460f, 56f, 56f, DecorKind.GRASS_TUFT),
            MapDecor(1660f, 640f, 50f, 50f, DecorKind.RUBBLE),
            MapDecor(2460f, 1220f, 54f, 54f, DecorKind.GRASS_TUFT),
            MapDecor(240f, 1020f, 60f, 60f, DecorKind.CRACK),
            MapDecor(1900f, 1460f, 66f, 66f, DecorKind.CRACK),
            MapDecor(1060f, 1020f, 62f, 62f, DecorKind.CRACK),
            MapDecor(1420f, 2120f, 58f, 58f, DecorKind.CRACK),
            MapDecor(680f, 1580f, 46f, 46f, DecorKind.RUBBLE)
        )
        return GameMapDef(
            id = "ruins",
            name = "Заражённый Город",
            subtitle = "Разрушенные дома, дворы и Зомби-Мясник",
            worldSize = 2800f,
            floorColor = 0xFF1E2918L,
            floorAltColor = 0xFF24301EL,
            wallColor = 0xFF3A3D39L,
            wallTopColor = 0xFF5A5E58L,
            accentColor = 0xFF65A30DL,
            bossType = "GOLEM",
            bossName = "Зомби-Мясник",
            bossMaxHp = 1400,
            difficulty = 1,
            playerSpawnX = 420f,
            playerSpawnY = 2360f,
            bossSpawnX = 2200f,
            bossSpawnY = 580f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // SW Entry courtyard walls with wide gates
                WallRect(140f, 1980f, 240f, 52f, 0),
                WallRect(620f, 1980f, 180f, 52f, 0),
                WallRect(740f, 2240f, 56f, 280f, 0),
                // West ruined colonnade
                WallRect(260f, 1600f, 92f, 92f, 1),
                WallRect(520f, 1600f, 92f, 92f, 1),
                WallRect(260f, 1020f, 220f, 52f, 0),
                WallRect(220f, 680f, 68f, 180f, 2),
                // NW overgrown sanctuary
                WallRect(520f, 360f, 96f, 96f, 1),
                WallRect(880f, 360f, 96f, 96f, 1),
                WallRect(520f, 700f, 260f, 52f, 0),
                WallRect(1020f, 580f, 56f, 240f, 0),
                WallRect(260f, 260f, 140f, 64f, 2),
                // Central plaza corner pillars (open around the fountain)
                WallRect(1060f, 1060f, 96f, 96f, 1),
                WallRect(1644f, 1060f, 96f, 96f, 1),
                WallRect(1060f, 1644f, 96f, 96f, 1),
                WallRect(1644f, 1644f, 96f, 96f, 1),
                // South treasury & ruins
                WallRect(1080f, 2220f, 220f, 52f, 0),
                WallRect(1620f, 2120f, 56f, 260f, 0),
                WallRect(1900f, 2100f, 260f, 52f, 0),
                WallRect(2300f, 2260f, 120f, 72f, 2),
                WallRect(1840f, 2420f, 120f, 64f, 2),
                // East supply outpost
                WallRect(2040f, 1660f, 220f, 52f, 0),
                WallRect(2460f, 1520f, 72f, 180f, 2),
                WallRect(2020f, 1140f, 180f, 52f, 0),
                // NE Boss Temple frame (wide open arena!)
                WallRect(1740f, 160f, 56f, 260f, 0),
                WallRect(1740f, 680f, 56f, 260f, 0),
                WallRect(1740f, 960f, 240f, 56f, 0),
                WallRect(2340f, 960f, 280f, 56f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("ruins_c1", 260f, 2140f, "WOOD"),
                ChestSpawn("ruins_c2", 900f, 1860f, "WOOD"),
                ChestSpawn("ruins_c3", 360f, 1180f, "WOOD"),
                ChestSpawn("ruins_c4", 360f, 440f, "SILVER"),
                ChestSpawn("ruins_c5", 820f, 560f, "SILVER"),
                ChestSpawn("ruins_c6", 1400f, 880f, "SILVER"),
                ChestSpawn("ruins_c7", 1180f, 2400f, "SILVER"),
                ChestSpawn("ruins_c8", 2160f, 2460f, "GOLD"),
                ChestSpawn("ruins_c9", 2560f, 1820f, "SILVER"),
                ChestSpawn("ruins_c10", 2580f, 1180f, "SILVER"),
                ChestSpawn("ruins_c11", 1900f, 260f, "GOLD"),
                ChestSpawn("ruins_c12", 2560f, 260f, "GOLD")
            )
        )
    }

    // --- 2. НЕОНОВЫЙ СЕКТОР (2800x2800) ---
    private fun buildCyberCityMap(): GameMapDef {
        val roads = listOf(
            // Wide neon boulevards crossing the city
            MapRoad(180f, 1280f, 2440f, 240f, 0xFF0E1525L, 0xFF00E5FFL, true),
            MapRoad(1280f, 180f, 240f, 2440f, 0xFF0E1525L, 0xFF00E5FFL, true),
            // Secondary access avenues
            MapRoad(240f, 560f, 1080f, 120f, 0xFF10192CL, 0xFF38BDF8L, false),
            MapRoad(1520f, 2120f, 1060f, 120f, 0xFF10192CL, 0xFFA855F7L, false),
            // NW Landing pad courtyard
            MapRoad(160f, 160f, 560f, 560f, 0xFF162138L, 0xFF00E5FFL, false),
            // SE Omega Boss Arena
            MapRoad(1800f, 1800f, 840f, 840f, 0xFF14182CL, 0xFFFF3B5CL, false)
        )
        val decors = listOf(
            MapDecor(420f, 420f, 260f, 260f, DecorKind.HELIPAD),
            MapDecor(1400f, 1400f, 260f, 260f, DecorKind.RUNE_CIRCLE),
            MapDecor(2220f, 2220f, 420f, 420f, DecorKind.HAZARD_PAD),
            // Street lamps along boulevards
            MapDecor(760f, 1230f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1140f, 1230f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1660f, 1230f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2120f, 1230f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(760f, 1560f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1660f, 1560f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1230f, 760f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1560f, 760f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1230f, 1940f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1560f, 1940f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1860f, 1860f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2560f, 1860f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1860f, 2560f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2560f, 2560f, 26f, 26f, DecorKind.STREET_LAMP),
            // Industrial vent grates & floor tech
            MapDecor(920f, 360f, 90f, 90f, DecorKind.VENT_GRATE),
            MapDecor(2120f, 440f, 100f, 100f, DecorKind.VENT_GRATE),
            MapDecor(2340f, 880f, 90f, 90f, DecorKind.VENT_GRATE),
            MapDecor(420f, 1880f, 110f, 110f, DecorKind.VENT_GRATE),
            MapDecor(820f, 2320f, 96f, 96f, DecorKind.VENT_GRATE),
            MapDecor(1720f, 820f, 84f, 84f, DecorKind.VENT_GRATE),
            MapDecor(360f, 980f, 64f, 64f, DecorKind.CRACK),
            MapDecor(1980f, 1580f, 68f, 68f, DecorKind.CRACK),
            MapDecor(980f, 1800f, 60f, 60f, DecorKind.CRACK)
        )
        return GameMapDef(
            id = "cyber_city",
            name = "Промзона",
            subtitle = "Заброшенные цеха, склады и Чумной Громила",
            worldSize = 2800f,
            floorColor = 0xFF191D1AL,
            floorAltColor = 0xFF202521L,
            wallColor = 0xFF343A35L,
            wallTopColor = 0xFF687069L,
            accentColor = 0xFF84CC16L,
            bossType = "MECHA",
            bossName = "Чумной Громила",
            bossMaxHp = 2000,
            difficulty = 2,
            coinMultiplier = 1.4f,
            playerSpawnX = 420f,
            playerSpawnY = 420f,
            bossSpawnX = 2220f,
            bossSpawnY = 2220f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // NW Security checkpoints
                WallRect(740f, 180f, 52f, 260f, 0),
                WallRect(180f, 760f, 260f, 52f, 2),
                WallRect(680f, 780f, 200f, 72f, 1),
                WallRect(360f, 1000f, 180f, 56f, 0),
                // NE Server Farm District
                WallRect(1740f, 260f, 120f, 280f, 1),
                WallRect(2060f, 260f, 120f, 280f, 1),
                WallRect(2380f, 260f, 120f, 280f, 1),
                WallRect(1820f, 820f, 300f, 56f, 0),
                WallRect(2340f, 780f, 180f, 72f, 2),
                WallRect(1760f, 1020f, 64f, 180f, 2),
                // Central Intersection Cover Barriers
                WallRect(1040f, 1040f, 120f, 52f, 0),
                WallRect(1640f, 1040f, 120f, 52f, 0),
                WallRect(1040f, 1708f, 120f, 52f, 0),
                WallRect(1640f, 1708f, 120f, 52f, 0),
                // SW Cargo Container Yard
                WallRect(240f, 1680f, 240f, 76f, 2),
                WallRect(680f, 1680f, 240f, 76f, 2),
                WallRect(240f, 2020f, 240f, 76f, 2),
                WallRect(640f, 2040f, 76f, 260f, 1),
                WallRect(260f, 2380f, 260f, 64f, 0),
                WallRect(960f, 2240f, 160f, 64f, 2),
                // SE Boss Arena Bulkheads (wide tactical entrances)
                WallRect(1740f, 1740f, 280f, 56f, 0),
                WallRect(1740f, 1740f, 56f, 260f, 0),
                WallRect(2320f, 1740f, 300f, 56f, 0),
                WallRect(1740f, 2320f, 56f, 280f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("cyber_c1", 600f, 260f, "WOOD"),
                ChestSpawn("cyber_c2", 260f, 940f, "WOOD"),
                ChestSpawn("cyber_c3", 980f, 440f, "SILVER"),
                ChestSpawn("cyber_c4", 1960f, 380f, "SILVER"),
                ChestSpawn("cyber_c5", 2280f, 380f, "GOLD"),
                ChestSpawn("cyber_c6", 2560f, 680f, "SILVER"),
                ChestSpawn("cyber_c7", 1400f, 1140f, "SILVER"),
                ChestSpawn("cyber_c8", 480f, 1860f, "WOOD"),
                ChestSpawn("cyber_c9", 360f, 2560f, "SILVER"),
                ChestSpawn("cyber_c10", 1040f, 2500f, "GOLD"),
                ChestSpawn("cyber_c11", 2560f, 1920f, "GOLD"),
                ChestSpawn("cyber_c12", 1920f, 2560f, "GOLD")
            )
        )
    }

    // --- 3. ЛАВОВЫЙ РЕАКТОР (2800x2800) ---
    private fun buildLavaCoreMap(): GameMapDef {
        val roads = listOf(
            // Reinforced basalt central highway leading from South spawn to North Titan Caldera
            MapRoad(1240f, 240f, 320f, 2360f, 0xFF2D1E22L, 0xFFF97316L, false),
            // West & East bridge walkways crossing magma channels
            MapRoad(240f, 1280f, 2320f, 220f, 0xFF2D1E22L, 0xFFEA580CL, false),
            MapRoad(540f, 660f, 220f, 1540f, 0xFF2D1E22L, 0xFF9A3412L, false),
            MapRoad(2040f, 660f, 220f, 1540f, 0xFF2D1E22L, 0xFF9A3412L, false),
            // North Boss Caldera Arena
            MapRoad(920f, 160f, 960f, 760f, 0xFF241316L, 0xFFFF6D00L, false)
        )
        val decors = listOf(
            // Boss arena fire sigil & reactor cooling ring
            MapDecor(1400f, 520f, 440f, 440f, DecorKind.HAZARD_PAD),
            MapDecor(1400f, 1400f, 260f, 260f, DecorKind.RUNE_CIRCLE),
            // Steel grates on bridges over lava
            MapDecor(560f, 780f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(2060f, 780f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(560f, 1820f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(2060f, 1820f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(1290f, 1820f, 220f, 160f, DecorKind.BRIDGE_GRATE),
            // Flickering fire braziers
            MapDecor(1200f, 2260f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1600f, 2260f, 28f, 28f, DecorKind.TORCH),
            MapDecor(980f, 240f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1820f, 240f, 28f, 28f, DecorKind.TORCH),
            MapDecor(980f, 840f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1820f, 840f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1180f, 1220f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1620f, 1220f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1180f, 1580f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1620f, 1580f, 28f, 28f, DecorKind.TORCH),
            // Bubbling magma vents
            MapDecor(340f, 440f, 72f, 72f, DecorKind.MAGMA_VENT),
            MapDecor(2420f, 440f, 72f, 72f, DecorKind.MAGMA_VENT),
            MapDecor(340f, 2380f, 72f, 72f, DecorKind.MAGMA_VENT),
            MapDecor(2420f, 2380f, 72f, 72f, DecorKind.MAGMA_VENT),
            MapDecor(960f, 1560f, 64f, 64f, DecorKind.MAGMA_VENT),
            MapDecor(1840f, 1560f, 64f, 64f, DecorKind.MAGMA_VENT),
            MapDecor(980f, 1140f, 64f, 64f, DecorKind.CRACK),
            MapDecor(1760f, 1140f, 64f, 64f, DecorKind.CRACK),
            MapDecor(380f, 1560f, 68f, 68f, DecorKind.RUBBLE),
            MapDecor(2420f, 1560f, 68f, 68f, DecorKind.RUBBLE)
        )
        return GameMapDef(
            id = "lava_core",
            name = "Пепельный Сектор",
            subtitle = "Выжженные мосты, пожары и Огненный Мутант",
            worldSize = 2800f,
            floorColor = 0xFF221714L,
            floorAltColor = 0xFF2B1E1AL,
            wallColor = 0xFF3E2620L,
            wallTopColor = 0xFFD97706L,
            accentColor = 0xFFEA580CL,
            bossType = "TITAN",
            bossName = "Огненный Мутант",
            bossMaxHp = 2800,
            difficulty = 3,
            coinMultiplier = 1.9f,
            playerSpawnX = 1400f,
            playerSpawnY = 2480f,
            bossSpawnX = 1400f,
            bossSpawnY = 520f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // Flanking upper lava channels (bridges leave wide safe gaps at x=540..760 & x=2040..2260!)
                WallRect(160f, 820f, 340f, 86f, 3),
                WallRect(800f, 820f, 280f, 86f, 3),
                WallRect(1720f, 820f, 280f, 86f, 3),
                WallRect(2300f, 820f, 340f, 86f, 3),
                // Flanking lower lava channels
                WallRect(160f, 1860f, 340f, 86f, 3),
                WallRect(800f, 1860f, 400f, 86f, 3),
                WallRect(1600f, 1860f, 400f, 86f, 3),
                WallRect(2300f, 1860f, 340f, 86f, 3),
                // Central obsidian smelter pillars
                WallRect(920f, 1140f, 140f, 110f, 1),
                WallRect(1740f, 1140f, 140f, 110f, 1),
                WallRect(920f, 1520f, 140f, 110f, 1),
                WallRect(1740f, 1520f, 140f, 110f, 1),
                // Tactical supply crates & basalt barriers
                WallRect(260f, 1080f, 160f, 64f, 2),
                WallRect(2380f, 1080f, 160f, 64f, 2),
                WallRect(260f, 1640f, 160f, 64f, 2),
                WallRect(2380f, 1640f, 160f, 64f, 2),
                WallRect(1100f, 2120f, 120f, 60f, 0),
                WallRect(1580f, 2120f, 120f, 60f, 0),
                WallRect(720f, 2320f, 180f, 56f, 0),
                WallRect(1900f, 2320f, 180f, 56f, 0),
                // Boss Caldera framing walls
                WallRect(860f, 160f, 56f, 360f, 0),
                WallRect(1884f, 160f, 56f, 360f, 0),
                WallRect(1260f, 940f, 280f, 44f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("lava_c1", 980f, 2500f, "WOOD"),
                ChestSpawn("lava_c2", 1820f, 2500f, "WOOD"),
                ChestSpawn("lava_c3", 300f, 2240f, "SILVER"),
                ChestSpawn("lava_c4", 2500f, 2240f, "SILVER"),
                ChestSpawn("lava_c5", 300f, 1380f, "SILVER"),
                ChestSpawn("lava_c6", 2500f, 1380f, "GOLD"),
                ChestSpawn("lava_c7", 1400f, 1680f, "SILVER"),
                ChestSpawn("lava_c8", 300f, 520f, "GOLD"),
                ChestSpawn("lava_c9", 2500f, 520f, "GOLD"),
                ChestSpawn("lava_c10", 660f, 360f, "SILVER"),
                ChestSpawn("lava_c11", 2140f, 360f, "SILVER"),
                ChestSpawn("lava_c12", 1400f, 240f, "GOLD")
            )
        )
    }
}
