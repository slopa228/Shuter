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
 * Gritty retro top-down zombie-survival terrain renderer with dusk olive grass,
 * cobblestone footpaths, 2.5D buildings with barred windows & checkered roofs,
 * leafy trees with deep shadows, wrecked cars, road barriers, and warm lanterns.
 * Strictly viewport-culled for locked 60 FPS on phones.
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
    val (floorA, floorB) = when (map.id) {
        "ruins", "survival_arena" -> Color(0xFF3A4424) to Color(0xFF333D20) // Gritty dusk olive grass
        "cyber_city" -> Color(0xFF282C30) to Color(0xFF23272B) // Dark rainy asphalt
        "lava_core" -> Color(0xFF34221C) to Color(0xFF2B1C17) // Charred ash earth
        "frozen_citadel" -> Color(0xFF36454F) to Color(0xFF2F3D46) // Dirty winter frost
        "void_station" -> Color(0xFF252430) to Color(0xFF1F1E28) // Aged dark bunker deck
        "shadow_abyss" -> Color(0xFF231C24) to Color(0xFF1D161E) // Cursed graveyard earth
        else -> Color(map.floorColor) to Color(map.floorAltColor)
    }

    val maxTileIdx = (map.worldSize / tile).toInt() - 1
    val startCol = max(0, floor(minX / tile).toInt())
    val endCol = min(maxTileIdx, floor(maxX / tile).toInt() + 1)
    val startRow = max(0, floor(minY / tile).toInt())
    val endRow = min(maxTileIdx, floor(maxY / tile).toInt() + 1)
    val showMicroDetail = zoom >= 0.44f

    // 1. Viewport-culled gritty pixel-textured ground tiles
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
                    "ruins", "survival_arena" -> {
                        // Subtle pixel grass blade tufts & dark moss grain (reference survival vibe)
                        val bx1 = tx + 8f + (hash % 24)
                        val by1 = ty + 10f + ((hash / 5) % 22)
                        drawRect(Color(0xFF4A582D).copy(alpha = 0.72f), Offset(bx1, by1), Size(3f, 7f))
                        drawRect(Color(0xFF262E17).copy(alpha = 0.65f), Offset(bx1 + 4f, by1 + 2f), Size(3f, 6f))
                        val bx2 = tx + 42f + ((hash / 11) % 26)
                        val by2 = ty + 40f + ((hash / 17) % 28)
                        drawRect(Color(0xFF4F5E31).copy(alpha = 0.68f), Offset(bx2, by2), Size(3f, 8f))
                        drawRect(Color(0xFF262E17).copy(alpha = 0.58f), Offset(bx2 - 4f, by2 + 3f), Size(3f, 5f))
                        if (hash % 4 == 0) {
                            drawRect(Color(0xFF564733).copy(alpha = 0.34f), Offset(tx + 18f, ty + 50f), Size(22f, 12f))
                        }
                        if (hash % 6 == 0) {
                            drawRect(Color(0xFF6B705C).copy(alpha = 0.40f), Offset(tx + 56f, ty + 18f), Size(6f, 5f))
                        }
                    }
                    "cyber_city" -> {
                        drawRect(Color.Black.copy(alpha = 0.24f), Offset(tx, ty), Size(tile, 2f))
                        drawRect(Color.Black.copy(alpha = 0.24f), Offset(tx, ty), Size(2f, tile))
                        if (hash % 4 == 0) {
                            drawRect(Color(0xFF3E454C).copy(alpha = 0.45f), Offset(tx + 14f + (hash % 32), ty + 20f), Size(16f, 4f))
                        }
                        if (hash % 7 == 0) {
                            drawRect(Color(0xFF14171A).copy(alpha = 0.5f), Offset(tx + 34f, ty + 44f), Size(18f, 10f))
                        }
                    }
                    "lava_core" -> {
                        drawRect(Color.Black.copy(alpha = 0.28f), Offset(tx, ty), Size(tile, 2f))
                        if (hash % 5 == 0) {
                            drawRect(Color(0xFFB45309).copy(alpha = 0.22f + pulse * 0.12f), Offset(tx + 10f + (hash % 30), ty + 22f), Size(24f, 4f))
                            drawRect(Color(0xFFF59E0B).copy(alpha = 0.18f + pulse * 0.10f), Offset(tx + 16f + (hash % 26), ty + 22f), Size(8f, 2.5f))
                        }
                    }
                    "frozen_citadel" -> {
                        drawRect(Color(0xFF1E293B).copy(alpha = 0.26f), Offset(tx, ty), Size(tile, 2f))
                        if (hash % 4 == 0) {
                            drawRect(Color(0xFF94A3B8).copy(alpha = 0.25f), Offset(tx + 12f + (hash % 34), ty + 16f), Size(20f, 6f))
                        }
                    }
                    else -> {
                        drawRect(Color.Black.copy(alpha = 0.26f), Offset(tx, ty), Size(tile, 2f))
                        drawRect(Color.Black.copy(alpha = 0.26f), Offset(tx, ty), Size(2f, tile))
                        if (hash % 5 == 0) {
                            drawRect(Color(0xFF4B5563).copy(alpha = 0.25f), Offset(tx + 24f, ty + 28f), Size(16f, 8f))
                        }
                    }
                }
            }
        }
    }

    // 2. Dark cobblestone paths, asphalt roads & concrete curbs
    map.roads.forEach { road ->
        if (road.x + road.w < minX || road.x > maxX || road.y + road.h < minY || road.y > maxY) return@forEach
        drawMapRoad(road, map.id, showMicroDetail, minX, maxX, minY, maxY, zoom)
    }

    // 3. Survival decorations & street props (trees, wrecks, barriers, lanterns)
    map.decors.forEachIndexed { idx, d ->
        val pad = max(d.w, d.h) * 1.15f + 72f
        if (d.x + pad < minX || d.x - pad > maxX || d.y + pad < minY || d.y - pad > maxY) return@forEachIndexed
        drawMapDecor(d, idx, map.accentColor, pulse, timeSec, showMicroDetail)
    }

    // 4. Perimeter concrete/iron fence wall
    drawRect(
        color = Color(0xFF1F2421),
        topLeft = Offset(-12f, -12f),
        size = Size(map.worldSize + 24f, map.worldSize + 24f),
        style = Stroke(24f)
    )
    drawRect(
        color = Color(0xFF4B5563).copy(alpha = 0.72f),
        topLeft = Offset.Zero,
        size = Size(map.worldSize, map.worldSize),
        style = Stroke(6f)
    )

    // 5. 2.5D survival buildings, walls, crates & glowing lava channels
    map.walls.forEachIndexed { idx, w ->
        if (w.x + w.w + 30f < minX || w.x - 20f > maxX || w.y + w.h + 30f < minY || w.y - 20f > maxY) return@forEachIndexed
        drawDetailedWall(w, idx, map, pulse, timeSec, showMicroDetail)
    }
}

