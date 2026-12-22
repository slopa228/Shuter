package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Retro pixel-art texture atlas generated once at startup (~3 ms total, <200 KB RAM)
 * and rendered with FilterQuality.None for razor-sharp gritty zombie-survival textures
 * at locked 60 FPS on phones.
 */
object WorldTextures {

    private fun makeTex(w: Int, h: Int, block: (px: IntArray, w: Int, h: Int) -> Unit): ImageBitmap {
        val pixels = IntArray(w * h)
        block(pixels, w, h)
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun hash(x: Int, y: Int, seed: Int = 0): Int {
        var n = x * 374761393 + y * 668265263 + seed * 1442695041
        n = (n xor (n ushr 13)) * 1274126177
        return (n xor (n ushr 16)) and 0x7FFFFFFF
    }

    private fun setPx(px: IntArray, w: Int, h: Int, x: Int, y: Int, color: Int) {
        if (x in 0 until w && y in 0 until h) px[y * w + x] = color
    }

    private fun fillRect(px: IntArray, w: Int, h: Int, x0: Int, y0: Int, rw: Int, rh: Int, color: Int) {
        for (yy in y0 until (y0 + rh)) {
            if (yy !in 0 until h) continue
            for (xx in x0 until (x0 + rw)) {
                if (xx in 0 until w) px[yy * w + xx] = color
            }
        }
    }

    private fun fillCircle(px: IntArray, w: Int, h: Int, cx: Float, cy: Float, r: Float, color: Int) {
        val r2 = r * r
        val minX = (cx - r - 1).toInt().coerceAtLeast(0)
        val maxX = (cx + r + 1).toInt().coerceAtMost(w - 1)
        val minY = (cy - r - 1).toInt().coerceAtLeast(0)
        val maxY = (cy + r + 1).toInt().coerceAtMost(h - 1)
        for (yy in minY..maxY) {
            for (xx in minX..maxX) {
                val dx = xx - cx
                val dy = yy - cy
                if (dx * dx + dy * dy <= r2) px[yy * w + xx] = color
            }
        }
    }

    private fun shade(color: Int, delta: Int): Int {
        val a = color ushr 24
        val r = ((color ushr 16) and 0xFF).plus(delta).coerceIn(0, 255)
        val g = ((color ushr 8) and 0xFF).plus(delta).coerceIn(0, 255)
        val b = (color and 0xFF).plus(delta).coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    // --- BIOME GROUND TILES (32x32 seamless) ---
    val grassGround: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            val baseA = 0xFF3A4524.toInt()
            val baseB = 0xFF333D20.toInt()
            val dark = 0xFF283018.toInt()
            val light = 0xFF4F5E30.toInt()
            val dirt = 0xFF4A3D2B.toInt()
            val pebble = 0xFF6B705C.toInt()
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = hash(x, y, 1) % 100
                    val c = when {
                        v < 8 -> light
                        v < 16 -> dark
                        v < 20 -> shade(baseA, 5)
                        v < 24 -> dirt
                        v == 25 -> pebble
                        ((x + y) and 1) == 0 -> baseA
                        else -> baseB
                    }
                    px[y * w + x] = c
                }
            }
            // Small grass tufts
            listOf(5 to 6, 18 to 11, 9 to 24, 25 to 21, 27 to 5).forEach { (tx, ty) ->
                setPx(px, w, h, tx, ty, dark)
                setPx(px, w, h, tx + 1, ty - 1, light)
                setPx(px, w, h, tx - 1, ty - 1, light)
            }
        }
    }

    val asphaltGround: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = hash(x, y, 2) % 100
                    px[y * w + x] = when {
                        y == 0 || x == 0 -> 0xFF1A1D20.toInt()
                        v < 10 -> 0xFF353B42.toInt()
                        v < 19 -> 0xFF1D2024.toInt()
                        else -> 0xFF272B2F.toInt()
                    }
                }
            }
            // Subtle asphalt crack
            for (i in 0..9) {
                setPx(px, w, h, 8 + i, 12 + (i / 3), 0xFF141619.toInt())
                setPx(px, w, h, 14 + (i / 2), 15 + i, 0xFF181B1E.toInt())
            }
        }
    }

    val ashGround: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = hash(x, y, 3) % 100
                    px[y * w + x] = when {
                        v < 14 -> 0xFF241713.toInt()
                        v < 24 -> 0xFF422C24.toInt()
                        else -> 0xFF32201A.toInt()
                    }
                }
            }
            // Glowing magma vein seam
            for (i in 0..10) {
                val vx = 6 + i * 2
                val vy = 10 + (sin(i * 0.9) * 3.0).toInt()
                setPx(px, w, h, vx, vy, 0xFF9A3412.toInt())
                if (i % 2 == 0) setPx(px, w, h, vx, vy + 1, 0xFFF59E0B.toInt())
            }
        }
    }

    val frostGround: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = hash(x, y, 4) % 100
                    px[y * w + x] = when {
                        y == 0 || x == 0 -> 0xFF25323A.toInt()
                        v < 12 -> 0xFF4C606D.toInt()
                        v < 20 -> 0xFF2B3942.toInt()
                        v == 21 -> 0xFF94A3B8.toInt()
                        else -> 0xFF364650.toInt()
                    }
                }
            }
        }
    }

    val bunkerGround: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = hash(x, y, 5) % 100
                    px[y * w + x] = when {
                        x == 0 || y == 0 || x == 16 || y == 16 -> 0xFF171620.toInt()
                        v < 8 -> 0xFF323042.toInt()
                        v < 15 -> 0xFF1E1D27.toInt()
                        else -> 0xFF252431.toInt()
                    }
                }
            }
            // Corner rivets
            listOf(2 to 2, 14 to 2, 2 to 14, 14 to 14, 18 to 2, 30 to 2, 18 to 14, 30 to 14,
                2 to 18, 14 to 18, 2 to 30, 14 to 30, 18 to 18, 30 to 18, 18 to 30, 30 to 30
            ).forEach { (rx, ry) -> setPx(px, w, h, rx, ry, 0xFF4B5563.toInt()) }
        }
    }

    val graveyardGround: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = hash(x, y, 6) % 100
                    px[y * w + x] = when {
                        v < 10 -> 0xFF2E2730.toInt()
                        v < 18 -> 0xFF171118.toInt()
                        v == 20 -> 0xFF3F4A2E.toInt() // moss speck
                        v == 21 -> 0xFF9CA3AF.toInt() // bone fleck
                        else -> 0xFF231C24.toInt()
                    }
                }
            }
        }
    }

    // --- ROADS (32x32 seamless) ---
    val cobbleRoad: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            fillRect(px, w, h, 0, 0, w, h, 0xFF25211D.toInt()) // dark mortar
            for (row in 0 until 4) {
                val y0 = row * 8 + 1
                val off = if (row % 2 == 0) 0 else 4
                for (col in -1..4) {
                    val x0 = col * 8 + off + 1
                    val tone = 0xFF4A423A.toInt()
                    val delta = (hash(col + 5, row, 10) % 18) - 9
                    val brick = shade(tone, delta)
                    fillRect(px, w, h, x0, y0, 6, 6, brick)
                    // top highlight & bottom shade
                    fillRect(px, w, h, x0, y0, 5, 1, shade(brick, 16))
                    fillRect(px, w, h, x0, y0 + 5, 6, 1, shade(brick, -16))
                }
            }
        }
    }

    val asphaltRoad: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = hash(x, y, 11) % 100
                    px[y * w + x] = when {
                        v < 12 -> 0xFF41454A.toInt()
                        v < 24 -> 0xFF282B2E.toInt()
                        else -> 0xFF33363A.toInt()
                    }
                }
            }
        }
    }

    // --- BUILDING WALLS, ROOFS, PILLARS & CRATES ---
    val roofCheckered: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val cx = x / 8
                    val cy = y / 8
                    val checker = (cx + cy) % 2 == 0
                    val base = if (checker) 0xFF52585E.toInt() else 0xFF212428.toInt()
                    val n = (hash(x, y, 20) % 9) - 4
                    val edge = (x % 8 == 0 || y % 8 == 0)
                    px[y * w + x] = if (edge) shade(base, -18) else shade(base, n)
                }
            }
        }
    }

    val brickWall: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            fillRect(px, w, h, 0, 0, w, h, 0xFF211E1B.toInt())
            for (row in 0 until 4) {
                val y0 = row * 8 + 1
                val off = if (row % 2 == 0) 0 else 8
                for (col in -1..2) {
                    val x0 = col * 16 + off + 1
                    val delta = (hash(col + 3, row, 21) % 14) - 7
                    val brick = shade(0xFF4B443C.toInt(), delta)
                    fillRect(px, w, h, x0, y0, 14, 6, brick)
                    fillRect(px, w, h, x0, y0, 13, 1, shade(brick, 12))
                    // Subtle grime speck
                    if ((hash(col, row, 22) % 3) == 0) {
                        fillRect(px, w, h, x0 + 3, y0 + 4, 4, 2, shade(brick, -15))
                    }
                }
            }
        }
    }

    val concretePillar: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            fillRect(px, w, h, 0, 0, 32, 32, 0xFF111315.toInt())
            fillRect(px, w, h, 2, 2, 28, 28, 0xFF433F3A.toInt())
            // Top beveled concrete face
            fillRect(px, w, h, 2, 2, 28, 9, 0xFF615C55.toInt())
            fillRect(px, w, h, 3, 3, 26, 2, 0xFF7A746B.toInt())
            // Surface grain & crack
            for (y in 2 until 30) {
                for (x in 2 until 30) {
                    val v = hash(x, y, 25) % 100
                    if (v < 9) px[y * w + x] = shade(px[y * w + x], -14)
                    else if (v > 94) px[y * w + x] = shade(px[y * w + x], 10)
                }
            }
            for (i in 0..8) {
                setPx(px, w, h, 9 + i, 16 + (i / 2), 0xFF211E1B.toInt())
                setPx(px, w, h, 18 + (i / 3), 12 + i, 0xFF211E1B.toInt())
            }
            // Inner recessed panel
            fillRect(px, w, h, 7, 14, 18, 12, 0xFF393530.toInt())
            fillRect(px, w, h, 8, 15, 16, 10, 0xFF46423C.toInt())
            // Iron corner bolts
            listOf(4 to 13, 27 to 13, 4 to 27, 27 to 27).forEach { (bx, by) ->
                setPx(px, w, h, bx, by, 0xFF9CA3AF.toInt())
            }
        }
    }

    val crateWood: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            fillRect(px, w, h, 0, 0, 32, 32, 0xFF0E100F.toInt())
            fillRect(px, w, h, 2, 2, 28, 28, 0xFF5D4029.toInt())
            // Horizontal plank seams + wood grain
            for (y in 3 until 29) {
                for (x in 3 until 29) {
                    val plankEdge = (y == 8 || y == 15 || y == 22)
                    val grain = (hash(x / 3, y, 30) % 14) - 7
                    px[y * w + x] = if (plankEdge) 0xFF332114.toInt() else shade(0xFF704F35.toInt(), grain)
                }
            }
            // Outer wooden frame
            fillRect(px, w, h, 2, 2, 28, 4, 0xFF8C623D.toInt())
            fillRect(px, w, h, 2, 26, 28, 4, 0xFF4A311E.toInt())
            fillRect(px, w, h, 2, 2, 4, 28, 0xFF825B38.toInt())
            fillRect(px, w, h, 26, 2, 4, 28, 0xFF4A311E.toInt())
            // Diagonal cross brace
            for (i in 4..27) {
                setPx(px, w, h, i, i, 0xFF8C623D.toInt())
                setPx(px, w, h, i, (i + 1).coerceAtMost(28), 0xFF432B19.toInt())
            }
            // Corner nails
            listOf(3 to 3, 28 to 3, 3 to 28, 28 to 28).forEach { (nx, ny) ->
                setPx(px, w, h, nx, ny, 0xFFCBD5E1.toInt())
            }
        }
    }

    val crateSteel: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            fillRect(px, w, h, 0, 0, 32, 32, 0xFF0E100F.toInt())
            fillRect(px, w, h, 2, 2, 28, 28, 0xFF3B4349.toInt())
            fillRect(px, w, h, 4, 4, 24, 24, 0xFF4F5961.toInt())
            // Ribbed ridges
            for (y in 7..23 step 4) {
                fillRect(px, w, h, 6, y, 20, 2, 0xFF32383D.toInt())
                fillRect(px, w, h, 6, y - 1, 20, 1, 0xFF6B7780.toInt())
            }
            // Military olive stencil stripe
            fillRect(px, w, h, 12, 4, 8, 24, 0xFF556B2F.toInt())
            // Yellow hazard corner marks
            fillRect(px, w, h, 2, 2, 5, 2, 0xFFD9A326.toInt())
            fillRect(px, w, h, 25, 28, 5, 2, 0xFFD9A326.toInt())
            // Rivets
            listOf(4 to 4, 27 to 4, 4 to 27, 27 to 27).forEach { (rx, ry) ->
                setPx(px, w, h, rx, ry, 0xFFCBD5E1.toInt())
            }
        }
    }

    val lavaTile: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val v = (sin(x * 0.45) + sin(y * 0.4) + (hash(x, y, 40) % 10) * 0.08)
                    px[y * w + x] = when {
                        v > 1.25 -> 0xFFFDE047.toInt()
                        v > 0.55 -> 0xFFFB923C.toInt()
                        v > -0.25 -> 0xFFEA580C.toInt()
                        v > -0.95 -> 0xFF9A3412.toInt()
                        else -> 0xFF431407.toInt()
                    }
                }
            }
        }
    }

    // --- NATURE & STREET PROPS ---
    val survivalTree: ImageBitmap by lazy {
        makeTex(48, 48) { px, w, h ->
            // Bark trunk at bottom center
            fillRect(px, w, h, 20, 29, 8, 15, 0xFF1A120B.toInt())
            fillRect(px, w, h, 21, 29, 6, 14, 0xFF4A3728.toInt())
            fillRect(px, w, h, 22, 30, 2, 12, 0xFF6B4F3A.toInt())
            // Deep silhouette canopy
            fillCircle(px, w, h, 24f, 19f, 17f, 0xFF171E0D.toInt())
            fillCircle(px, w, h, 14f, 22f, 10f, 0xFF171E0D.toInt())
            fillCircle(px, w, h, 34f, 22f, 10f, 0xFF171E0D.toInt())
            // Mid foliage clusters
            fillCircle(px, w, h, 24f, 18f, 15f, 0xFF333F1A.toInt())
            fillCircle(px, w, h, 15f, 21f, 9f, 0xFF2B3616.toInt())
            fillCircle(px, w, h, 33f, 21f, 9f, 0xFF3D4B1F.toInt())
            // Sunlit upper-left olive clusters
            fillCircle(px, w, h, 20f, 13f, 9f, 0xFF536426.toInt())
            fillCircle(px, w, h, 29f, 14f, 8f, 0xFF4C5C23.toInt())
            fillCircle(px, w, h, 16f, 18f, 6f, 0xFF4D5D24.toInt())
            fillCircle(px, w, h, 21f, 10f, 5f, 0xFF6D8234.toInt())
            // Crisp pixel leaf dithering & highlights
            for (y in 2 until 35) {
                for (x in 4 until 44) {
                    val idx = y * w + x
                    if (px[idx] != 0) {
                        val v = hash(x, y, 50) % 100
                        if (v < 11) px[idx] = shade(px[idx], -14)
                        else if (v > 91 && y < 22) px[idx] = shade(px[idx], 18)
                    }
                }
            }
        }
    }

    val wreckedCarOlive: ImageBitmap by lazy { buildCarTex(0xFF424A38.toInt()) }
    val wreckedCarSlate: ImageBitmap by lazy { buildCarTex(0xFF3A4552.toInt()) }

    private fun buildCarTex(body: Int): ImageBitmap = makeTex(48, 28) { px, w, h ->
        // Tires
        listOf(7, 31).forEach { tx ->
            fillRect(px, w, h, tx, 0, 9, 4, 0xFF0A0B0C.toInt())
            fillRect(px, w, h, tx, 24, 9, 4, 0xFF0A0B0C.toInt())
        }
        // Dark chassis outline
        fillRect(px, w, h, 2, 2, 44, 24, 0xFF0E100F.toInt())
        // Painted body
        fillRect(px, w, h, 4, 4, 40, 20, body)
        fillRect(px, w, h, 4, 4, 40, 3, shade(body, 20)) // top highlight
        fillRect(px, w, h, 4, 21, 40, 3, shade(body, -18)) // lower shade
        // Front hood lines & headlights
        fillRect(px, w, h, 34, 6, 8, 16, shade(body, 8))
        fillRect(px, w, h, 42, 6, 2, 4, 0xFFD6D3D1.toInt())
        fillRect(px, w, h, 42, 18, 2, 4, 0xFFD6D3D1.toInt())
        // Taillights
        fillRect(px, w, h, 4, 6, 2, 4, 0xFF991B1B.toInt())
        fillRect(px, w, h, 4, 18, 2, 4, 0xFF991B1B.toInt())
        // Cracked dark windshield & rear glass
        fillRect(px, w, h, 25, 6, 8, 16, 0xFF181C1E.toInt())
        fillRect(px, w, h, 27, 7, 2, 6, 0xFF334155.toInt())
        fillRect(px, w, h, 9, 6, 6, 16, 0xFF181C1E.toInt())
        // Roof panel
        fillRect(px, w, h, 15, 6, 10, 16, shade(body, 14))
        // Rust patches
        fillRect(px, w, h, 36, 14, 5, 4, 0xFF7C3A16.toInt())
        fillRect(px, w, h, 6, 10, 4, 5, 0xFF6B3410.toInt())
    }

    val roadBarrier: ImageBitmap by lazy {
        makeTex(32, 16) { px, w, h ->
            // Iron legs
            fillRect(px, w, h, 3, 2, 4, 14, 0xFF1E2220.toInt())
            fillRect(px, w, h, 25, 2, 4, 14, 0xFF1E2220.toInt())
            // Plank outline
            fillRect(px, w, h, 0, 1, 32, 9, 0xFF111315.toInt())
            // Orange & white diagonal warning stripes
            for (y in 2..8) {
                for (x in 1..30) {
                    val stripe = ((x + y) / 4) % 2 == 0
                    val base = if (stripe) 0xFFD97706.toInt() else 0xFFD6D3D1.toInt()
                    val v = hash(x, y, 60) % 20
                    px[y * w + x] = if (v == 0) 0xFF4B3828.toInt() else base
                }
            }
        }
    }

    val streetLamp: ImageBitmap by lazy {
        makeTex(20, 20) { px, w, h ->
            fillCircle(px, w, h, 10f, 10f, 8.5f, 0xFF14171A.toInt())
            fillCircle(px, w, h, 10f, 10f, 6.8f, 0xFF4B5563.toInt())
            fillCircle(px, w, h, 10f, 10f, 4.6f, 0xFFFFB74D.toInt())
            fillCircle(px, w, h, 10f, 10f, 2.2f, 0xFFFFF8E1.toInt())
        }
    }

    val fountain: ImageBitmap by lazy {
        makeTex(48, 48) { px, w, h ->
            fillCircle(px, w, h, 24f, 24f, 23f, 0xFF111315.toInt())
            fillCircle(px, w, h, 24f, 24f, 21f, 0xFF5A5E63.toInt())
            fillCircle(px, w, h, 24f, 24f, 17f, 0xFF233432.toInt())
            fillCircle(px, w, h, 24f, 24f, 13f, 0xFF2E4743.toInt())
            fillCircle(px, w, h, 24f, 24f, 6f, 0xFF6B7280.toInt())
            fillCircle(px, w, h, 24f, 24f, 3f, 0xFF9CA3AF.toInt())
            // Mossy stone texture
            for (y in 0 until 48) {
                for (x in 0 until 48) {
                    val d = hypot((x - 24).toDouble(), (y - 24).toDouble())
                    val idx = y * w + x
                    if (d in 17.5..21.5) {
                        val v = hash(x, y, 70) % 100
                        if (v < 16) px[idx] = 0xFF47572A.toInt()
                        else if (v < 30) px[idx] = shade(px[idx], -18)
                    }
                }
            }
        }
    }

    val helipad: ImageBitmap by lazy {
        makeTex(48, 48) { px, w, h ->
            fillCircle(px, w, h, 24f, 24f, 23f, 0xFF202326.toInt())
            for (y in 0 until 48) {
                for (x in 0 until 48) {
                    val d = hypot((x - 24).toDouble(), (y - 24).toDouble())
                    if (d in 18.0..21.0) px[y * w + x] = 0xFFD9A326.toInt()
                    else if (d < 18.0 && hash(x, y, 71) % 9 == 0) px[y * w + x] = 0xFF2F3338.toInt()
                }
            }
            // Bold painted 'H'
            fillRect(px, w, h, 14, 12, 4, 24, 0xFFD9A326.toInt())
            fillRect(px, w, h, 30, 12, 4, 24, 0xFFD9A326.toInt())
            fillRect(px, w, h, 14, 22, 20, 4, 0xFFD9A326.toInt())
        }
    }

    val hazardPad: ImageBitmap by lazy {
        makeTex(48, 48) { px, w, h ->
            for (y in 0 until 48) {
                for (x in 0 until 48) {
                    val d = hypot((x - 24).toDouble(), (y - 24).toDouble())
                    if (d <= 22.5) {
                        val stripe = ((x + y) / 5) % 2 == 0
                        px[y * w + x] = when {
                            d > 19.5 -> if (stripe) 0xFFD97706.toInt() else 0xFF141619.toInt()
                            else -> if (hash(x, y, 72) % 8 == 0) 0xFF34383C.toInt() else 0xFF262A2E.toInt()
                        }
                    }
                }
            }
            // Center steel hatch
            fillRect(px, w, h, 15, 15, 18, 18, 0xFF111315.toInt())
            fillRect(px, w, h, 17, 17, 14, 14, 0xFF4B5563.toInt())
            fillRect(px, w, h, 19, 19, 10, 10, 0xFF374151.toInt())
            fillRect(px, w, h, 22, 23, 4, 2, 0xFFD9A326.toInt())
        }
    }

    val ventGrate: ImageBitmap by lazy {
        makeTex(32, 32) { px, w, h ->
            fillRect(px, w, h, 0, 0, 32, 32, 0xFF0E1012.toInt())
            fillRect(px, w, h, 2, 2, 28, 28, 0xFF181B1E.toInt())
            for (y in 4..26 step 5) {
                fillRect(px, w, h, 3, y, 26, 3, 0xFF4B5563.toInt())
                fillRect(px, w, h, 3, y, 26, 1, 0xFF6B7280.toInt())
            }
            fillRect(px, w, h, 15, 2, 2, 28, 0xFF374151.toInt())
        }
    }

    val breakableBarrel: ImageBitmap by lazy {
        makeTex(24, 24) { px, w, h ->
            fillRect(px, w, h, 1, 1, 22, 22, 0xFF0E100F.toInt())
            fillRect(px, w, h, 3, 3, 18, 18, 0xFF78350F.toInt())
            fillRect(px, w, h, 5, 5, 14, 14, 0xFF9A3412.toInt())
            // Wood/hazard cross bands
            fillRect(px, w, h, 3, 8, 18, 2, 0xFF451A03.toInt())
            fillRect(px, w, h, 3, 14, 18, 2, 0xFF451A03.toInt())
            // Amber warning diamond
            fillRect(px, w, h, 9, 9, 6, 6, 0xFFFFB800.toInt())
            fillRect(px, w, h, 11, 10, 2, 4, 0xFF111315.toInt())
            // Corner nails
            listOf(4 to 4, 19 to 4, 4 to 19, 19 to 19).forEach { (nx, ny) ->
                setPx(px, w, h, nx, ny, 0xFFCBD5E1.toInt())
            }
        }
    }

    // --- LOOT CHESTS (24x20 pixel art) ---
    val chestWood: ImageBitmap by lazy { buildChestTex(0xFF6D4A2B.toInt(), 0xFFA16207.toInt(), 0xFFD9A326.toInt(), false) }
    val chestSilver: ImageBitmap by lazy { buildChestTex(0xFF455059.toInt(), 0xFF93C5FD.toInt(), 0xFFBFDBFE.toInt(), false) }
    val chestGold: ImageBitmap by lazy { buildChestTex(0xFF9A6B16.toInt(), 0xFFF5C451.toInt(), 0xFFFFF8DC.toInt(), false) }
    val chestOpen: ImageBitmap by lazy { buildChestTex(0xFF3E352E.toInt(), 0xFF6B7280.toInt(), 0xFF111315.toInt(), true) }

    private fun buildChestTex(body: Int, trim: Int, lock: Int, open: Boolean): ImageBitmap =
        makeTex(24, 20) { px, w, h ->
            fillRect(px, w, h, 1, 2, 22, 17, 0xFF0B0D0E.toInt())
            fillRect(px, w, h, 2, 3, 20, 15, if (open) shade(body, -16) else body)
            // Top lid highlight
            fillRect(px, w, h, 2, 3, 20, 3, shade(body, 20))
            // Metal side straps
            fillRect(px, w, h, 4, 3, 2, 15, trim)
            fillRect(px, w, h, 18, 3, 2, 15, trim)
            // Horizontal seam / lid split
            fillRect(px, w, h, 2, 9, 20, 2, trim)
            if (open) {
                fillRect(px, w, h, 4, 5, 16, 4, 0xFF0A0C0E.toInt())
            } else {
                // Shiny clasp lock
                fillRect(px, w, h, 10, 7, 4, 6, trim)
                fillRect(px, w, h, 11, 9, 2, 3, lock)
            }
            // Subtle wood/metal grain
            for (y in 4 until 17) {
                for (x in 3 until 21) {
                    if (abs(x - 12) > 2 && hash(x, y, 80) % 11 == 0 && px[y * w + x] == body) {
                        px[y * w + x] = shade(body, -12)
                    }
                }
            }
        }

    fun groundForMap(mapId: String): ImageBitmap = when (mapId) {
        "ruins", "survival_arena" -> grassGround
        "cyber_city" -> asphaltGround
        "lava_core" -> ashGround
        "frozen_citadel" -> frostGround
        "void_station" -> bunkerGround
        "shadow_abyss" -> graveyardGround
        else -> grassGround
    }
}
