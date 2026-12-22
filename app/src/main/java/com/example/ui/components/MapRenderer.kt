package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.model.DecorKind
import com.example.data.model.GameMapDef
import com.example.data.model.MapDecor
import com.example.data.model.MapRoad
import com.example.data.model.WallRect
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Gritty retro top-down zombie-survival terrain renderer backed by cached pixel-art
 * ImageBitmap textures (WorldTextures) rendered with FilterQuality.None.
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
    val tile = 96f
    val groundTex = WorldTextures.groundForMap(map.id)

    val maxTileIdx = floor(map.worldSize / tile).toInt()
    val startCol = max(0, floor(minX / tile).toInt())
    val endCol = min(maxTileIdx, floor(maxX / tile).toInt() + 1)
    val startRow = max(0, floor(minY / tile).toInt())
    val endRow = min(maxTileIdx, floor(maxY / tile).toInt() + 1)
    val showMicroDetail = zoom >= 0.44f

    // 1. Viewport-culled pixel-art ground tiles (1 GPU blit per visible tile)
    val tileInt = tile.roundToInt() + 1
    for (row in startRow..endRow) {
        val ty = (row * tile).roundToInt()
        for (col in startCol..endCol) {
            val tx = (col * tile).roundToInt()
            drawImage(
                image = groundTex,
                dstOffset = IntOffset(tx, ty),
                dstSize = IntSize(tileInt, tileInt),
                filterQuality = FilterQuality.None
            )
        }
    }

    // 2. Textured cobblestone paths, asphalt roads & concrete curbs
    map.roads.forEach { road ->
        if (road.x + road.w < minX || road.x > maxX || road.y + road.h < minY || road.y > maxY) return@forEach
        drawMapRoad(road, map.id, showMicroDetail, minX, maxX, minY, maxY)
    }

    // 3. Textured survival decorations & street props (trees, wrecks, barriers, lanterns, pads)
    map.decors.forEachIndexed { idx, d ->
        val pad = max(d.w, d.h) * 1.15f + 72f
        if (d.x + pad < minX || d.x - pad > maxX || d.y + pad < minY || d.y - pad > maxY) return@forEachIndexed
        drawMapDecor(d, idx, map.accentColor, pulse, showMicroDetail)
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

    // 5. Textured 2.5D survival buildings, walls, pillars, crates & animated molten lava
    map.walls.forEachIndexed { idx, w ->
        if (w.x + w.w + 30f < minX || w.x - 20f > maxX || w.y + w.h + 30f < minY || w.y - 20f > maxY) return@forEachIndexed
        drawDetailedWall(w, idx, minX, maxX, minY, maxY, pulse, timeSec, showMicroDetail)
    }
}

private fun DrawScope.drawTiledTex(
    tex: ImageBitmap,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    tilePx: Float,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float
) {
    val visX0 = max(x, minX)
    val visY0 = max(y, minY)
    val visX1 = min(x + w, maxX)
    val visY1 = min(y + h, maxY)
    if (visX1 <= visX0 || visY1 <= visY0) return

    val startRow = floor((visY0 - y) / tilePx).toInt().coerceAtLeast(0)
    val endRow = floor((visY1 - y) / tilePx).toInt().coerceAtLeast(0)
    val startCol = floor((visX0 - x) / tilePx).toInt().coerceAtLeast(0)
    val endCol = floor((visX1 - x) / tilePx).toInt().coerceAtLeast(0)

    for (row in startRow..endRow) {
        val dy = y + row * tilePx
        val dh = min(tilePx, y + h - dy)
        if (dh <= 0.5f) continue
        val srcH = ((dh / tilePx) * tex.height).roundToInt().coerceIn(1, tex.height)
        for (col in startCol..endCol) {
            val dx = x + col * tilePx
            val dw = min(tilePx, x + w - dx)
            if (dw <= 0.5f) continue
            val srcW = ((dw / tilePx) * tex.width).roundToInt().coerceIn(1, tex.width)
            drawImage(
                image = tex,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(srcW, srcH),
                dstOffset = IntOffset(dx.roundToInt(), dy.roundToInt()),
                dstSize = IntSize(dw.roundToInt() + 1, dh.roundToInt() + 1),
                filterQuality = FilterQuality.None
            )
        }
    }
}