private fun DrawScope.drawMapRoad(
    road: MapRoad,
    mapId: String,
    showDetail: Boolean,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float,
    zoom: Float
) {
    val roadBase = if (mapId == "ruins" || mapId == "survival_arena") Color(0xFF4A423A) else Color(0xFF33363A)
    val curbCol = Color(0xFF6B7280)
    drawRect(Color.Black.copy(alpha = 0.35f), Offset(road.x - 4f, road.y - 4f), Size(road.w + 8f, road.h + 8f))
    drawRect(roadBase, Offset(road.x, road.y), Size(road.w, road.h))
    drawRect(curbCol.copy(alpha = 0.65f), Offset(road.x, road.y), Size(road.w, road.h), style = Stroke(5f))

    if (showDetail && (mapId == "ruins" || mapId == "survival_arena")) {
        // Viewport-culled gritty cobblestone brick pattern (huge GPU savings!)
        val stepX = 36f
        val stepY = 24f
        val visStartY = max(road.y + 4f, floor((minY - road.y) / stepY) * stepY + road.y + 4f)
        val visEndY = min(road.y + road.h - 14f, maxY)
        val drawStroke = zoom >= 0.72f
        val brickCol = Color(0xFF5D5348).copy(alpha = 0.45f)
        val borderCol = Color.Black.copy(alpha = 0.22f)
        var py = visStartY
        var rowIdx = ((visStartY - road.y) / stepY).toInt()
        while (py < visEndY) {
            val rowOff = if (rowIdx % 2 == 0) 4f else 22f
            val visStartX = max(road.x + rowOff, floor((minX - road.x) / stepX) * stepX + road.x + rowOff)
            val visEndX = min(road.x + road.w - 22f, maxX)
            var px = visStartX
            while (px < visEndX) {
                drawRect(brickCol, Offset(px, py), Size(26f, 16f))
                if (drawStroke) {
                    drawRect(borderCol, Offset(px, py), Size(26f, 16f), style = Stroke(1f))
                }
                px += stepX
            }
            py += stepY
            rowIdx++
        }
    } else if (showDetail && road.dashed) {
        val isHorizontal = road.w > road.h
        if (isHorizontal) {
            val cy = road.y + road.h / 2f
            var px = road.x + 28f
            while (px + 42f < road.x + road.w) {
                drawRect(Color(0xFFD1B16A).copy(alpha = 0.55f), Offset(px, cy - 3f), Size(42f, 6f))
                px += 86f
            }
        } else {
            val cx = road.x + road.w / 2f
            var py = road.y + 28f
            while (py + 42f < road.y + road.h) {
                drawRect(Color(0xFFD1B16A).copy(alpha = 0.55f), Offset(cx - 3f, py), Size(6f, 42f))
                py += 86f
            }
        }
    }
}

