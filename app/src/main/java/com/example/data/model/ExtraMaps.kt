package com.example.data.model

/**
 * High-difficulty endgame 2800x2800 arenas with multiplied coin rewards for farming
 * legendary gear like the 1,000,000-coin Omega Annihilator.
 */
object ExtraMaps {

    // --- 4. ЛЕДЯНАЯ ЦИТАДЕЛЬ (2800x2800, ×2.5 монет) ---
    fun buildFrozenCitadelMap(): GameMapDef {
        val roads = listOf(
            MapRoad(220f, 1290f, 2360f, 220f, 0xFF1A2E44L, 0xFF7DD3FCL, false),
            MapRoad(1290f, 220f, 220f, 2360f, 0xFF1A2E44L, 0xFF7DD3FCL, false),
            MapRoad(180f, 180f, 560f, 560f, 0xFF16283BL, 0xFF38BDF8L, false),
            MapRoad(1840f, 180f, 780f, 780f, 0xFF16283BL, 0xFF60A5FAL, false),
            MapRoad(1840f, 1840f, 780f, 780f, 0xFF132233L, 0xFF93C5FDL, false)
        )
        val decors = listOf(
            MapDecor(1400f, 1400f, 280f, 280f, DecorKind.FOUNTAIN),
            MapDecor(2230f, 570f, 420f, 420f, DecorKind.RUNE_CIRCLE),
            MapDecor(460f, 460f, 220f, 220f, DecorKind.RUNE_CIRCLE),
            MapDecor(2230f, 2230f, 260f, 260f, DecorKind.RUNE_CIRCLE),
            MapDecor(1220f, 1220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1580f, 1220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1220f, 1580f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1580f, 1580f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1880f, 220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2560f, 220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1880f, 920f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2560f, 920f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(520f, 1260f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(2260f, 1260f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(380f, 980f, 70f, 70f, DecorKind.CRACK),
            MapDecor(920f, 2140f, 68f, 68f, DecorKind.CRACK),
            MapDecor(1720f, 1780f, 64f, 64f, DecorKind.CRACK),
            MapDecor(2340f, 1620f, 68f, 68f, DecorKind.RUBBLE),
            MapDecor(640f, 2400f, 62f, 62f, DecorKind.RUBBLE),
            MapDecor(980f, 440f, 56f, 56f, DecorKind.RUBBLE)
        )
        return GameMapDef(
            id = "frozen_citadel",
            name = "Ледяная Цитадель",
            subtitle = "Морозные залы, кристаллы и Ледяной Колосс (×2.5 монет)",
            worldSize = 2800f,
            floorColor = 0xFF142436L,
            floorAltColor = 0xFF1A2F46L,
            wallColor = 0xFF33506EL,
            wallTopColor = 0xFF7DD3FCL,
            accentColor = 0xFF38BDF8L,
            bossType = "GOLEM",
            bossName = "Ледяной Колосс",
            bossMaxHp = 4500,
            difficulty = 4,
            coinMultiplier = 2.5f,
            playerSpawnX = 460f,
            playerSpawnY = 460f,
            bossSpawnX = 2230f,
            bossSpawnY = 570f,
            roads = roads,
            decors = decors,
            walls = listOf(
                WallRect(740f, 180f, 56f, 280f, 0),
                WallRect(180f, 760f, 260f, 56f, 0),
                WallRect(680f, 760f, 120f, 120f, 1),
                WallRect(1020f, 560f, 120f, 120f, 1),
                WallRect(1060f, 1060f, 100f, 100f, 1),
                WallRect(1640f, 1060f, 100f, 100f, 1),
                WallRect(1060f, 1640f, 100f, 100f, 1),
                WallRect(1640f, 1640f, 100f, 100f, 1),
                WallRect(260f, 1660f, 220f, 64f, 2),
                WallRect(720f, 1740f, 64f, 240f, 0),
                WallRect(280f, 2120f, 260f, 64f, 0),
                WallRect(680f, 2320f, 160f, 72f, 2),
                WallRect(1040f, 2220f, 220f, 56f, 0),
                WallRect(1660f, 2060f, 120f, 120f, 1),
                WallRect(2020f, 1680f, 220f, 56f, 0),
                WallRect(2440f, 1860f, 80f, 180f, 2),
                WallRect(2100f, 2460f, 240f, 56f, 0),
                // NE Boss Citadel gates
                WallRect(1780f, 160f, 56f, 240f, 0),
                WallRect(1780f, 680f, 56f, 280f, 0),
                WallRect(1780f, 960f, 260f, 56f, 0),
                WallRect(2360f, 960f, 260f, 56f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("ice_c1", 260f, 660f, "WOOD"),
                ChestSpawn("ice_c2", 900f, 340f, "SILVER"),
                ChestSpawn("ice_c3", 320f, 1140f, "SILVER"),
                ChestSpawn("ice_c4", 320f, 1920f, "SILVER"),
                ChestSpawn("ice_c5", 420f, 2480f, "GOLD"),
                ChestSpawn("ice_c6", 1120f, 2460f, "SILVER"),
                ChestSpawn("ice_c7", 1400f, 920f, "SILVER"),
                ChestSpawn("ice_c8", 1400f, 1900f, "GOLD"),
                ChestSpawn("ice_c9", 2160f, 1940f, "GOLD"),
                ChestSpawn("ice_c10", 2560f, 2260f, "GOLD"),
                ChestSpawn("ice_c11", 2540f, 1280f, "SILVER"),
                ChestSpawn("ice_c12", 1960f, 260f, "GOLD"),
                ChestSpawn("ice_c13", 2540f, 260f, "GOLD"),
                ChestSpawn("ice_c14", 840f, 980f, "SILVER")
            )
        )
    }

    // --- 5. ОРБИТАЛЬНАЯ СТАНЦИЯ (2800x2800, ×4 монет) ---
    fun buildVoidStationMap(): GameMapDef {
        val roads = listOf(
            MapRoad(180f, 1260f, 2440f, 280f, 0xFF151226L, 0xFFA855F7L, true),
            MapRoad(1260f, 180f, 280f, 2440f, 0xFF151226L, 0xFFA855F7L, true),
            MapRoad(240f, 2140f, 640f, 480f, 0xFF1B1633L, 0xFF00E5FFL, false),
            MapRoad(1880f, 1880f, 740f, 740f, 0xFF1E132EL, 0xFFE879F9L, false),
            MapRoad(1880f, 180f, 740f, 740f, 0xFF1A142CL, 0xFF38BDF8L, false)
        )
        val decors = listOf(
            MapDecor(520f, 2380f, 260f, 260f, DecorKind.HELIPAD),
            MapDecor(1400f, 1400f, 300f, 300f, DecorKind.HAZARD_PAD),
            MapDecor(2250f, 2250f, 420f, 420f, DecorKind.HAZARD_PAD),
            MapDecor(2250f, 540f, 300f, 300f, DecorKind.RUNE_CIRCLE),
            MapDecor(920f, 1220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1880f, 1220f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(920f, 1580f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1880f, 1580f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1220f, 820f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1580f, 820f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1220f, 1980f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(1580f, 1980f, 26f, 26f, DecorKind.STREET_LAMP),
            MapDecor(420f, 480f, 110f, 110f, DecorKind.VENT_GRATE),
            MapDecor(820f, 760f, 100f, 100f, DecorKind.VENT_GRATE),
            MapDecor(2240f, 1020f, 110f, 110f, DecorKind.VENT_GRATE),
            MapDecor(460f, 1780f, 110f, 110f, DecorKind.VENT_GRATE),
            MapDecor(1680f, 2460f, 100f, 100f, DecorKind.VENT_GRATE),
            MapDecor(980f, 380f, 100f, 100f, DecorKind.VENT_GRATE)
        )
        return GameMapDef(
            id = "void_station",
            name = "Орбитальная Станция",
            subtitle = "Энергоблоки, турели и Звёздный Дредноут (×4 монет)",
            worldSize = 2800f,
            floorColor = 0xFF12101FL,
            floorAltColor = 0xFF181529L,
            wallColor = 0xFF2E2248L,
            wallTopColor = 0xFFA855F7L,
            accentColor = 0xFFD946EFL,
            bossType = "MECHA",
            bossName = "Звёздный Дредноут",
            bossMaxHp = 6500,
            difficulty = 5,
            coinMultiplier = 4.0f,
            playerSpawnX = 520f,
            playerSpawnY = 2380f,
            bossSpawnX = 2250f,
            bossSpawnY = 2250f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // NW Reactor core bay
                WallRect(260f, 260f, 130f, 280f, 1),
                WallRect(620f, 260f, 130f, 280f, 1),
                WallRect(360f, 780f, 340f, 60f, 0),
                WallRect(920f, 240f, 56f, 260f, 0),
                // NE Docking bay
                WallRect(1820f, 220f, 56f, 240f, 0),
                WallRect(1820f, 740f, 240f, 56f, 0),
                WallRect(2340f, 740f, 260f, 56f, 0),
                WallRect(2160f, 440f, 160f, 80f, 2),
                // Center tactical bunker ring
                WallRect(980f, 980f, 180f, 56f, 0),
                WallRect(1640f, 980f, 180f, 56f, 0),
                WallRect(980f, 1764f, 180f, 56f, 0),
                WallRect(1640f, 1764f, 180f, 56f, 0),
                // SW launch pad cover
                WallRect(920f, 2120f, 56f, 260f, 0),
                WallRect(240f, 1960f, 220f, 56f, 2),
                WallRect(560f, 1680f, 200f, 68f, 2),
                // SE Dreadnought arena
                WallRect(1820f, 1820f, 260f, 56f, 0),
                WallRect(1820f, 1820f, 56f, 260f, 0),
                WallRect(2380f, 1820f, 240f, 56f, 0),
                WallRect(1820f, 2380f, 56f, 240f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("void_c1", 260f, 2460f, "SILVER"),
                ChestSpawn("void_c2", 800f, 1920f, "SILVER"),
                ChestSpawn("void_c3", 320f, 1700f, "GOLD"),
                ChestSpawn("void_c4", 500f, 420f, "GOLD"),
                ChestSpawn("void_c5", 260f, 960f, "SILVER"),
                ChestSpawn("void_c6", 1100f, 360f, "GOLD"),
                ChestSpawn("void_c7", 1980f, 340f, "GOLD"),
                ChestSpawn("void_c8", 2560f, 340f, "GOLD"),
                ChestSpawn("void_c9", 2560f, 1080f, "SILVER"),
                ChestSpawn("void_c10", 1400f, 1080f, "GOLD"),
                ChestSpawn("void_c11", 1400f, 1740f, "GOLD"),
                ChestSpawn("void_c12", 1160f, 2480f, "GOLD"),
                ChestSpawn("void_c13", 2560f, 1980f, "GOLD"),
                ChestSpawn("void_c14", 1980f, 2560f, "GOLD")
            )
        )
    }

    // --- 6. БЕЗДНА ТЕНЕЙ (2800x2800, ×7 монет) ---
    fun buildShadowAbyssMap(): GameMapDef {
        val roads = listOf(
            MapRoad(1220f, 180f, 360f, 2440f, 0xFF1A0D18L, 0xFFFF1744L, false),
            MapRoad(180f, 1220f, 2440f, 360f, 0xFF1A0D18L, 0xFFFF1744L, false),
            MapRoad(540f, 620f, 220f, 1560f, 0xFF170B16L, 0xFFA855F7L, false),
            MapRoad(2040f, 620f, 220f, 1560f, 0xFF170B16L, 0xFFA855F7L, false),
            MapRoad(880f, 160f, 1040f, 800f, 0xFF140914L, 0xFFFF1744L, false)
        )
        val decors = listOf(
            MapDecor(1400f, 540f, 460f, 460f, DecorKind.HAZARD_PAD),
            MapDecor(1400f, 1400f, 320f, 320f, DecorKind.RUNE_CIRCLE),
            MapDecor(560f, 760f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(2060f, 760f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(560f, 1860f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(2060f, 1860f, 180f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(1290f, 1860f, 220f, 160f, DecorKind.BRIDGE_GRATE),
            MapDecor(940f, 240f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1860f, 240f, 28f, 28f, DecorKind.TORCH),
            MapDecor(940f, 880f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1860f, 880f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1160f, 1180f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1640f, 1180f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1160f, 1620f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1640f, 1620f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1200f, 2280f, 28f, 28f, DecorKind.TORCH),
            MapDecor(1600f, 2280f, 28f, 28f, DecorKind.TORCH),
            MapDecor(320f, 380f, 78f, 78f, DecorKind.MAGMA_VENT),
            MapDecor(2480f, 380f, 78f, 78f, DecorKind.MAGMA_VENT),
            MapDecor(320f, 2420f, 78f, 78f, DecorKind.MAGMA_VENT),
            MapDecor(2480f, 2420f, 78f, 78f, DecorKind.MAGMA_VENT),
            MapDecor(940f, 1400f, 68f, 68f, DecorKind.MAGMA_VENT),
            MapDecor(1860f, 1400f, 68f, 68f, DecorKind.MAGMA_VENT)
        )
        return GameMapDef(
            id = "shadow_abyss",
            name = "Бездна Теней",
            subtitle = "Хардкор-арена, разломы и Владыка Бездны (×7 монет)",
            worldSize = 2800f,
            floorColor = 0xFF140B14L,
            floorAltColor = 0xFF1C0F1CL,
            wallColor = 0xFF2D1226L,
            wallTopColor = 0xFFFF1744L,
            accentColor = 0xFFFF1744L,
            bossType = "TITAN",
            bossName = "Владыка Бездны",
            bossMaxHp = 9500,
            difficulty = 6,
            coinMultiplier = 7.0f,
            playerSpawnX = 1400f,
            playerSpawnY = 2480f,
            bossSpawnX = 1400f,
            bossSpawnY = 540f,
            roads = roads,
            decors = decors,
            walls = listOf(
                // Abyssal lava rifts with bridge gaps
                WallRect(160f, 800f, 340f, 88f, 3),
                WallRect(800f, 800f, 260f, 88f, 3),
                WallRect(1740f, 800f, 260f, 88f, 3),
                WallRect(2300f, 800f, 340f, 88f, 3),
                WallRect(160f, 1900f, 340f, 88f, 3),
                WallRect(800f, 1900f, 400f, 88f, 3),
                WallRect(1600f, 1900f, 400f, 88f, 3),
                WallRect(2300f, 1900f, 340f, 88f, 3),
                // Throne arena pillars
                WallRect(820f, 180f, 56f, 380f, 0),
                WallRect(1924f, 180f, 56f, 380f, 0),
                WallRect(1040f, 1080f, 120f, 120f, 1),
                WallRect(1640f, 1080f, 120f, 120f, 1),
                WallRect(1040f, 1600f, 120f, 120f, 1),
                WallRect(1640f, 1600f, 120f, 120f, 1),
                WallRect(260f, 1140f, 150f, 68f, 2),
                WallRect(2390f, 1140f, 150f, 68f, 2),
                WallRect(260f, 1600f, 150f, 68f, 2),
                WallRect(2390f, 1600f, 150f, 68f, 2),
                WallRect(720f, 2320f, 180f, 56f, 0),
                WallRect(1900f, 2320f, 180f, 56f, 0)
            ),
            chestSpawns = listOf(
                ChestSpawn("ab_c1", 980f, 2520f, "SILVER"),
                ChestSpawn("ab_c2", 1820f, 2520f, "SILVER"),
                ChestSpawn("ab_c3", 300f, 2240f, "GOLD"),
                ChestSpawn("ab_c4", 2500f, 2240f, "GOLD"),
                ChestSpawn("ab_c5", 300f, 1380f, "GOLD"),
                ChestSpawn("ab_c6", 2500f, 1380f, "GOLD"),
                ChestSpawn("ab_c7", 900f, 1400f, "GOLD"),
                ChestSpawn("ab_c8", 1900f, 1400f, "GOLD"),
                ChestSpawn("ab_c9", 300f, 520f, "GOLD"),
                ChestSpawn("ab_c10", 2500f, 520f, "GOLD"),
                ChestSpawn("ab_c11", 660f, 340f, "GOLD"),
                ChestSpawn("ab_c12", 2140f, 340f, "GOLD"),
                ChestSpawn("ab_c13", 1040f, 280f, "GOLD"),
                ChestSpawn("ab_c14", 1760f, 280f, "GOLD"),
                ChestSpawn("ab_c15", 1400f, 1020f, "GOLD"),
                ChestSpawn("ab_c16", 1400f, 1740f, "GOLD")
            )
        )
    }
}