private fun DrawScope.drawMapRoad(
    road: MapRoad,
    mapId: String,
    showDetail: Boolean,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float
) {
    val tex = if (mapId == "ruins" || mapId == "survival_arena") WorldTextures.cobbleRoad else WorldTextures.asphaltRoad
    drawRect(Color.Black.copy(alpha = 0.35f), Offset(road.x - 4f, road.y - 4f), Size(road.w + 8f, road.h + 8f))
    drawTiledTex(tex, road.x, road.y, road.w, road.h, tilePx = 64f, minX, maxX, minY, maxY)
    drawRect(Color(0xFF6B7280).copy(alpha = 0.65f), Offset(road.x, road.y), Size(road.w, road.h), style = Stroke(5f))

    if (showDetail && road.dashed) {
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
    showDetail: Boolean
) {
    when (d.kind) {
        DecorKind.GRASS_TUFT -> drawSurvivalTree(d.x, d.y, idx)
        DecorKind.RUBBLE -> {
            if (idx % 2 == 0) drawRoadBarrier(d.x, d.y)
            else drawWreckedCar(d.x, d.y, idx)
        }
        DecorKind.TORCH, DecorKind.STREET_LAMP -> {
            val glowR = 108f + pulse * 12f
            drawCircle(Color(0xFFFFA726).copy(alpha = 0.08f), radius = glowR, center = Offset(d.x, d.y))
            drawCircle(Color(0xFFFFD180).copy(alpha = 0.14f), radius = glowR * 0.56f, center = Offset(d.x, d.y))
            drawImage(
                image = WorldTextures.streetLamp,
                dstOffset = IntOffset((d.x - 14f).roundToInt(), (d.y - 14f).roundToInt()),
                dstSize = IntSize(28, 28),
                filterQuality = FilterQuality.None
            )
            drawCircle(Color(0xFFFFF8E1), 3.2f + pulse * 1.1f, Offset(d.x, d.y))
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
            drawCircle(Color.Black.copy(alpha = 0.55f), r + 6f, Offset(d.x + 5f, d.y + 8f))
            drawImage(
                image = WorldTextures.fountain,
                dstOffset = IntOffset((d.x - r).roundToInt(), (d.y - r).roundToInt()),
                dstSize = IntSize((r * 2f).roundToInt(), (r * 2f).roundToInt()),
                filterQuality = FilterQuality.None
            )
            drawCircle(Color(0xFF67E8F9).copy(alpha = 0.25f + pulse * 0.18f), r * (0.36f + pulse * 0.08f), Offset(d.x, d.y), style = Stroke(3f))
        }
        DecorKind.HELIPAD -> {
            val r = d.w / 2f
            drawImage(
                image = WorldTextures.helipad,
                dstOffset = IntOffset((d.x - r).roundToInt(), (d.y - r).roundToInt()),
                dstSize = IntSize((r * 2f).roundToInt(), (r * 2f).roundToInt()),
                filterQuality = FilterQuality.None
            )
        }
        DecorKind.HAZARD_PAD -> {
            val r = d.w / 2f
            drawImage(
                image = WorldTextures.hazardPad,
                dstOffset = IntOffset((d.x - r).roundToInt(), (d.y - r).roundToInt()),
                dstSize = IntSize((r * 2f).roundToInt(), (r * 2f).roundToInt()),
                filterQuality = FilterQuality.None
            )
        }
        DecorKind.CRACK -> {
            drawRect(Color.Black.copy(alpha = 0.34f), Offset(d.x - 20f, d.y), Size(26f, 4f))
            drawRect(Color.Black.copy(alpha = 0.32f), Offset(d.x + 4f, d.y - 10f), Size(4f, 24f))
            drawRect(Color(0xFF4B5563).copy(alpha = 0.30f), Offset(d.x - 8f, d.y + 4f), Size(18f, 3f))
        }
        DecorKind.VENT_GRATE -> {
            drawImage(
                image = WorldTextures.ventGrate,
                dstOffset = IntOffset((d.x - d.w / 2f).roundToInt(), (d.y - d.h / 2f).roundToInt()),
                dstSize = IntSize(d.w.roundToInt(), d.h.roundToInt()),
                filterQuality = FilterQuality.None
            )
            drawRect(Color(accentHex).copy(alpha = 0.25f), Offset(d.x - d.w / 2f, d.y - d.h / 2f), Size(d.w, d.h), style = Stroke(2f))
        }
        DecorKind.MAGMA_VENT -> {
            drawCircle(Color(0xFFFF6D00).copy(alpha = 0.14f), radius = d.w * 0.88f, center = Offset(d.x, d.y))
            drawCircle(Color(0xFFFF6D00).copy(alpha = 0.22f), radius = d.w * 0.62f, center = Offset(d.x, d.y))
            drawImage(
                image = WorldTextures.lavaTile,
                dstOffset = IntOffset((d.x - d.w * 0.36f).roundToInt(), (d.y - d.w * 0.36f).roundToInt()),
                dstSize = IntSize((d.w * 0.72f).roundToInt(), (d.w * 0.72f).roundToInt()),
                filterQuality = FilterQuality.None
            )
            drawCircle(Color(0xFF1C1917), d.w * 0.38f, Offset(d.x, d.y), style = Stroke(6f))
            drawCircle(Color(0xFFFDE047), d.w * (0.12f + pulse * 0.04f), Offset(d.x, d.y))
        }
        DecorKind.BRIDGE_GRATE -> {
            drawImage(
                image = WorldTextures.ventGrate,
                dstOffset = IntOffset(d.x.roundToInt(), d.y.roundToInt()),
                dstSize = IntSize(d.w.roundToInt(), d.h.roundToInt()),
                filterQuality = FilterQuality.None
            )
            drawRect(Color(0xFF9A3412).copy(alpha = 0.75f), Offset(d.x, d.y), Size(d.w, 8f))
            drawRect(Color(0xFF9A3412).copy(alpha = 0.75f), Offset(d.x, d.y + d.h - 8f), Size(d.w, 8f))
        }
    }
}

private fun DrawScope.drawSurvivalTree(x: Float, y: Float, seed: Int) {
    val scale = if (seed % 3 == 0) 1.15f else 0.94f
    val sz = (88f * scale).roundToInt()
    drawOval(Color.Black.copy(alpha = 0.56f), Offset(x - 32f * scale, y + 6f * scale), Size(64f * scale, 26f * scale))
    drawImage(
        image = WorldTextures.survivalTree,
        dstOffset = IntOffset((x - sz / 2f).roundToInt(), (y - sz * 0.66f).roundToInt()),
        dstSize = IntSize(sz, sz),
        filterQuality = FilterQuality.None
    )
}

private fun DrawScope.drawRoadBarrier(x: Float, y: Float) {
    drawRect(Color.Black.copy(alpha = 0.45f), Offset(x - 24f, y + 8f), Size(50f, 10f))
    drawImage(
        image = WorldTextures.roadBarrier,
        dstOffset = IntOffset((x - 28f).roundToInt(), (y - 18f).roundToInt()),
        dstSize = IntSize(56, 30),
        filterQuality = FilterQuality.None
    )
}

private fun DrawScope.drawWreckedCar(x: Float, y: Float, seed: Int) {
    val tex = if (seed % 4 == 1) WorldTextures.wreckedCarOlive else WorldTextures.wreckedCarSlate
    drawRect(Color.Black.copy(alpha = 0.52f), Offset(x - 38f, y - 14f), Size(82f, 44f))
    drawImage(
        image = tex,
        dstOffset = IntOffset((x - 44f).roundToInt(), (y - 25f).roundToInt()),
        dstSize = IntSize(88, 50),
        filterQuality = FilterQuality.None
    )
}

private fun DrawScope.drawDetailedWall(
    w: WallRect,
    idx: Int,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float,
    pulse: Float,
    timeSec: Float,
    showDetail: Boolean
) {
    when (w.kind) {
        3 -> { // Animated molten lava channel with pixel texture
            drawRect(Color(0xFF431407), Offset(w.x - 5f, w.y - 5f), Size(w.w + 10f, w.h + 10f))
            val drift = (timeSec * 22f) % 64f
            drawTiledTex(WorldTextures.lavaTile, w.x - drift * 0.0f, w.y, w.w, w.h, tilePx = 64f, minX, maxX, minY, maxY)
            drawRect(Color(0xFFFDE047).copy(alpha = 0.14f + pulse * 0.12f), Offset(w.x, w.y), Size(w.w, w.h))
        }
        2 -> { // Textured wooden/steel military supply crate
            drawRect(Color.Black.copy(alpha = 0.55f), Offset(w.x + 7f, w.y + 9f), Size(w.w, w.h))
            val tex = if (idx % 2 == 0) WorldTextures.crateWood else WorldTextures.crateSteel
            drawImage(
                image = tex,
                dstOffset = IntOffset(w.x.roundToInt(), w.y.roundToInt()),
                dstSize = IntSize(w.w.roundToInt(), w.h.roundToInt()),
                filterQuality = FilterQuality.None
            )
        }
        1 -> { // Textured concrete pillar / ruined wall column
            drawRect(Color.Black.copy(alpha = 0.58f), Offset(w.x + 10f, w.y + 14f), Size(w.w, w.h))
            drawImage(
                image = WorldTextures.concretePillar,
                dstOffset = IntOffset(w.x.roundToInt(), w.y.roundToInt()),
                dstSize = IntSize(w.w.roundToInt(), w.h.roundToInt()),
                filterQuality = FilterQuality.None
            )
        }
        else -> { // 2.5D abandoned building: textured checkered roof + brick facade + barred windows + door!
            drawRect(Color.Black.copy(alpha = 0.55f), Offset(w.x + 10f, w.y + 14f), Size(w.w, w.h))
            val roofH = min(24f, w.h * 0.42f)
            // South-facing brick wall texture
            drawTiledTex(WorldTextures.brickWall, w.x, w.y + roofH, w.w, w.h - roofH, tilePx = 48f, minX, maxX, minY, maxY)
            // Checkered slate roof texture
            drawTiledTex(WorldTextures.roofCheckered, w.x, w.y, w.w, roofH, tilePx = 40f, minX, maxX, minY, maxY)
            // Barred windows & wooden door on wide buildings
            if (showDetail && w.w >= 120f && w.h >= 44f) {
                val winY = w.y + roofH + (w.h - roofH - 18f) / 2f
                var wx = w.x + 28f
                while (wx + 32f < w.x + w.w - 20f) {
                    if (idx % 3 == 0 && wx > w.x + 70f && wx < w.x + 130f) {
                        drawRect(Color(0xFF111315), Offset(wx - 2f, winY - 2f), Size(28f, 24f))
                        drawRect(Color(0xFF5C3A21), Offset(wx, winY), Size(24f, 22f))
                        drawRect(Color(0xFF3E2614), Offset(wx + 11f, winY), Size(2f, 22f))
                        drawRect(Color(0xFFD9A326), Offset(wx + 14f, winY + 10f), Size(3f, 3f))
                    } else {
                        drawRect(Color(0xFF6B7280), Offset(wx - 2f, winY - 2f), Size(24f, 20f))
                        drawRect(Color(0xFF181A1C), Offset(wx, winY), Size(20f, 16f))
                        drawRect(Color(0xFF4B5563), Offset(wx + 9f, winY), Size(2f, 16f))
                        drawRect(Color(0xFF4B5563), Offset(wx, winY + 7f), Size(20f, 2f))
                    }
                    wx += 76f
                }
            }
            // Crisp dark architectural outline & roof bevel
            drawRect(Color(0xFF111315), Offset(w.x, w.y), Size(w.w, w.h), style = Stroke(3.5f))
            drawLine(Color(0xFF9CA3AF).copy(alpha = 0.45f), Offset(w.x, w.y + roofH), Offset(w.x + w.w, w.y + roofH), strokeWidth = 2f)
        }
    }
}