private fun DrawScope.drawMapDecor(
    d: MapDecor,
    idx: Int,
    accentHex: Long,
    pulse: Float,
    timeSec: Float,
    showDetail: Boolean
) {
    when (d.kind) {
        DecorKind.GRASS_TUFT -> drawSurvivalTree(d.x, d.y, idx, showDetail)
        DecorKind.RUBBLE -> {
            if (idx % 2 == 0) drawRoadBarrier(d.x, d.y)
            else drawWreckedCar(d.x, d.y, idx)
        }
        DecorKind.TORCH, DecorKind.STREET_LAMP -> {
            // Zero-allocation layered warm dusk glow pool (replaces per-frame radialGradient shader)
            val glowR = 108f + pulse * 12f
            drawCircle(Color(0xFFFFA726).copy(alpha = 0.08f), radius = glowR, center = Offset(d.x, d.y))
            drawCircle(Color(0xFFFFD180).copy(alpha = 0.14f), radius = glowR * 0.56f, center = Offset(d.x, d.y))
            drawRect(Color(0xFF14171A), Offset(d.x - 10f, d.y - 10f), Size(20f, 20f))
            drawRect(Color(0xFF4B5563), Offset(d.x - 8f, d.y - 8f), Size(16f, 16f))
            drawCircle(Color(0xFFFFB74D), 6.5f + pulse * 1.2f, Offset(d.x, d.y))
            drawCircle(Color(0xFFFFF8E1), 3.2f, Offset(d.x, d.y))
        }
        DecorKind.RUNE_CIRCLE -> {
            val r = d.w / 2f
            drawCircle(Color(0xFF2B2D2A).copy(alpha = 0.65f), r, Offset(d.x, d.y))
            drawCircle(Color(0xFF991B1B).copy(alpha = 0.45f), r, Offset(d.x, d.y), style = Stroke(5f))
            drawCircle(Color(0xFFB45309).copy(alpha = 0.35f + pulse * 0.15f), r * 0.72f, Offset(d.x, d.y), style = Stroke(3f))
            if (showDetail) {
                for (i in 0 until 8) {
                    val a = i * (Math.PI / 4.0)
                    val rx = d.x + cos(a).toFloat() * (r * 0.85f)
                    val ry = d.y + sin(a).toFloat() * (r * 0.85f)
                    drawRect(Color(0xFFD6D3D1).copy(alpha = 0.45f), Offset(rx - 4f, ry - 4f), Size(8f, 8f))
                }
            }
        }
        DecorKind.FOUNTAIN -> {
            val r = d.w / 2f
            drawCircle(Color.Black.copy(alpha = 0.55f), r + 8f, Offset(d.x + 5f, d.y + 8f))
            drawCircle(Color(0xFF4B5563), r, Offset(d.x, d.y))
            drawCircle(Color(0xFF2A3B38), r * 0.78f, Offset(d.x, d.y))
            drawCircle(Color(0xFF4D6B65).copy(alpha = 0.55f + pulse * 0.2f), r * (0.42f + pulse * 0.1f), Offset(d.x, d.y), style = Stroke(4f))
            drawCircle(Color(0xFF6B7280), r * 0.22f, Offset(d.x, d.y))
        }
        DecorKind.HELIPAD -> {
            val r = d.w / 2f
            drawCircle(Color(0xFF25282B), r, Offset(d.x, d.y))
            drawCircle(Color(0xFFD9A326).copy(alpha = 0.72f), r - 8f, Offset(d.x, d.y), style = Stroke(7f))
            val bar = r * 0.48f
            drawRect(Color(0xFFD9A326).copy(alpha = 0.75f), Offset(d.x - bar * 0.75f, d.y - bar), Size(16f, bar * 2f))
            drawRect(Color(0xFFD9A326).copy(alpha = 0.75f), Offset(d.x + bar * 0.75f - 16f, d.y - bar), Size(16f, bar * 2f))
            drawRect(Color(0xFFD9A326).copy(alpha = 0.75f), Offset(d.x - bar * 0.75f, d.y - 8f), Size(bar * 1.5f, 16f))
        }
        DecorKind.HAZARD_PAD -> {
            val r = d.w / 2f
            drawCircle(Color(0xFF7F1D1D).copy(alpha = 0.20f + pulse * 0.10f), r, Offset(d.x, d.y))
            drawCircle(Color(0xFFEA580C).copy(alpha = 0.65f), r, Offset(d.x, d.y), style = Stroke(6f))
            drawRect(Color(0xFF1F2937), Offset(d.x - 16f, d.y - 16f), Size(32f, 32f))
            drawRect(Color(0xFFF59E0B).copy(alpha = 0.65f), Offset(d.x - 12f, d.y - 12f), Size(24f, 24f), style = Stroke(2.5f))
        }
        DecorKind.CRACK -> {
            drawRect(Color.Black.copy(alpha = 0.34f), Offset(d.x - 20f, d.y), Size(26f, 4f))
            drawRect(Color.Black.copy(alpha = 0.32f), Offset(d.x + 4f, d.y - 10f), Size(4f, 24f))
            drawRect(Color(0xFF4B5563).copy(alpha = 0.30f), Offset(d.x - 8f, d.y + 4f), Size(18f, 3f))
        }
        DecorKind.VENT_GRATE -> {
            drawRect(Color(0xFF111315), Offset(d.x - d.w / 2f, d.y - d.h / 2f), Size(d.w, d.h))
            var gy = d.y - d.h / 2f + 10f
            while (gy < d.y + d.h / 2f - 8f) {
                drawRect(Color(0xFF3F454A), Offset(d.x - d.w / 2f + 8f, gy), Size(d.w - 16f, 6f))
                gy += 14f
            }
            drawRect(Color(accentHex).copy(alpha = 0.25f), Offset(d.x - d.w / 2f, d.y - d.h / 2f), Size(d.w, d.h), style = Stroke(2.5f))
        }
        DecorKind.MAGMA_VENT -> {
            drawCircle(Color(0xFFFF6D00).copy(alpha = 0.14f), radius = d.w * 0.88f, center = Offset(d.x, d.y))
            drawCircle(Color(0xFFFF6D00).copy(alpha = 0.22f), radius = d.w * 0.62f, center = Offset(d.x, d.y))
            drawCircle(Color(0xFF1C1917), d.w * 0.48f, Offset(d.x, d.y))
            drawCircle(Color(0xFFEA580C), d.w * (0.30f + pulse * 0.06f), Offset(d.x, d.y))
            drawCircle(Color(0xFFFDE047), d.w * (0.12f + pulse * 0.04f), Offset(d.x, d.y))
        }
        DecorKind.BRIDGE_GRATE -> {
            drawRect(Color(0xFF262A2E), Offset(d.x, d.y), Size(d.w, d.h))
            drawRect(Color(0xFF9A3412).copy(alpha = 0.72f), Offset(d.x, d.y), Size(d.w, 8f))
            drawRect(Color(0xFF9A3412).copy(alpha = 0.72f), Offset(d.x, d.y + d.h - 8f), Size(d.w, 8f))
            var gx = d.x + 16f
            while (gx < d.x + d.w - 10f) {
                drawRect(Color(0xFF4B5563), Offset(gx, d.y + 12f), Size(10f, d.h - 24f))
                gx += 24f
            }
        }
    }
}

