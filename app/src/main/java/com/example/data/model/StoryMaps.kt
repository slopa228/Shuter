package com.example.data.model

/**
 * Four dedicated campaign arenas exclusive to Story Mode (Сюжет).
 * Kept separate from GameCatalog.maps so the regular multiplayer map list stays clean.
 */
object StoryMaps {

    // --- СЮЖЕТ 1: РАССВЕТНАЯ ЗАСТАВА (2200x2200) ---
    fun buildStoryOutpostMap(): GameMapDef {
        val roads = listOf(
            MapRoad(200f, 1020f, 1800f, 160f, 0xFF423A30L, 0xFF786853L, false),
            MapRoad(1020f, 200f, 160f, 1800f, 0xFF423A30L, 0xFF786853L, false),
            // Campfire spawn courtyard (SW)
            MapRoad(160f, 1520f, 520f, 520f, 0xFF3A3128L, 0xFF8C7355L, false),
            // Outpost boss clearing (NE)
            MapRoad(1480f, 160f, 560f, 560f, 0xFF332D26L, 0xFFA16207L, false)
        )
        val decors = listOf(
            MapDecor(420f, 1780f, 180f, 180f, DecorKind.RUNE_CIRCLE),
            MapDecor(1760f, 440f, 340f, 340f, DecorKind.RUNE_CIRCLE),
            MapDecor(1100f, 1100f, 220f, 220f, DecorKind.FOUNTAIN),
            MapDecor(260f, 1620f, 26f, 26f, DecorKind.TORCH),
            MapDecor(580f, 1620f, 26f, 26f, DecorKind.TORCH),
            MapDecor(260f, 1940f, 26f, 26f, DecorKind.TORCH),
            MapDecor(580f, 1940f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1520f, 220f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1980f, 220f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1520f, 660f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1980f, 660f, 26f, 26f, DecorKind.TORCH),
            MapDecor(360f, 460f, 54f, 54f, DecorKind.GRASS_TUFT),
            MapDecor(720f, 680f, 48f, 48f, DecorKind.GRASS_TUFT),
            MapDecor(1560f, 1520f, 54f, 54f, DecorKind.GRASS_TUFT),
            MapDecor(1840f, 1640f, 52f, 52f, DecorKind.GRASS_TUFT),
            MapDecor(820f, 1460f, 62f, 62f, DecorKind.RUBBLE),
            MapDecor(1380f, 780f, 58f, 58f, DecorKind.RUBBLE),
            MapDecor(560f, 920f, 50f, 50f, DecorKind.CRACK),
            MapDecor(1640f, 1240f, 54f, 54f, DecorKind.CRACK)
        )
        return GameMapDef(
            id = "story_outpost",
            name = "Рассветная Застава",
            subtitle = "Сюжет • Глава 1 • Руины лагеря выживших",
            worldSize = 2200f,
            floorColor = 0xFF263026L,
            floorAltColor = 0xFF2E3B2EL,
            wallColor = 0xFF4A4035L,
            wallTopColor = 0xFF7D6B55L,
            accentColor = 0xFFF59E0BL,
            bossType = "GOLEM",
            bossName = "Вожак Мертвецов",
            bossMaxHp = 1100,
            difficulty = 1,
            coinMultiplier = 1.1f,
            isStoryMap = true,
            playerSpawnX = 420f,
            playerSpawnY = 1780f,
            bossSpawnX = 1760f,
            bossSpawnY = 440f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // Watchtower ruins around spawn
                WallRect(160f, 1440f, 200f, 52f, 0),
                WallRect(680f, 1600f, 52f, 220f, 0),
                // Central courtyard cover pillars
                WallRect(820f, 820f, 90f, 90f, 1),
                WallRect(1290f, 820f, 90f, 90f, 1),
                WallRect(820f, 1290f, 90f, 90f, 1),
                WallRect(1290f, 1290f, 90f, 90f, 1),
                // NW camp barricades
                WallRect(260f, 340f, 240f, 56f, 2),
                WallRect(340f, 640f, 60f, 200f, 0),
                WallRect(640f, 300f, 56f, 220f, 0),
                // SE supply lane cover
                WallRect(1480f, 1360f, 240f, 56f, 2),
                WallRect(1840f, 1440f, 60f, 240f, 0),
                WallRect(1420f, 1780f, 240f, 56f, 0),
                // NE boss gate walls
                WallRect(1420f, 160f, 52f, 180f, 0),
                WallRect(1420f, 540f, 52f, 180f, 0),
                WallRect(1420f, 720f, 220f, 52f, 0),
                WallRect(1840f, 720f, 200f, 52f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("so_c1", 260f, 1320f, "WOOD"),
                ChestSpawn("so_c2", 360f, 500f, "WOOD"),
                ChestSpawn("so_c3", 1100f, 660f, "SILVER"),
                ChestSpawn("so_c4", 1100f, 1540f, "SILVER"),
                ChestSpawn("so_c5", 1640f, 1620f, "SILVER"),
                ChestSpawn("so_c6", 1920f, 1260f, "WOOD"),
                ChestSpawn("so_c7", 1940f, 280f, "GOLD"),
                ChestSpawn("so_c8", 1560f, 280f, "SILVER")
            )
        )
    }

