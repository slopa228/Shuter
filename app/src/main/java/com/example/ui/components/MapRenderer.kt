package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.model.DecorKind
import com.example.data.model.GameMapDef
import com.example.data.model.MapDecor
import com.example.data.model.MapRoad
import com.example.data.model.WallRect
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders rich, biome-themed pixel-art terrain, roads, landmarks, animated props, and walls
 * with strict viewport culling so large 2800x2800 maps stay locked at 60 FPS on phones.
 */
fun DrawScope.drawMapWorldLayer(
    map: GameMapDef,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float,
    zoom: Float,
    pulse: Float,
    timeSec: Float
) {
    val tile = 80f
    val floorA = Color(map.floorColor)
    val floorB = Color(map.floorAltColor)
    val maxTileIdx = (map.worldSize / tile).toInt() - 1
    val startCol = max(0, floor(minX / tile).toInt())
    val endCol = min(maxTileIdx, floor(maxX / tile).toInt() + 1)
    val startRow = max(0, floor(minY / tile).toInt())
    val endRow = min(maxTileIdx, floor(maxY / tile).toInt() + 1)
    val showMicroDetail = zoom >= 0.48f

    // 1. Viewport-culled biome floor tiles with subtle pixel texture
    for (row in startRow..endRow) {
        for (col in startCol..endCol) {
            val tx = col * tile
            val ty = row * tile
            val isAlt = (row + col) % 2 == 0
            drawRect(
                color = if (isAlt) floorA else floorB,
                topLeft = Offset(tx, ty),
                size = Size(tile + 0.8f, tile + 0.8f)
            )
            if (showMicroDetail) {
                val hash = ((row * 73856093) xor (col * 19349663)) and 0x7FFFFFFF
                when (map.id) {
                    "ruins" -> {
                        // Flagstone seam & occasional moss dot
                        drawRect(Color.Black.copy(alpha = 0.14f), Offset(tx, ty), Size(tile, 2f))
                        drawRect(Color.Black.copy(alpha = 0.14f), Offset(tx, ty), Size(2f, tile))
                        if (hash % 5 == 0) {
                            drawRect(Color(0xFF16A34A).copy(alpha = 0.25f), Offset(tx + 12f + (hash % 40), ty + 14f + ((hash / 7) % 40)), Size(10f, 8f))
                        }
                        if (hash % 7 == 0) {
                            drawRect(Color(0xFF94A3B8).copy(alpha = 0.14f), Offset(tx + 22f, ty + 48f), Size(18f, 4f))
                        }
                    }
                    "cyber_city" -> {
                        // Panel seam grid + subtle blue circuit dot
                        drawRect(Color(0xFF00E5FF).copy(alpha = 0.06f), Offset(tx, ty), Size(tile, 1.5f))
                        drawRect(Color(0xFF00E5FF).copy(alpha = 0.06f), Offset(tx, ty), Size(1.5f, tile))
                        if (hash % 6 == 0) {
                            drawRect(Color(0xFF38BDF8).copy(alpha = 0.16f), Offset(tx + 34f, ty + 34f), Size(12f, 12f))
                        }
                    }
                    "lava_core" -> {
                        // Volcanic basalt cracks & glowing ember veins
                        drawRect(Color.Black.copy(alpha = 0.22f), Offset(tx, ty), Size(tile, 2f))
                        if (hash % 5 == 0) {
                            drawRect(Color(0xFFEA580C).copy(alpha = 0.18f + pulse * 0.10f), Offset(tx + 10f + (hash % 36), ty + 20f), Size(24f, 4f))
                            drawRect(Color(0xFFFBBF24).copy(alpha = 0.14f + pulse * 0.10f), Offset(tx + 18f + (hash % 32), ty + 20f), Size(8f, 2.5f))
                        }
                    }
                    "frozen_citadel" -> {
                        // Glinting ice facets & snow specks
                        drawRect(Color(0xFFBAE6FD).copy(alpha = 0.12f), Offset(tx, ty), Size(tile, 1.5f))
                        if (hash % 4 == 0) {
                            drawRect(Color(0xFFE0F2FE).copy(alpha = 0.20f + pulse * 0.08f), Offset(tx + 12f + (hash % 38), ty + 14f), Size(18f, 5f))
                        }
                        if (hash % 7 == 0) {
                            drawRect(Color(0xFF38BDF8).copy(alpha = 0.22f), Offset(tx + 44f, ty + 52f), Size(8f, 8f))
                        }
                    }
                    "void_station" -> {
                        // Dark titanium panels with violet/cyan micro-conduits
                        drawRect(Color(0xFFA855F7).copy(alpha = 0.09f), Offset(tx, ty), Size(tile, 1.5f))
                        drawRect(Color(0xFFA855F7).copy(alpha = 0.09f), Offset(tx, ty), Size(1.5f, tile))
                        if (hash % 6 == 0) {
                            drawRect(Color(0xFFD946EF).copy(alpha = 0.18f + pulse * 0.12f), Offset(tx + 32f, ty + 32f), Size(10f, 10f))
                        }
                    }
                    "shadow_abyss" -> {
                        // Obsidian fractures glowing with crimson-violet void energy
                        drawRect(Color.Black.copy(alpha = 0.28f), Offset(tx, ty), Size(tile, 2f))
                        if (hash % 5 == 0) {
                            drawRect(Color(0xFFFF1744).copy(alpha = 0.16f + pulse * 0.12f), Offset(tx + 12f + (hash % 34), ty + 28f), Size(22f, 3.5f))
                            drawRect(Color(0xFFA855F7).copy(alpha = 0.16f + pulse * 0.10f), Offset(tx + 28f, ty + 12f), Size(3.5f, 20f))
                        }
                    }
                }
            }
        }
    }

    // 2. Paved roads, plazas, and arenas
    map.roads.forEach { road ->
        if (road.x + road.w < minX || road.x > maxX || road.y + road.h < minY || road.y > maxY) return@forEach
        drawMapRoad(road, showMicroDetail)
    }

    // 3. Floor decorations & landmarks (under characters/walls)
    map.decors.forEach { d ->
        val pad = max(d.w, d.h) * 0.9f + 60f
        if (d.x + pad < minX || d.x - pad > maxX || d.y + pad < minY || d.y - pad > maxY) return@forEach
        drawMapDecor(d, map.accentColor, pulse, timeSec, showMicroDetail)
    }

    // 4. Outer tactical arena border
    drawRect(
        color = Color(map.accentColor).copy(alpha = 0.72f),
        topLeft = Offset.Zero,
        size = Size(map.worldSize, map.worldSize),
        style = Stroke(14f)
    )
    drawRect(
        color = Color(0xFF0B101A),
        topLeft = Offset(-16f, -16f),
        size = Size(map.worldSize + 32f, map.worldSize + 32f),
        style = Stroke(24f)
    )

    // 5. Detailed walls, pillars, crates, lava channels
    map.walls.forEach { w ->
        if (w.x + w.w + 20f < minX || w.x - 20f > maxX || w.y + w.h + 20f < minY || w.y - 20f > maxY) return@forEach
        drawDetailedWall(w, map, pulse, timeSec, showMicroDetail)
    }
}