private fun DrawScope.drawSurvivalTree(x: Float, y: Float, seed: Int, showDetail: Boolean) {
    val scale = if (seed % 3 == 0) 1.15f else 0.94f
    // Deep crisp leaf shadow matching the reference art
    drawOval(Color.Black.copy(alpha = 0.56f), Offset(x - 30f * scale, y + 8f * scale), Size(62f * scale, 26f * scale))
    // Gnarled brown bark trunk
    drawRect(Color(0xFF1A120B), Offset(x - 9f * scale, y - 4f * scale), Size(18f * scale, 26f * scale))
    drawRect(Color(0xFF4A3728), Offset(x - 6f * scale, y - 4f * scale), Size(12f * scale, 24f * scale))
    // Layered dark-olive / moss-green foliage canopy
    drawCircle(Color(0xFF1F2612), 29f * scale, Offset(x, y - 16f * scale))
    drawCircle(Color(0xFF3E4A1E), 25f * scale, Offset(x - 3f * scale, y - 19f * scale))
    drawCircle(Color(0xFF536326), 19f * scale, Offset(x + 9f * scale, y - 22f * scale))
    drawCircle(Color(0xFF4D5C24), 17f * scale, Offset(x - 10f * scale, y - 20f * scale))
    if (showDetail) {
        drawCircle(Color(0xFF6A7D32), 11f * scale, Offset(x - 4f * scale, y - 26f * scale))
        drawRect(Color(0xFF7D913C).copy(alpha = 0.72f), Offset(x - 10f * scale, y - 31f * scale), Size(7f * scale, 6f * scale))
        drawRect(Color(0xFF7D913C).copy(alpha = 0.65f), Offset(x + 5f * scale, y - 27f * scale), Size(6f * scale, 5f * scale))
    }
}