    // --- СЮЖЕТ 2: МЁРТВЫЙ ТОННЕЛЬ (2400x2400) ---
    fun buildStoryMetroMap(): GameMapDef {
        val roads = listOf(
            // Twin subway tracks running horizontally
            MapRoad(160f, 520f, 2080f, 260f, 0xFF1A2433L, 0xFF06B6D4L, true),
            MapRoad(160f, 1620f, 2080f, 260f, 0xFF1A2433L, 0xFF06B6D4L, true),
            // Central transfer concourse
            MapRoad(1020f, 160f, 360f, 2080f, 0xFF1E293BL, 0xFF38BDF8L, false),
            // Spawn platform & Boss terminal
            MapRoad(160f, 1560f, 500f, 500f, 0xFF16202EL, 0xFF22D3EEL, false),
            MapRoad(1700f, 180f, 560f, 560f, 0xFF16202EL, 0xFF38BDF8L, false)
        )
        val decors = listOf(
            MapDecor(1200f, 1200f, 220f, 220f, DecorKind.HELIPAD),
            MapDecor(1980f, 460f, 340f, 340f, DecorKind.RUNE_CIRCLE),
            MapDecor(420f, 1800f, 180f, 180f, DecorKind.HAZARD_PAD),
            MapDecor(240f, 650f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(820f, 650f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1580f, 650f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2120f, 650f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(240f, 1750f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(820f, 1750f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1580f, 1750f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2120f, 1750f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1100f, 920f, 70f, 70f, DecorKind.VENT_GRATE),
            MapDecor(1300f, 1480f, 70f, 70f, DecorKind.VENT_GRATE),
            MapDecor(640f, 1180f, 64f, 64f, DecorKind.BRIDGE_GRATE),
            MapDecor(1760f, 1180f, 64f, 64f, DecorKind.BRIDGE_GRATE),
            MapDecor(460f, 1080f, 58f, 58f, DecorKind.CRACK),
            MapDecor(1920f, 1340f, 58f, 58f, DecorKind.RUBBLE)
        )
        return GameMapDef(
            id = "story_metro",
            name = "Мёртвый Тоннель",
            subtitle = "Сюжет • Глава 2 • Заброшенное метро и бункер",
            worldSize = 2400f,
            floorColor = 0xFF141B24L,
            floorAltColor = 0xFF1A2330L,
            wallColor = 0xFF334155L,
            wallTopColor = 0xFF64748BL,
            accentColor = 0xFF00E5FFL,
            bossType = "MECHA",
            bossName = "Дрон-Цензор",
            bossMaxHp = 1850,
            difficulty = 2,
            coinMultiplier = 1.4f,
            isStoryMap = true,
            playerSpawnX = 410f,
            playerSpawnY = 1810f,
            bossSpawnX = 1980f,
            bossSpawnY = 460f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // Subway platform dividers
                WallRect(260f, 920f, 440f, 64f, 0),
                WallRect(1700f, 920f, 440f, 64f, 0),
                WallRect(260f, 1410f, 440f, 64f, 0),
                WallRect(1700f, 1410f, 440f, 64f, 0),
                // Train car cover blocks along tracks
                WallRect(520f, 580f, 220f, 80f, 2),
                WallRect(1560f, 1690f, 220f, 80f, 2),
                // Central hall security columns
                WallRect(960f, 960f, 80f, 80f, 1),
                WallRect(1360f, 960f, 80f, 80f, 1),
                WallRect(960f, 1360f, 80f, 80f, 1),
                WallRect(1360f, 1360f, 80f, 80f, 1),
                // NW control room
                WallRect(280f, 260f, 220f, 60f, 0),
                WallRect(720f, 240f, 60f, 180f, 0),
                // SE storage crates
                WallRect(1980f, 1780f, 100f, 160f, 2),
                WallRect(1600f, 2040f, 240f, 60f, 0),
                // Boss bay blast gates
                WallRect(1640f, 160f, 56f, 200f, 0),
                WallRect(1640f, 520f, 56f, 220f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("sm_c1", 340f, 1200f, "SILVER"),
                ChestSpawn("sm_c2", 420f, 400f, "SILVER"),
                ChestSpawn("sm_c3", 860f, 340f, "SILVER"),
                ChestSpawn("sm_c4", 1200f, 760f, "SILVER"),
                ChestSpawn("sm_c5", 1200f, 1640f, "SILVER"),
                ChestSpawn("sm_c6", 1900f, 1180f, "GOLD"),
                ChestSpawn("sm_c7", 2140f, 1980f, "GOLD"),
                ChestSpawn("sm_c8", 1740f, 2180f, "SILVER"),
                ChestSpawn("sm_c9", 2140f, 260f, "GOLD"),
                ChestSpawn("sm_c10", 1780f, 260f, "SILVER")
            )
        )
    }

    // --- СЮЖЕТ 3: БЛОК РЕАКТОРА (2400x2400) ---
    fun buildStoryReactorMap(): GameMapDef {
        val roads = listOf(
            MapRoad(180f, 1080f, 2040f, 240f, 0xFF33201CL, 0xFFFB923CL, false),
            MapRoad(1080f, 180f, 240f, 2040f, 0xFF33201CL, 0xFFFB923CL, false),
            // Cooling ring around core
            MapRoad(640f, 640f, 1120f, 160f, 0xFF2B1C19L, 0xFFF97316L, false),
            MapRoad(640f, 1600f, 1120f, 160f, 0xFF2B1C19L, 0xFFF97316L, false),
            // Boss core chamber
            MapRoad(1700f, 180f, 540f, 540f, 0xFF3B1A16L, 0xFFEF4444L, false)
        )
        val decors = listOf(
            MapDecor(1200f, 1200f, 280f, 280f, DecorKind.MAGMA_VENT),
            MapDecor(1960f, 450f, 360f, 360f, DecorKind.RUNE_CIRCLE),
            MapDecor(420f, 1960f, 180f, 180f, DecorKind.HAZARD_PAD),
            MapDecor(480f, 480f, 120f, 120f, DecorKind.MAGMA_VENT),
            MapDecor(1920f, 1920f, 120f, 120f, DecorKind.MAGMA_VENT),
            MapDecor(860f, 860f, 80f, 80f, DecorKind.BRIDGE_GRATE),
            MapDecor(1540f, 860f, 80f, 80f, DecorKind.BRIDGE_GRATE),
            MapDecor(860f, 1540f, 80f, 80f, DecorKind.BRIDGE_GRATE),
            MapDecor(1540f, 1540f, 80f, 80f, DecorKind.BRIDGE_GRATE),
            MapDecor(1720f, 220f, 26f, 26f, DecorKind.TORCH),
            MapDecor(2180f, 220f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1720f, 680f, 26f, 26f, DecorKind.TORCH),
            MapDecor(2180f, 680f, 26f, 26f, DecorKind.TORCH),
            MapDecor(280f, 1200f, 26f, 26f, DecorKind.TORCH),
            MapDecor(2120f, 1200f, 26f, 26f, DecorKind.TORCH),
            MapDecor(640f, 1240f, 64f, 64f, DecorKind.CRACK),
            MapDecor(1760f, 1180f, 64f, 64f, DecorKind.CRACK)
        )
        return GameMapDef(
            id = "story_reactor",
            name = "Блок Реактора",
            subtitle = "Сюжет • Глава 3 • Перегретый энергоблок",
            worldSize = 2400f,
            floorColor = 0xFF211614L,
            floorAltColor = 0xFF2A1C18L,
            wallColor = 0xFF47332EL,
            wallTopColor = 0xFF785249L,
            accentColor = 0xFFFF6B35L,
            bossType = "TITAN",
            bossName = "Страж Ядра",
            bossMaxHp = 2900,
            difficulty = 3,
            coinMultiplier = 1.8f,
            isStoryMap = true,
            playerSpawnX = 420f,
            playerSpawnY = 1960f,
            bossSpawnX = 1960f,
            bossSpawnY = 450f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // Reactor shielding ring
                WallRect(920f, 920f, 110f, 110f, 1),
                WallRect(1370f, 920f, 110f, 110f, 1),
                WallRect(920f, 1370f, 110f, 110f, 1),
                WallRect(1370f, 1370f, 110f, 110f, 1),
                // West turbine baffles
                WallRect(260f, 820f, 280f, 64f, 0),
                WallRect(260f, 1520f, 280f, 64f, 0),
                // North / South cooling walls
                WallRect(820f, 260f, 64f, 260f, 0),
                WallRect(1520f, 1880f, 64f, 260f, 0),
                // East turbine walls
                WallRect(1860f, 860f, 260f, 64f, 2),
                WallRect(1860f, 1480f, 260f, 64f, 2),
                // Spawn protection barricade
                WallRect(620f, 1820f, 64f, 240f, 0),
                // Boss chamber blast doors
                WallRect(1640f, 160f, 56f, 180f, 0),
                WallRect(1640f, 540f, 56f, 180f, 0),
                WallRect(1640f, 720f, 200f, 56f, 0),
                WallRect(2060f, 720f, 200f, 56f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("sr_c1", 260f, 1660f, "SILVER"),
                ChestSpawn("sr_c2", 300f, 640f, "SILVER"),
                ChestSpawn("sr_c3", 680f, 340f, "GOLD"),
                ChestSpawn("sr_c4", 1200f, 760f, "SILVER"),
                ChestSpawn("sr_c5", 1200f, 1640f, "GOLD"),
                ChestSpawn("sr_c6", 2060f, 1180f, "SILVER"),
                ChestSpawn("sr_c7", 1740f, 2080f, "GOLD"),
                ChestSpawn("sr_c8", 2140f, 1740f, "GOLD"),
                ChestSpawn("sr_c9", 2140f, 280f, "GOLD"),
                ChestSpawn("sr_c10", 1780f, 280f, "GOLD")
            )
        )
    }

    // --- СЮЖЕТ 4: СЕРДЦЕ ВИРУСА (2600x2600) ---
    fun buildStoryCitadelMap(): GameMapDef {
        val roads = listOf(
            MapRoad(200f, 1180f, 2200f, 240f, 0xFF231320L, 0xFFEC4899L, false),
            MapRoad(1180f, 200f, 240f, 2200f, 0xFF231320L, 0xFFEC4899L, false),
            MapRoad(180f, 1900f, 540f, 540f, 0xFF1D101AL, 0xFFA855F7L, false),
            MapRoad(1820f, 180f, 620f, 620f, 0xFF2B0F18L, 0xFFFF3B5CL, false)
        )
        val decors = listOf(
            MapDecor(1300f, 1300f, 280f, 280f, DecorKind.RUNE_CIRCLE),
            MapDecor(2130f, 490f, 400f, 400f, DecorKind.RUNE_CIRCLE),
            MapDecor(450f, 2170f, 220f, 220f, DecorKind.HELIPAD),
            MapDecor(1860f, 220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2380f, 220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1860f, 740f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2380f, 740f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1140f, 1140f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1460f, 1140f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1140f, 1460f, 26f, 26f, DecorKind.TORCH),
            MapDecor(1460f, 1460f, 26f, 26f, DecorKind.TORCH),
            MapDecor(520f, 520f, 120f, 120f, DecorKind.HAZARD_PAD),
            MapDecor(2060f, 2060f, 120f, 120f, DecorKind.HAZARD_PAD),
            MapDecor(820f, 1980f, 68f, 68f, DecorKind.CRACK),
            MapDecor(1760f, 1580f, 68f, 68f, DecorKind.CRACK),
            MapDecor(920f, 620f, 62f, 62f, DecorKind.RUBBLE)
        )
        return GameMapDef(
            id = "story_citadel",
            name = "Сердце Вируса",
            subtitle = "Сюжет • Глава 4 • Финальная лаборатория и Тиран",
            worldSize = 2600f,
            floorColor = 0xFF140E16L,
            floorAltColor = 0xFF1D1420L,
            wallColor = 0xFF3E2940L,
            wallTopColor = 0xFF6B466EL,
            accentColor = 0xFFFF3B5CL,
            bossType = "TITAN",
            bossName = "Альфа-Тиран",
            bossMaxHp = 4200,
            difficulty = 4,
            coinMultiplier = 2.2f,
            isStoryMap = true,
            playerSpawnX = 450f,
            playerSpawnY = 2170f,
            bossSpawnX = 2130f,
            bossSpawnY = 490f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // Central quarantine octagon pillars
                WallRect(960f, 960f, 100f, 100f, 1),
                WallRect(1540f, 960f, 100f, 100f, 1),
                WallRect(960f, 1540f, 100f, 100f, 1),
                WallRect(1540f, 1540f, 100f, 100f, 1),
                // Spawn entry wing
                WallRect(720f, 1980f, 60f, 240f, 0),
                WallRect(260f, 1660f, 260f, 60f, 0),
                // NW laboratory cells
                WallRect(260f, 760f, 300f, 60f, 0),
                WallRect(780f, 260f, 60f, 280f, 0),
                // SE cryo chambers
                WallRect(1980f, 1680f, 300f, 60f, 2),
                WallRect(1720f, 2040f, 60f, 280f, 0),
                // Boss lab gates
                WallRect(1760f, 160f, 56f, 200f, 0),
                WallRect(1760f, 580f, 56f, 220f, 0),
                WallRect(1760f, 800f, 220f, 56f, 0),
                WallRect(2220f, 800f, 240f, 56f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("sc_c1", 280f, 1820f, "SILVER"),
                ChestSpawn("sc_c2", 340f, 960f, "GOLD"),
                ChestSpawn("sc_c3", 380f, 340f, "GOLD"),
                ChestSpawn("sc_c4", 980f, 380f, "GOLD"),
                ChestSpawn("sc_c5", 1300f, 820f, "SILVER"),
                ChestSpawn("sc_c6", 1300f, 1780f, "GOLD"),
                ChestSpawn("sc_c7", 1980f, 1880f, "GOLD"),
                ChestSpawn("sc_c8", 2320f, 2240f, "GOLD"),
                ChestSpawn("sc_c9", 2340f, 1280f, "GOLD"),
                ChestSpawn("sc_c10", 2340f, 280f, "GOLD"),
                ChestSpawn("sc_c11", 1920f, 280f, "GOLD")
            )
        )
    }
}
