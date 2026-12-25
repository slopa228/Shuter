package com.example.data.model

import kotlin.math.hypot
import kotlin.random.Random

/**
 * Deterministically scales maps up to large arenas (3800x3800 main, 3000x3000 survival —
 * safely within Firestore's 4000 coordinate limit) and enriches them with extra chests,
 * tactical cover walls, biome-themed landmarks, street props, wrecked cars, trees, and lanterns.
 */
object MapExpander {

    private const val MAIN_TARGET_SIZE = 3800f
    private const val SURVIVAL_TARGET_SIZE = 3000f

    fun scaleFactorFor(mapId: String): Float = when (mapId) {
        "survival_arena" -> SURVIVAL_TARGET_SIZE / 2000f
        else -> MAIN_TARGET_SIZE / 2800f
    }

    fun expand(base: GameMapDef): GameMapDef {
        val scale = if (base.id == "survival_arena") {
            SURVIVAL_TARGET_SIZE / base.worldSize
        } else {
            MAIN_TARGET_SIZE / base.worldSize
        }
        val newSize = base.worldSize * scale
        val rng = Random(base.id.hashCode() * 31 + 1337)

        val scaledRoads = base.roads.map { r ->
            r.copy(x = r.x * scale, y = r.y * scale, w = r.w * scale, h = r.h * scale)
        }
        val scaledWalls = base.walls.map { w ->
            w.copy(x = w.x * scale, y = w.y * scale, w = w.w * scale, h = w.h * scale)
        }.toMutableList()
        val scaledDecors = base.decors.map { d ->
            d.copy(
                x = d.x * scale,
                y = d.y * scale,
                w = d.w * (1f + (scale - 1f) * 0.45f),
                h = d.h * (1f + (scale - 1f) * 0.45f)
            )
        }.toMutableList()
        val scaledChests = base.chestSpawns.map { c ->
            c.copy(x = c.x * scale, y = c.y * scale)
        }.toMutableList()

        val spawnX = base.playerSpawnX * scale
        val spawnY = base.playerSpawnY * scale
        val bossX = base.bossSpawnX * scale
        val bossY = base.bossSpawnY * scale

        fun overlapsWall(cx: Float, cy: Float, halfW: Float, halfH: Float, pad: Float = 26f): Boolean {
            return scaledWalls.any { w ->
                cx + halfW + pad > w.x && cx - halfW - pad < w.x + w.w &&
                    cy + halfH + pad > w.y && cy - halfH - pad < w.y + w.h
            }
        }

        fun clearOfSpawns(cx: Float, cy: Float, minDist: Float = 180f): Boolean {
            return hypot(cx - spawnX, cy - spawnY) > minDist &&
                hypot(cx - bossX, cy - bossY) > minDist
        }

        // 1. Add extra tactical outer cover blocks, crates & pillars so big maps feel rich
        val extraWallTarget = if (base.id == "survival_arena") 6 else 10
        repeat(extraWallTarget) { idx ->
            for (attempt in 0..24) {
                val isCrate = idx % 3 == 0
                val isPillar = idx % 3 == 1
                val w = if (isPillar) 96f else if (isCrate) 110f else if (rng.nextBoolean()) 220f else 64f
                val h = if (isPillar) 96f else if (isCrate) 84f else if (w > 120f) 60f else 220f
                val x = rng.nextFloat() * (newSize - w - 340f) + 170f
                val y = rng.nextFloat() * (newSize - h - 340f) + 170f
                val cx = x + w / 2f
                val cy = y + h / 2f
                if (clearOfSpawns(cx, cy, 240f) && !overlapsWall(cx, cy, w / 2f, h / 2f, 95f)) {
                    val kind = when {
                        isPillar -> 1
                        isCrate -> 2
                        else -> 0
                    }
                    scaledWalls.add(WallRect(x, y, w, h, kind))
                    break
                }
            }
        }

        // 2. Add extra chests spread across the expanded outer districts
        val extraChestCount = if (base.id == "survival_arena") 8 else 12
        for (i in 1..extraChestCount) {
            for (attempt in 0..28) {
                val cx = rng.nextFloat() * (newSize - 300f) + 150f
                val cy = rng.nextFloat() * (newSize - 300f) + 150f
                val farFromChests = scaledChests.none { hypot(cx - it.x, cy - it.y) < 260f }
                if (clearOfSpawns(cx, cy, 200f) && farFromChests && !overlapsWall(cx, cy, 28f, 28f, 32f)) {
                    val tier = when {
                        i % 4 == 0 -> "GOLD"
                        i % 2 == 0 -> "SILVER"
                        else -> "WOOD"
                    }
                    scaledChests.add(ChestSpawn("${base.id}_xc$i", cx, cy, tier))
                    break
                }
            }
        }

        // 3. Add rich biome-themed street props, trees, wrecked cars, barriers, lanterns & vents
        val decorPool = when (base.id) {
            "ruins" -> listOf(
                DecorKind.GRASS_TUFT, DecorKind.GRASS_TUFT, DecorKind.GRASS_TUFT,
                DecorKind.RUBBLE, DecorKind.TORCH, DecorKind.CRACK, DecorKind.RUNE_CIRCLE
            )
            "cyber_city" -> listOf(
                DecorKind.RUBBLE, DecorKind.RUBBLE, DecorKind.STREET_LAMP,
                DecorKind.VENT_GRATE, DecorKind.HAZARD_PAD, DecorKind.CRACK
            )
            "lava_core" -> listOf(
                DecorKind.MAGMA_VENT, DecorKind.MAGMA_VENT, DecorKind.TORCH,
                DecorKind.BRIDGE_GRATE, DecorKind.RUBBLE, DecorKind.CRACK
            )
            "frozen_citadel" -> listOf(
                DecorKind.STREET_LAMP, DecorKind.GRASS_TUFT, DecorKind.RUBBLE,
                DecorKind.VENT_GRATE, DecorKind.CRACK, DecorKind.RUNE_CIRCLE
            )
            "void_station" -> listOf(
                DecorKind.STREET_LAMP, DecorKind.VENT_GRATE, DecorKind.HAZARD_PAD,
                DecorKind.BRIDGE_GRATE, DecorKind.RUNE_CIRCLE, DecorKind.RUBBLE
            )
            "shadow_abyss" -> listOf(
                DecorKind.RUNE_CIRCLE, DecorKind.TORCH, DecorKind.MAGMA_VENT,
                DecorKind.RUBBLE, DecorKind.CRACK, DecorKind.HAZARD_PAD
            )
            else -> listOf(
                DecorKind.GRASS_TUFT, DecorKind.RUBBLE, DecorKind.TORCH,
                DecorKind.HAZARD_PAD, DecorKind.VENT_GRATE, DecorKind.CRACK
            )
        }

        val extraDecorCount = if (base.id == "survival_arena") 22 else 36
        repeat(extraDecorCount) {
            val kind = decorPool[rng.nextInt(decorPool.size)]
            val size = when (kind) {
                DecorKind.RUNE_CIRCLE -> 160f
                DecorKind.HAZARD_PAD -> 120f
                DecorKind.MAGMA_VENT -> 96f
                DecorKind.VENT_GRATE, DecorKind.BRIDGE_GRATE -> 76f
                DecorKind.TORCH, DecorKind.STREET_LAMP -> 28f
                DecorKind.GRASS_TUFT -> 64f
                DecorKind.RUBBLE -> 72f
                DecorKind.CRACK -> 60f
                else -> 64f
            }
            for (attempt in 0..20) {
                val dx = rng.nextFloat() * (newSize - 260f) + 130f
                val dy = rng.nextFloat() * (newSize - 260f) + 130f
                val farFromDecors = scaledDecors.none { hypot(dx - it.x, dy - it.y) < 165f }
                val blockCheck = kind == DecorKind.RUBBLE || kind == DecorKind.GRASS_TUFT ||
                    kind == DecorKind.STREET_LAMP || kind == DecorKind.TORCH
                if (clearOfSpawns(dx, dy, 130f) && farFromDecors &&
                    (!blockCheck || !overlapsWall(dx, dy, size * 0.45f, size * 0.45f, 20f))
                ) {
                    scaledDecors.add(MapDecor(dx, dy, size, size, kind))
                    break
                }
            }
        }

        return base.copy(
            worldSize = newSize,
            roads = scaledRoads,
            walls = scaledWalls,
            decors = scaledDecors,
            chestSpawns = scaledChests,
            playerSpawnX = spawnX,
            playerSpawnY = spawnY,
            bossSpawnX = bossX,
            bossSpawnY = bossY
        )
    }
}