private fun DrawScope.drawRoadBarrier(x: Float, y: Float) {
    // Ground shadow
    drawRect(Color.Black.copy(alpha = 0.45f), Offset(x - 24f, y + 6f), Size(50f, 10f))
    // Iron legs
    drawRect(Color(0xFF1F2421), Offset(x - 22f, y - 12f), Size(7f, 24f))
    drawRect(Color(0xFF1F2421), Offset(x + 15f, y - 12f), Size(7f, 24f))
    // Orange & white striped plank
    drawRect(Color(0xFF111315), Offset(x - 25f, y - 16f), Size(50f, 15f))
    drawRect(Color(0xFFD97706), Offset(x - 23f, y - 14f), Size(46f, 11f))
    var sx = x - 19f
    while (sx < x + 18f) {
        drawRect(Color(0xFFD6D3D1), Offset(sx, y - 14f), Size(6f, 11f))
        sx += 13f
    }
}

private fun DrawScope.drawWreckedCar(x: Float, y: Float, seed: Int) {
    val bodyCol = if (seed % 4 == 1) Color(0xFF3F4536) else Color(0xFF38424D)
    val darkCol = Color(0xFF1E2220)
    // Heavy shadow
    drawRoundRect(Color.Black.copy(alpha = 0.52f), Offset(x - 36f, y - 14f), Size(76f, 40f), CornerRadius(8f))
    // Outline & chassis
    drawRoundRect(Color(0xFF0E100F), Offset(x - 38f, y - 20f), Size(76f, 38f), CornerRadius(7f))
    drawRoundRect(bodyCol, Offset(x - 35f, y - 17f), Size(70f, 32f), CornerRadius(5f))
    // Crushed windshield & rear glass
    drawRect(darkCol, Offset(x - 20f, y - 13f), Size(14f, 24f))
    drawRect(darkCol, Offset(x + 10f, y - 13f), Size(12f, 24f))
    // Roof panel
    drawRect(bodyCol.copy(alpha = 0.85f), Offset(x - 6f, y - 12f), Size(16f, 22f))
    // Rust patch
    drawRect(Color(0xFF6B3410).copy(alpha = 0.55f), Offset(x - 32f, y - 6f), Size(10f, 10f))
    // Wheels
    drawRect(Color.Black, Offset(x - 28f, y - 23f), Size(12f, 4f))
    drawRect(Color.Black, Offset(x + 14f, y - 23f), Size(12f, 4f))
    drawRect(Color.Black, Offset(x - 28f, y + 17f), Size(12f, 4f))
    drawRect(Color.Black, Offset(x + 14f, y + 17f), Size(12f, 4f))
}