private fun DrawScope.drawMapRoad(road: MapRoad, showDetail: Boolean) {
    drawRect(Color(road.color), Offset(road.x, road.y), Size(road.w, road.h))
    drawRect(Color(road.borderColor).copy(alpha = 0.55f), Offset(road.x, road.y), Size(road.w, road.h), style = Stroke(5f))
    if (showDetail && road.dashed) {
        val isHorizontal = road.w > road.h
        if (isHorizontal) {
            val cy = road.y + road.h / 2f
            var px = road.x + 28f
            while (px + 44f < road.x + road.w) {
                drawRect(Color(0xFF00E5FF).copy(alpha = 0.45f), Offset(px, cy - 3f), Size(44f, 6f))
                px += 88f
            }
        } else {
            val cx = road.x + road.w / 2f
            var py = road.y + 28f
            while (py + 44f < road.y + road.h) {
                drawRect(Color(0xFF00E5FF).copy(alpha = 0.45f), Offset(cx - 3f, py), Size(6f, 44f))
                py += 88f
            }
        }
    }
}

private fun DrawScope.drawMapDecor(
    d: MapDecor,
    accentHex: Long,
    pulse: Float,
    timeSec: Float,
    showDetail: Boolean
) {
    val accent = Color(accentHex)
    when (d.kind) {
        DecorKind.RUNE_CIRCLE -> {
            val r = d.w / 2f
            drawCircle(accent.copy(alpha = 0.08f + pulse * 0.06f), r, Offset(d.x, d.y))
            drawCircle(accent.copy(alpha = 0.45f), r, Offset(d.x, d.y), style = Stroke(6f))
            drawCircle(accent.copy(alpha = 0.30f), r * 0.72f, Offset(d.x, d.y), style = Stroke(3f))
            if (showDetail) {
                for (i in 0 until 8) {
                    val a = i * (Math.PI / 4.0) + timeSec * 0.15
                    val rx = d.x + cos(a).toFloat() * (r * 0.86f)
                    val ry = d.y + sin(a).toFloat() * (r * 0.86f)
                    drawRect(accent.copy(alpha = 0.55f), Offset(rx - 5f, ry - 5f), Size(10f, 10f))
                }
            }
        }
        DecorKind.FOUNTAIN -> {
            val r = d.w / 2f
            drawCircle(Color(0xFF0B101A).copy(alpha = 0.4f), r + 8f, Offset(d.x + 4f, d.y + 6f))
            drawCircle(Color(0xFF475569), r, Offset(d.x, d.y))
            drawCircle(Color(0xFF0284C7), r * 0.78f, Offset(d.x, d.y))
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.55f + pulse * 0.25f), r * (0.42f + pulse * 0.14f), Offset(d.x, d.y), style = Stroke(5f))
            drawCircle(Color(0xFF64748B), r * 0.24f, Offset(d.x, d.y))
            drawCircle(Color(0xFFE0F2FE).copy(alpha = 0.8f), r * 0.09f + pulse * 3f, Offset(d.x, d.y))
        }
        DecorKind.HELIPAD -> {
            val r = d.w / 2f
            drawCircle(Color(0xFF0F172A), r, Offset(d.x, d.y))
            drawCircle(Color(0xFFFFB800).copy(alpha = 0.8f), r - 8f, Offset(d.x, d.y), style = Stroke(8f))
            // Crisp pixel 'H'
            val bar = r * 0.48f
            drawRect(Color(0xFFFFB800).copy(alpha = 0.85f), Offset(d.x - bar * 0.75f, d.y - bar), Size(18f, bar * 2f))
            drawRect(Color(0xFFFFB800).copy(alpha = 0.85f), Offset(d.x + bar * 0.75f - 18f, d.y - bar), Size(18f, bar * 2f))
            drawRect(Color(0xFFFFB800).copy(alpha = 0.85f), Offset(d.x - bar * 0.75f, d.y - 9f), Size(bar * 1.5f, 18f))
        }
        DecorKind.HAZARD_PAD -> {
            val r = d.w / 2f
            drawCircle(Color(0xFFFF3B5C).copy(alpha = 0.09f + pulse * 0.07f), r, Offset(d.x, d.y))
            drawCircle(Color(0xFFFF6D00).copy(alpha = 0.65f), r, Offset(d.x, d.y), style = Stroke(8f))
            drawCircle(Color(0xFFFFB800).copy(alpha = 0.35f), r * 0.66f, Offset(d.x, d.y), style = Stroke(4f))
            drawRect(Color(0xFFFF3B5C).copy(alpha = 0.25f), Offset(d.x - 16f, d.y - 16f), Size(32f, 32f))
        }
        DecorKind.TORCH -> {
            // Warm glowing brazier
            val glowR = 66f + pulse * 14f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF9800).copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(d.x, d.y),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(d.x, d.y)
            )
            drawRect(Color(0xFF1E293B), Offset(d.x - 12f, d.y - 12f), Size(24f, 24f))
            drawCircle(Color(0xFFEA580C), 9f + pulse * 2f, Offset(d.x, d.y))
            drawCircle(Color(0xFFFDE047), 4.5f + pulse * 1.2f, Offset(d.x, d.y))
        }
        DecorKind.STREET_LAMP -> {
            val glowR = 76f + pulse * 10f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(d.x, d.y),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(d.x, d.y)
            )
            drawRect(Color(0xFF0F172A), Offset(d.x - 10f, d.y - 10f), Size(20f, 20f))
            drawCircle(Color(0xFF00E5FF), 7f, Offset(d.x, d.y))
            drawCircle(Color.White, 3.5f, Offset(d.x, d.y))
        }
        DecorKind.GRASS_TUFT -> {
            drawRect(Color(0xFF15803D).copy(alpha = 0.6f), Offset(d.x - 16f, d.y - 8f), Size(14f, 22f))
            drawRect(Color(0xFF22C55E).copy(alpha = 0.55f), Offset(d.x - 2f, d.y - 16f), Size(12f, 28f))
            drawRect(Color(0xFF16A34A).copy(alpha = 0.55f), Offset(d.x + 12f, d.y - 6f), Size(12f, 18f))
        }
        DecorKind.RUBBLE -> {
            drawRect(Color(0xFF334155), Offset(d.x - 18f, d.y - 10f), Size(18f, 16f))
            drawRect(Color(0xFF475569), Offset(d.x + 4f, d.y - 4f), Size(14f, 14f))
            drawRect(Color(0xFF64748B), Offset(d.x - 6f, d.y + 8f), Size(12f, 10f))
        }
        DecorKind.CRACK -> {
            drawRect(Color.Black.copy(alpha = 0.28f), Offset(d.x - 20f, d.y), Size(26f, 4f))
            drawRect(Color.Black.copy(alpha = 0.25f), Offset(d.x + 4f, d.y - 10f), Size(4f, 24f))
            drawRect(Color.Black.copy(alpha = 0.22f), Offset(d.x - 8f, d.y + 4f), Size(18f, 3f))
        }
        DecorKind.VENT_GRATE -> {
            drawRect(Color(0xFF0B101A), Offset(d.x - d.w / 2f, d.y - d.h / 2f), Size(d.w, d.h))
            var gy = d.y - d.h / 2f + 10f
            while (gy < d.y + d.h / 2f - 8f) {
                drawRect(Color(0xFF334155), Offset(d.x - d.w / 2f + 8f, gy), Size(d.w - 16f, 6f))
                gy += 14f
            }
            drawRect(Color(0xFF00E5FF).copy(alpha = 0.25f + pulse * 0.2f), Offset(d.x - d.w / 2f, d.y - d.h / 2f), Size(d.w, d.h), style = Stroke(2.5f))
        }
        DecorKind.MAGMA_VENT -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF6D00).copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(d.x, d.y),
                    radius = d.w * 0.9f
                ),
                radius = d.w * 0.9f,
                center = Offset(d.x, d.y)
            )
            drawCircle(Color(0xFF1C1917), d.w * 0.48f, Offset(d.x, d.y))
            drawCircle(Color(0xFFEA580C), d.w * (0.32f + pulse * 0.06f), Offset(d.x, d.y))
            drawCircle(Color(0xFFFDE047), d.w * (0.14f + pulse * 0.04f), Offset(d.x, d.y))
        }
        DecorKind.BRIDGE_GRATE -> {
            drawRect(Color(0xFF1E293B), Offset(d.x, d.y), Size(d.w, d.h))
            drawRect(Color(0xFFF97316).copy(alpha = 0.65f), Offset(d.x, d.y), Size(d.w, 8f))
            drawRect(Color(0xFFF97316).copy(alpha = 0.65f), Offset(d.x, d.y + d.h - 8f), Size(d.w, 8f))
            var gx = d.x + 16f
            while (gx < d.x + d.w - 10f) {
                drawRect(Color(0xFF334155), Offset(gx, d.y + 12f), Size(10f, d.h - 24f))
                gx += 24f
            }
        }
    }
}