private fun DrawScope.drawDetailedWall(
    w: WallRect,
    idx: Int,
    map: GameMapDef,
    pulse: Float,
    timeSec: Float,
    showDetail: Boolean
) {
    when (w.kind) {
        3 -> { // Animated molten lava channel
            drawRect(Color(0xFF5C1D0B), Offset(w.x - 6f, w.y - 6f), Size(w.w + 12f, w.h + 12f))
            drawRect(Color(0xFFEA580C), Offset(w.x, w.y), Size(w.w, w.h))
            drawRect(Color(0xFFF97316), Offset(w.x + 6f, w.y + 6f), Size(w.w - 12f, w.h - 12f))
            val flow = (timeSec * 36f) % 64f
            var lx = w.x + 12f + flow
            while (lx < w.x + w.w - 28f) {
                drawRect(Color(0xFFFDE047).copy(alpha = 0.45f + pulse * 0.25f), Offset(lx, w.y + 16f), Size(32f, 12f))
                lx += 88f
            }
        }
        2 -> { // Gritty wooden/steel supply crate
            drawRect(Color.Black.copy(alpha = 0.55f), Offset(w.x + 7f, w.y + 9f), Size(w.w, w.h))
            drawRect(Color(0xFF0E100F), Offset(w.x - 3f, w.y - 3f), Size(w.w + 6f, w.h + 6f))
            val bodyCol = if (idx % 2 == 0) Color(0xFF543C29) else Color(0xFF3E4449)
            val topCol = if (idx % 2 == 0) Color(0xFF6E5038) else Color(0xFF535B61)
            drawRect(bodyCol, Offset(w.x, w.y), Size(w.w, w.h))
            drawRect(topCol, Offset(w.x + 5f, w.y + 5f), Size(w.w - 10f, w.h - 10f))
            if (showDetail) {
                drawRect(Color.Black.copy(alpha = 0.35f), Offset(w.x + 5f, w.y + w.h / 2f - 2.5f), Size(w.w - 10f, 5f))
                drawRect(Color.Black.copy(alpha = 0.35f), Offset(w.x + w.w / 2f - 2.5f, w.y + 5f), Size(5f, w.h - 10f))
                drawRect(Color(0xFF9CA3AF).copy(alpha = 0.5f), Offset(w.x + 8f, w.y + 8f), Size(4f, 4f))
                drawRect(Color(0xFF9CA3AF).copy(alpha = 0.5f), Offset(w.x + w.w - 12f, w.y + 8f), Size(4f, 4f))
            }
        }
        1 -> { // Gritty concrete pillar / ruined wall column
            drawRect(Color.Black.copy(alpha = 0.58f), Offset(w.x + 10f, w.y + 14f), Size(w.w, w.h))
            drawRoundRect(Color(0xFF3F3B36), Offset(w.x, w.y), Size(w.w, w.h), CornerRadius(4f))
            drawRoundRect(Color(0xFF5A5650), Offset(w.x, w.y), Size(w.w, min(20f, w.h * 0.32f)), CornerRadius(4f))
            drawRoundRect(Color(0xFF111315), Offset(w.x, w.y), Size(w.w, w.h), CornerRadius(4f), style = Stroke(4f))
            if (showDetail) {
                drawRect(Color.Black.copy(alpha = 0.28f), Offset(w.x + 12f, w.y + 28f), Size(w.w - 24f, w.h - 40f), style = Stroke(3f))
            }
        }
        else -> { // 2.5D abandoned building wall: checkered slate roof + facade + barred windows + door!
            drawRect(Color.Black.copy(alpha = 0.55f), Offset(w.x + 10f, w.y + 14f), Size(w.w, w.h))
            val roofH = min(22f, w.h * 0.42f)
            // South-facing grey-brown concrete facade
            drawRect(Color(0xFF423D36), Offset(w.x, w.y), Size(w.w, w.h))
            // Roof cap
            drawRect(Color(0xFF282B2E), Offset(w.x, w.y), Size(w.w, roofH))
            if (showDetail && w.w >= 110f && roofH >= 16f) {
                // Checkered tile roof strip (signature detail from reference screenshot!)
                var cx = w.x + 8f
                var toggle = false
                while (cx + 12f < w.x + w.w - 8f) {
                    drawRect(if (toggle) Color(0xFF52585E) else Color(0xFF1E2124), Offset(cx, w.y + 3f), Size(12f, roofH - 6f))
                    toggle = !toggle
                    cx += 12f
                }
            }
            // Barred windows & wooden door on wide buildings
            if (showDetail && w.w >= 120f && w.h >= 44f) {
                val winY = w.y + roofH + (w.h - roofH - 18f) / 2f
                var wx = w.x + 28f
                while (wx + 32f < w.x + w.w - 20f) {
                    if (idx % 3 == 0 && wx > w.x + 70f && wx < w.x + 130f) {
                        // Wooden double door
                        drawRect(Color(0xFF111315), Offset(wx - 2f, winY - 2f), Size(28f, 24f))
                        drawRect(Color(0xFF5C3A21), Offset(wx, winY), Size(24f, 22f))
                        drawRect(Color(0xFFD9A326), Offset(wx + 9f, winY + 10f), Size(3f, 3f))
                    } else {
                        // Dark barred window
                        drawRect(Color(0xFF6B7280), Offset(wx - 2f, winY - 2f), Size(24f, 20f))
                        drawRect(Color(0xFF181A1C), Offset(wx, winY), Size(20f, 16f))
                        drawRect(Color(0xFF4B5563), Offset(wx + 9f, winY), Size(2f, 16f))
                        drawRect(Color(0xFF4B5563), Offset(wx, winY + 7f), Size(20f, 2f))
                    }
                    wx += 76f
                }
            }
            // Crisp dark retro architectural outline
            drawRect(Color(0xFF111315), Offset(w.x, w.y), Size(w.w, w.h), style = Stroke(3.5f))
            drawLine(Color(0xFF9CA3AF).copy(alpha = 0.45f), Offset(w.x, w.y + roofH), Offset(w.x + w.w, w.y + roofH), strokeWidth = 2f)
        }
    }
}