private fun DrawScope.drawDetailedWall(
    w: WallRect,
    map: GameMapDef,
    pulse: Float,
    timeSec: Float,
    showDetail: Boolean
) {
    when (w.kind) {
        3 -> { // Animated glowing lava river channel
            drawRect(Color(0xFF7C2D12), Offset(w.x - 6f, w.y - 6f), Size(w.w + 12f, w.h + 12f))
            drawRect(Color(0xFFEA580C), Offset(w.x, w.y), Size(w.w, w.h))
            drawRect(Color(0xFFF97316), Offset(w.x + 6f, w.y + 6f), Size(w.w - 12f, w.h - 12f))
            // Flowing molten streaks
            val flow = (timeSec * 36f) % 64f
            var lx = w.x + 12f + flow
            while (lx < w.x + w.w - 28f) {
                drawRect(Color(0xFFFDE047).copy(alpha = 0.45f + pulse * 0.25f), Offset(lx, w.y + 16f), Size(32f, 12f))
                drawRect(Color(0xFFFBBF24).copy(alpha = 0.35f + pulse * 0.2f), Offset(lx - 18f, w.y + w.h - 32f), Size(24f, 10f))
                lx += 88f
            }
        }
        2 -> { // Tactical crate / cargo container
            drawRect(Color.Black.copy(alpha = 0.45f), Offset(w.x + 6f, w.y + 8f), Size(w.w, w.h))
            drawRect(Color(0xFF0B101A), Offset(w.x - 3f, w.y - 3f), Size(w.w + 6f, w.h + 6f))
            val bodyCol = when (map.id) {
                "cyber_city" -> Color(0xFF1D4ED8)
                "lava_core" -> Color(0xFF57534E)
                "frozen_citadel" -> Color(0xFF0369A1)
                "void_station" -> Color(0xFF4C1D95)
                "shadow_abyss" -> Color(0xFF4A044E)
                else -> Color(0xFF78350F)
            }
            val topCol = when (map.id) {
                "cyber_city" -> Color(0xFF38BDF8)
                "lava_core" -> Color(0xFFF97316)
                "frozen_citadel" -> Color(0xFFBAE6FD)
                "void_station" -> Color(0xFFD946EF)
                "shadow_abyss" -> Color(0xFFFF1744)
                else -> Color(0xFFB45309)
            }
            drawRect(bodyCol, Offset(w.x, w.y), Size(w.w, w.h))
            drawRect(topCol, Offset(w.x + 6f, w.y + 6f), Size(w.w - 12f, w.h - 12f))
            if (showDetail) {
                drawRect(Color(0xFF0B101A).copy(alpha = 0.35f), Offset(w.x + 6f, w.y + w.h / 2f - 3f), Size(w.w - 12f, 6f))
                drawRect(Color(0xFF0B101A).copy(alpha = 0.35f), Offset(w.x + w.w / 2f - 3f, w.y + 6f), Size(6f, w.h - 12f))
                // Corner rivets
                drawRect(Color.White.copy(alpha = 0.45f), Offset(w.x + 10f, w.y + 10f), Size(5f, 5f))
                drawRect(Color.White.copy(alpha = 0.45f), Offset(w.x + w.w - 15f, w.y + 10f), Size(5f, 5f))
            }
        }
        1 -> { // Reinforced biome pillar / server rack
            drawRect(Color.Black.copy(alpha = 0.5f), Offset(w.x + 10f, w.y + 12f), Size(w.w, w.h))
            drawRoundRect(Color(map.wallColor), Offset(w.x, w.y), Size(w.w, w.h), CornerRadius(8f))
            drawRoundRect(Color(map.wallTopColor), Offset(w.x, w.y), Size(w.w, 16f), CornerRadius(6f))
            drawRoundRect(Color(0xFF0B101A), Offset(w.x, w.y), Size(w.w, w.h), CornerRadius(8f), style = Stroke(4f))
            if (showDetail) {
                when (map.id) {
                    "cyber_city" -> {
                        // Blinking server rack LED strips
                        drawRect(Color(0xFF00E5FF).copy(alpha = 0.45f + pulse * 0.45f), Offset(w.x + 16f, w.y + 28f), Size(w.w - 32f, 8f))
                        drawRect(Color(0xFFA855F7).copy(alpha = 0.55f + (1f - pulse) * 0.35f), Offset(w.x + 16f, w.y + 46f), Size(w.w - 32f, 8f))
                    }
                    "lava_core" -> {
                        // Glowing molten fissure core inside obsidian pillar
                        drawRect(Color(0xFFFF6D00).copy(alpha = 0.7f + pulse * 0.25f), Offset(w.x + w.w / 2f - 8f, w.y + 24f), Size(16f, w.h - 42f))
                    }
                    "frozen_citadel" -> {
                        // Shimmering ice crystal facet
                        drawRect(Color(0xFFBAE6FD).copy(alpha = 0.55f + pulse * 0.30f), Offset(w.x + 18f, w.y + 26f), Size(w.w - 36f, w.h - 44f))
                    }
                    "void_station" -> {
                        // Warp reactor LED bars
                        drawRect(Color(0xFFD946EF).copy(alpha = 0.55f + pulse * 0.40f), Offset(w.x + 16f, w.y + 28f), Size(w.w - 32f, 9f))
                        drawRect(Color(0xFF00E5FF).copy(alpha = 0.55f + (1f - pulse) * 0.35f), Offset(w.x + 16f, w.y + 48f), Size(w.w - 32f, 9f))
                    }
                    "shadow_abyss" -> {
                        // Pulsing crimson-violet core
                        drawRect(Color(0xFFFF1744).copy(alpha = 0.72f + pulse * 0.25f), Offset(w.x + w.w / 2f - 10f, w.y + 24f), Size(20f, w.h - 44f))
                    }
                    else -> {
                        // Carved temple stone inset
                        drawRect(Color(0xFF1E293B).copy(alpha = 0.55f), Offset(w.x + 14f, w.y + 26f), Size(w.w - 28f, w.h - 40f), style = Stroke(4f))
                        drawRect(Color(0xFF22C55E).copy(alpha = 0.35f), Offset(w.x + 10f, w.y + w.h - 16f), Size(22f, 8f))
                    }
                }
            }
        }
        else -> { // Stone/Steel architectural wall with bricks & top bevel
            drawRect(Color.Black.copy(alpha = 0.48f), Offset(w.x + 8f, w.y + 12f), Size(w.w, w.h))
            drawRect(Color(map.wallColor), Offset(w.x, w.y), Size(w.w, w.h))
            drawRect(Color(map.wallTopColor), Offset(w.x, w.y), Size(w.w, 14f))
            if (showDetail) {
                if (w.w >= w.h) {
                    var bx = w.x + 40f
                    while (bx < w.x + w.w - 10f) {
                        drawRect(Color.Black.copy(alpha = 0.24f), Offset(bx, w.y + 14f), Size(3f, w.h - 14f))
                        bx += 40f
                    }
                } else {
                    var by = w.y + 40f
                    while (by < w.y + w.h - 10f) {
                        drawRect(Color.Black.copy(alpha = 0.24f), Offset(w.x, by), Size(w.w, 3f))
                        by += 40f
                    }
                }
                if (map.id == "ruins") {
                    drawRect(Color(0xFF16A34A).copy(alpha = 0.38f), Offset(w.x + 8f, w.y), Size(min(36f, w.w - 12f), 8f))
                }
            }
            drawRect(Color(0xFF0B101A), Offset(w.x, w.y), Size(w.w, w.h), style = Stroke(3.5f))
        }
    }
}
