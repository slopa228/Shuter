package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Cached retro pixel-art ImageBitmap atlas for dynamic game entities:
 * players, armor vests, consumables, weapons, zombies, shooting skeletons,
 * giant mutant bosses, drones, teleporters, and traps.
 * Rendered with FilterQuality.None for razor-sharp pixel art at locked 60 FPS.
 */
object EntityTextures {

    private val armorCache = HashMap<String, ImageBitmap>(16)
    private val weaponSideCache = HashMap<String, ImageBitmap>(20)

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

    private fun setPx(px: IntArray, w: Int, h: Int, x: Int, y: Int, c: Int) {
        if (x in 0 until w && y in 0 until h) px[y * w + x] = c
    }

    private fun rect(px: IntArray, w: Int, h: Int, x0: Int, y0: Int, rw: Int, rh: Int, c: Int) {
        for (yy in y0 until (y0 + rh)) {
            if (yy !in 0 until h) continue
            for (xx in x0 until (x0 + rw)) {
                if (xx in 0 until w) px[yy * w + xx] = c
            }
        }
    }

    private fun circle(px: IntArray, w: Int, h: Int, cx: Float, cy: Float, r: Float, c: Int) {
        val r2 = r * r
        for (yy in (cy - r - 1).toInt().coerceAtLeast(0)..(cy + r + 1).toInt().coerceAtMost(h - 1)) {
            for (xx in (cx - r - 1).toInt().coerceAtLeast(0)..(cx + r + 1).toInt().coerceAtMost(w - 1)) {
                val dx = xx - cx
                val dy = yy - cy
                if (dx * dx + dy * dy <= r2) px[yy * w + xx] = c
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

    private fun hexToArgb(hex: String, fallback: Int = 0xFF6B7280.toInt()): Int = try {
        android.graphics.Color.parseColor(hex)
    } catch (_: Exception) {
        fallback
    }

    // --- SURVIVOR GEAR TEXTURES ---
    val heroBackpack: ImageBitmap by lazy {
        makeTex(10, 18) { px, w, h ->
            rect(px, w, h, 0, 0, 10, 18, 0xFF0D0F10.toInt())
            rect(px, w, h, 1, 1, 8, 16, 0xFF5A4632.toInt())
            rect(px, w, h, 2, 2, 6, 4, 0xFF705840.toInt()) // top flap
            rect(px, w, h, 1, 7, 8, 1, 0xFF36281A.toInt()) // seam
            rect(px, w, h, 2, 9, 6, 6, 0xFF4B3A29.toInt()) // pocket
            rect(px, w, h, 4, 6, 2, 3, 0xFFD9A326.toInt()) // brass buckle
            rect(px, w, h, 2, 16, 6, 1, 0xFF2B1F14.toInt())
        }
    }

    /** Crisp pixel-art shading overlay applied onto player shoulders/vest (transparent edges). */
    val heroVestOverlay: ImageBitmap by lazy {
        makeTex(18, 24) { px, w, h ->
            // Subtle tactical shoulder seams, pouch rivets & top-left highlight
            rect(px, w, h, 2, 2, 14, 2, 0x55FFFFFF)
            rect(px, w, h, 2, 20, 14, 2, 0x55000000)
            // Chest plate seam
            rect(px, w, h, 5, 5, 8, 14, 0x33000000)
            rect(px, w, h, 6, 6, 6, 12, 0x22FFFFFF)
            // Magazine pouch details
            rect(px, w, h, 11, 5, 3, 4, 0x66000000)
            rect(px, w, h, 11, 15, 3, 4, 0x66000000)
            setPx(px, w, h, 12, 6, 0xFFCBD5E1.toInt())
            setPx(px, w, h, 12, 16, 0xFFCBD5E1.toInt())
            // Leather belt stripe
            rect(px, w, h, 1, 3, 2, 18, 0x550D0F10)
        }
    }

    // --- ARMOR ICON TEXTURE (cached per armor colorHex) ---
    fun armorIcon(colorHex: String): ImageBitmap = armorCache.getOrPut(colorHex) {
        val base = hexToArgb(colorHex, 0xFF6B7280.toInt())
        val hi = shade(base, 36)
        val lo = shade(base, -34)
        val out = 0xFF0C0E10.toInt()
        makeTex(24, 22) { px, w, h ->
            // Outer silhouette of tactical vest with shoulder pads
            rect(px, w, h, 4, 2, 5, 3, out)
            rect(px, w, h, 15, 2, 5, 3, out)
            rect(px, w, h, 2, 4, 20, 15, out)
            rect(px, w, h, 4, 18, 16, 3, out)
            // Shoulder straps
            rect(px, w, h, 5, 3, 3, 3, hi)
            rect(px, w, h, 16, 3, 3, 3, hi)
            // Main vest body
            rect(px, w, h, 4, 5, 16, 13, base)
            // Shoulder pauldrons
            rect(px, w, h, 3, 5, 3, 6, lo)
            rect(px, w, h, 18, 5, 3, 6, lo)
            // Center armored chest plates
            rect(px, w, h, 7, 6, 10, 6, hi)
            rect(px, w, h, 8, 7, 8, 4, base)
            rect(px, w, h, 9, 8, 6, 1, shade(base, 54))
            // Tactical belt & pouches
            rect(px, w, h, 5, 14, 14, 2, 0xFF1E2226.toInt())
            rect(px, w, h, 10, 14, 4, 2, 0xFFD9A326.toInt()) // brass buckle
            rect(px, w, h, 5, 16, 4, 3, lo)
            rect(px, w, h, 15, 16, 4, 3, lo)
            // Corner rivets
            listOf(5 to 6, 18 to 6, 5 to 12, 18 to 12).forEach { (rx, ry) ->
                setPx(px, w, h, rx, ry, 0xFFE2E8F0.toInt())
            }
            // Subtle pixel fabric grain
            for (y in 5..17) {
                for (x in 4..19) {
                    if (px[y * w + x] == base && hash(x, y, 91) % 7 == 0) {
                        px[y * w + x] = shade(base, -14)
                    }
                }
            }
        }
    }

    // --- CONSUMABLE ICONS ---
    val medkitIcon: ImageBitmap by lazy {
        makeTex(24, 20) { px, w, h ->
            rect(px, w, h, 8, 1, 8, 4, 0xFF0C0E10.toInt())
            rect(px, w, h, 9, 2, 6, 2, 0xFF4B5563.toInt())
            rect(px, w, h, 2, 4, 20, 15, 0xFF0C0E10.toInt())
            rect(px, w, h, 3, 5, 18, 13, 0xFFE5E7EB.toInt())
            rect(px, w, h, 3, 5, 18, 2, 0xFFFFFFFF.toInt())
            rect(px, w, h, 3, 16, 18, 2, 0xFF9CA3AF.toInt())
            // Red cross
            rect(px, w, h, 10, 7, 4, 9, 0xFFDC2626.toInt())
            rect(px, w, h, 7, 10, 10, 3, 0xFFDC2626.toInt())
            // Latches
            rect(px, w, h, 5, 4, 2, 2, 0xFF6B7280.toInt())
            rect(px, w, h, 17, 4, 2, 2, 0xFF6B7280.toInt())
        }
    }

    val armorPlateIcon: ImageBitmap by lazy {
        makeTex(24, 20) { px, w, h ->
            rect(px, w, h, 5, 2, 14, 16, 0xFF0C0E10.toInt())
            rect(px, w, h, 3, 5, 18, 11, 0xFF0C0E10.toInt())
            rect(px, w, h, 6, 3, 12, 14, 0xFF475569.toInt())
            rect(px, w, h, 4, 6, 16, 9, 0xFF64748B.toInt())
            rect(px, w, h, 6, 4, 12, 2, 0xFF94A3B8.toInt())
            rect(px, w, h, 8, 7, 8, 6, 0xFF334155.toInt())
            rect(px, w, h, 10, 8, 4, 4, 0xFF38BDF8.toInt())
            listOf(6 to 15, 17 to 15, 6 to 4, 17 to 4).forEach { (rx, ry) ->
                setPx(px, w, h, rx, ry, 0xFFE2E8F0.toInt())
            }
        }
    }

    // --- ENEMY PIXEL-ART SPRITES (Top-down facing RIGHT = +X) ---
    val zombieShambler: ImageBitmap by lazy { buildZombieTex(0xFF637A55.toInt(), 0xFF3E4239.toInt(), false, false) }
    val zombieMinion: ImageBitmap by lazy { buildZombieTex(0xFF758A5E.toInt(), 0xFF52342A.toInt(), false, false) }
    val zombieTank: ImageBitmap by lazy { buildZombieTex(0xFF4E6B47.toInt(), 0xFF262A2E.toInt(), true, false) }
    val zombieFrozen: ImageBitmap by lazy { buildZombieTex(0xFF7DD3FC.toInt(), 0xFF334155.toInt(), false, false) }
    val zombieHit: ImageBitmap by lazy { buildZombieTex(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), false, true) }

    private fun buildZombieTex(skin: Int, cloth: Int, tank: Boolean, flash: Boolean): ImageBitmap =
        makeTex(32, 32) { px, w, h ->
            val out = if (flash) 0xFFFFFFFF.toInt() else 0xFF0D0F10.toInt()
            val blood = if (flash) 0xFFFFFFFF.toInt() else 0xFF7F1D1D.toInt()
            // Outstretched reaching arms
            rect(px, w, h, 16, 2, 13, 6, out)
            rect(px, w, h, 17, 3, 11, 4, skin)
            rect(px, w, h, 16, 24, 13, 6, out)
            rect(px, w, h, 17, 25, 11, 4, skin)
            // Clawed fingertips
            setPx(px, w, h, 27, 4, blood)
            setPx(px, w, h, 27, 27, blood)
            // Broad torn shoulders & torso
            rect(px, w, h, 6, 5, 14, 22, out)
            rect(px, w, h, 7, 6, 12, 20, cloth)
            // Riot armor shoulders for Tank
            if (tank) {
                rect(px, w, h, 7, 2, 10, 6, out)
                rect(px, w, h, 8, 3, 8, 4, 0xFF4B5563.toInt())
                rect(px, w, h, 7, 24, 10, 6, out)
                rect(px, w, h, 8, 25, 8, 4, 0xFF4B5563.toInt())
            }
            // Blood stain & shirt tears
            if (!flash) {
                rect(px, w, h, 13, 11, 5, 9, blood)
                for (y in 6..25) for (x in 7..18) {
                    if (px[y * w + x] == cloth && hash(x, y, 31) % 6 == 0) px[y * w + x] = shade(cloth, -14)
                }
            }
            // Decaying zombie skull/head
            circle(px, w, h, 15f, 16f, 7.6f, out)
            circle(px, w, h, 15f, 16f, 6.2f, skin)
            if (!flash) {
                // Hollow staring eyes
                rect(px, w, h, 17, 11, 3, 3, 0xFF111315.toInt())
                rect(px, w, h, 17, 18, 3, 3, 0xFF111315.toInt())
                if (tank) {
                    setPx(px, w, h, 19, 12, 0xFFEF4444.toInt())
                    setPx(px, w, h, 19, 19, 0xFFEF4444.toInt())
                }
                // Rotten hair/patch shading
                rect(px, w, h, 9, 12, 3, 8, shade(skin, -24))
            }
        }

    val skeletonGunner: ImageBitmap by lazy { buildSkeletonTex(0xFFE7E5E4.toInt(), false) }
    val skeletonFrozen: ImageBitmap by lazy { buildSkeletonTex(0xFFBAE6FD.toInt(), false) }
    val skeletonHit: ImageBitmap by lazy { buildSkeletonTex(0xFFFFFFFF.toInt(), true) }

    private fun buildSkeletonTex(bone: Int, flash: Boolean): ImageBitmap =
        makeTex(34, 30) { px, w, h ->
            val out = if (flash) 0xFFFFFFFF.toInt() else 0xFF0D0F10.toInt()
            val shadeBone = if (flash) 0xFFFFFFFF.toInt() else shade(bone, -45)
            // Ribcage & bony shoulders
            rect(px, w, h, 4, 5, 11, 20, out)
            rect(px, w, h, 5, 7, 9, 3, shadeBone)
            rect(px, w, h, 5, 13, 9, 3, shadeBone)
            rect(px, w, h, 5, 19, 9, 3, shadeBone)
            // Bony rifle arm + rusted rifle
            rect(px, w, h, 12, 19, 10, 4, bone)
            rect(px, w, h, 13, 18, 20, 6, out)
            rect(px, w, h, 14, 19, 18, 4, if (flash) 0xFFFFFFFF.toInt() else 0xFF4B5563.toInt())
            if (!flash) rect(px, w, h, 28, 20, 4, 2, 0xFFBCEE68.toInt()) // toxic bone round tip
            // Pale cracked skull
            circle(px, w, h, 13f, 15f, 7.6f, out)
            circle(px, w, h, 13f, 15f, 6.2f, bone)
            if (!flash) {
                rect(px, w, h, 15, 10, 3, 3, 0xFF111315.toInt())
                rect(px, w, h, 15, 17, 3, 3, 0xFF111315.toInt())
                setPx(px, w, h, 17, 11, 0xFFBCEE68.toInt())
                setPx(px, w, h, 17, 18, 0xFFBCEE68.toInt())
                setPx(px, w, h, 10, 12, shadeBone)
                setPx(px, w, h, 11, 13, shadeBone)
            }
        }

    // --- GIANT MUTANT ZOMBIE BOSSES (48x48 pixel art) ---
    val bossZombie: ImageBitmap by lazy { buildBossTex(0xFF4F6B43.toInt(), 0xFF84CC16.toInt(), 0xFF282C30.toInt(), false) }
    val bossMecha: ImageBitmap by lazy { buildBossTex(0xFF476357.toInt(), 0xFF22D3EE.toInt(), 0xFF1F2937.toInt(), false) }
    val bossTitan: ImageBitmap by lazy { buildBossTex(0xFF6B5342.toInt(), 0xFFF97316.toInt(), 0xFF3F2E21.toInt(), false) }
    val bossGolden: ImageBitmap by lazy { buildBossTex(0xFFD9A326.toInt(), 0xFFFFF59D.toInt(), 0xFF78350F.toInt(), false) }
    val bossHit: ImageBitmap by lazy { buildBossTex(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), true) }

    private fun buildBossTex(flesh: Int, vein: Int, pants: Int, flash: Boolean): ImageBitmap =
        makeTex(48, 48) { px, w, h ->
            val out = if (flash) 0xFFFFFFFF.toInt() else 0xFF0C0E10.toInt()
            val blood = if (flash) 0xFFFFFFFF.toInt() else 0xFF7F1D1D.toInt()
            // Massive clawed hulk arms
            rect(px, w, h, 1, 12, 9, 24, out)
            rect(px, w, h, 2, 13, 7, 22, flesh)
            rect(px, w, h, 38, 12, 9, 24, out)
            rect(px, w, h, 39, 13, 7, 22, flesh)
            rect(px, w, h, 2, 31, 7, 4, blood)
            rect(px, w, h, 39, 31, 7, 4, blood)
            // Hulking stitched torso
            rect(px, w, h, 8, 5, 32, 38, out)
            rect(px, w, h, 10, 7, 28, 34, flesh)
            // Torn overalls
            rect(px, w, h, 10, 29, 28, 12, pants)
            if (!flash) {
                // Organic mutant pixel shading
                for (y in 7..28) for (x in 10..37) {
                    val v = hash(x, y, 44) % 100
                    if (v < 11) px[y * w + x] = shade(flesh, -18)
                    else if (v > 91) px[y * w + x] = shade(flesh, 16)
                }
                // Stitched scar & glowing mutant core
                for (i in 0..14) {
                    setPx(px, w, h, 14 + i, 12 + i, 0xFF111315.toInt())
                    if (i % 3 == 0) setPx(px, w, h, 15 + i, 11 + i, 0xFFCBD5E1.toInt())
                }
                circle(px, w, h, 24f, 22f, 5.2f, vein)
                circle(px, w, h, 24f, 22f, 2.5f, 0xFFFFFFFF.toInt())
                // Eyes & roaring bloody jaw
                rect(px, w, h, 15, 11, 6, 5, 0xFF111315.toInt())
                rect(px, w, h, 27, 11, 6, 5, 0xFF111315.toInt())
                rect(px, w, h, 17, 12, 3, 3, vein)
                rect(px, w, h, 28, 12, 3, 3, vein)
                rect(px, w, h, 16, 17, 16, 4, blood)
                rect(px, w, h, 18, 17, 3, 2, 0xFFE7E5E4.toInt())
                rect(px, w, h, 27, 17, 3, 2, 0xFFE7E5E4.toInt())
            }
        }

    // --- COMPANION DRONE, TELEPORTER & TRAP PADS ---
    val droneBase: ImageBitmap by lazy {
        makeTex(20, 20) { px, w, h ->
            // Quad rotor arms
            rect(px, w, h, 2, 2, 5, 5, 0xFF0E1012.toInt())
            rect(px, w, h, 13, 2, 5, 5, 0xFF0E1012.toInt())
            rect(px, w, h, 2, 13, 5, 5, 0xFF0E1012.toInt())
            rect(px, w, h, 13, 13, 5, 5, 0xFF0E1012.toInt())
            rect(px, w, h, 3, 3, 3, 3, 0xFF64748B.toInt())
            rect(px, w, h, 14, 3, 3, 3, 0xFF64748B.toInt())
            rect(px, w, h, 3, 14, 3, 3, 0xFF64748B.toInt())
            rect(px, w, h, 14, 14, 3, 3, 0xFF64748B.toInt())
            // Armored center body
            rect(px, w, h, 5, 5, 10, 10, 0xFF0E1012.toInt())
            rect(px, w, h, 6, 6, 8, 8, 0xFF475569.toInt())
            rect(px, w, h, 7, 7, 6, 6, 0xFF94A3B8.toInt())
            rect(px, w, h, 12, 8, 4, 4, 0xFF38BDF8.toInt()) // optic lens facing right
        }
    }

    val trapOff: ImageBitmap by lazy { buildTrapTex(0xFF3F454A.toInt(), false, false) }
    val trapWarn: ImageBitmap by lazy { buildTrapTex(0xFFD97706.toInt(), true, false) }
    val trapActive: ImageBitmap by lazy { buildTrapTex(0xFFDC2626.toInt(), false, true) }

    private fun buildTrapTex(frame: Int, warn: Boolean, active: Boolean): ImageBitmap =
        makeTex(24, 24) { px, w, h ->
            rect(px, w, h, 0, 0, 24, 24, frame)
            rect(px, w, h, 2, 2, 20, 20, 0xFF1F2428.toInt())
            listOf(6 to 6, 17 to 6, 6 to 17, 17 to 17, 12 to 12).forEach { (sx, sy) ->
                if (active) {
                    circle(px, w, h, sx.toFloat(), sy.toFloat(), 2.8f, 0xFF0D0F10.toInt())
                    circle(px, w, h, sx.toFloat(), sy.toFloat(), 2.0f, 0xFFE5E7EB.toInt())
                    setPx(px, w, h, sx, sy, 0xFFDC2626.toInt())
                } else if (warn) {
                    circle(px, w, h, sx.toFloat(), sy.toFloat(), 1.8f, 0xFFFDE047.toInt())
                } else {
                    circle(px, w, h, sx.toFloat(), sy.toFloat(), 1.8f, 0xFF0B0D0E.toInt())
                }
            }
        }

    // --- CACHED TEXTURED WEAPON ICONS (28x14 pixel art w/ dithering & bevels) ---
    fun weaponIconTex(weaponId: String): ImageBitmap = weaponSideCache.getOrPut(weaponId) {
        val out = 0xFF0B0D0F.toInt()
        val steel = 0xFF5A626A.toInt()
        val dark = 0xFF282C30.toInt()
        val hi = 0xFFB0B8C1.toInt()
        val wood = 0xFF7C4A22.toInt()
        val woodD = 0xFF4E2D12.toInt()
        val brass = 0xFFE5A93B.toInt()
        makeTex(28, 14) { px, w, h ->
            when (weaponId) {
                "rusty_pistol" -> {
                    rect(px, w, h, 7, 3, 13, 5, out)
                    rect(px, w, h, 8, 4, 11, 3, steel)
                    rect(px, w, h, 9, 4, 8, 1, hi)
                    rect(px, w, h, 7, 7, 5, 5, out)
                    rect(px, w, h, 8, 8, 3, 3, wood)
                    rect(px, w, h, 19, 5, 2, 1, dark)
                }
                "hunting_rifle" -> {
                    rect(px, w, h, 1, 6, 8, 4, woodD)
                    rect(px, w, h, 2, 6, 6, 3, wood)
                    rect(px, w, h, 8, 5, 19, 3, out)
                    rect(px, w, h, 9, 6, 17, 1, hi)
                    rect(px, w, h, 12, 4, 2, 2, steel)
                }
                "dual_glocks" -> {
                    rect(px, w, h, 2, 2, 11, 4, out); rect(px, w, h, 3, 3, 9, 2, dark)
                    rect(px, w, h, 2, 6, 4, 3, steel)
                    rect(px, w, h, 14, 5, 12, 4, out); rect(px, w, h, 15, 6, 10, 2, steel)
                    rect(px, w, h, 14, 9, 4, 3, dark); setPx(px, w, h, 22, 6, brass)
                }
                "smg_viper" -> {
                    rect(px, w, h, 4, 4, 16, 5, out); rect(px, w, h, 5, 5, 14, 3, dark)
                    rect(px, w, h, 6, 5, 10, 1, steel)
                    rect(px, w, h, 10, 9, 4, 4, out); rect(px, w, h, 11, 9, 2, 3, steel)
                    rect(px, w, h, 20, 5, 4, 2, hi)
                }
                "shotgun_boom" -> {
                    rect(px, w, h, 1, 6, 7, 4, out); rect(px, w, h, 2, 7, 5, 2, wood)
                    rect(px, w, h, 7, 4, 19, 4, out); rect(px, w, h, 8, 5, 17, 2, hi)
                    rect(px, w, h, 14, 7, 7, 3, wood)
                }
                "combat_saiga" -> {
                    rect(px, w, h, 1, 5, 6, 5, dark)
                    rect(px, w, h, 6, 4, 16, 5, out); rect(px, w, h, 7, 5, 14, 3, dark)
                    rect(px, w, h, 11, 5, 7, 1, 0xFFF97316.toInt())
                    rect(px, w, h, 11, 9, 5, 4, out); rect(px, w, h, 12, 9, 3, 3, steel)
                    rect(px, w, h, 22, 5, 5, 2, hi)
                }
                "flamethrower_mk1" -> {
                    rect(px, w, h, 1, 3, 8, 8, out); rect(px, w, h, 2, 4, 6, 6, 0xFFEA580C.toInt())
                    rect(px, w, h, 3, 5, 4, 2, 0xFFFDE047.toInt())
                    rect(px, w, h, 9, 5, 14, 4, out); rect(px, w, h, 10, 6, 12, 2, dark)
                    rect(px, w, h, 23, 4, 4, 6, 0xFFFB923C.toInt())
                }
                "plasma_rifle" -> { // AK-47
                    rect(px, w, h, 1, 6, 7, 4, out); rect(px, w, h, 2, 7, 5, 2, wood)
                    rect(px, w, h, 7, 4, 13, 5, out); rect(px, w, h, 8, 5, 11, 3, dark)
                    rect(px, w, h, 14, 5, 6, 3, wood)
                    rect(px, w, h, 20, 5, 7, 2, hi)
                    rect(px, w, h, 12, 8, 4, 5, out); rect(px, w, h, 13, 9, 2, 3, steel)
                }
                "frost_cannon" -> {
                    rect(px, w, h, 1, 5, 6, 5, woodD)
                    rect(px, w, h, 6, 2, 14, 7, out); rect(px, w, h, 7, 3, 12, 5, 0xFF38BDF8.toInt())
                    rect(px, w, h, 8, 4, 10, 2, 0xFFE0F2FE.toInt())
                    rect(px, w, h, 20, 4, 6, 4, dark); rect(px, w, h, 25, 3, 2, 6, 0xFF7DD3FC.toInt())
                }
                "solar_railgun" -> { // SVD
                    rect(px, w, h, 1, 6, 7, 4, wood)
                    rect(px, w, h, 7, 5, 20, 3, out); rect(px, w, h, 8, 6, 18, 1, hi)
                    rect(px, w, h, 10, 2, 8, 3, dark); setPx(px, w, h, 17, 3, brass)
                    rect(px, w, h, 12, 8, 3, 4, dark)
                }
                "vss_vintorez" -> {
                    rect(px, w, h, 1, 6, 7, 4, wood)
                    rect(px, w, h, 7, 5, 10, 4, out); rect(px, w, h, 8, 6, 8, 2, dark)
                    rect(px, w, h, 17, 4, 10, 5, 0xFF1F2937.toInt()) // heavy silencer
                    rect(px, w, h, 9, 2, 7, 3, dark); setPx(px, w, h, 15, 3, 0xFF22D3EE.toInt())
                }
                "m249_saw" -> {
                    rect(px, w, h, 1, 5, 6, 5, dark)
                    rect(px, w, h, 6, 4, 15, 5, out); rect(px, w, h, 7, 5, 13, 3, steel)
                    rect(px, w, h, 10, 8, 7, 5, 0xFF4D7C0F.toInt())
                    rect(px, w, h, 12, 6, 4, 2, brass)
                    rect(px, w, h, 21, 5, 6, 2, hi)
                    rect(px, w, h, 23, 7, 2, 4, dark)
                }
                "barrett_50" -> {
                    rect(px, w, h, 1, 6, 6, 4, dark)
                    rect(px, w, h, 6, 4, 18, 4, out); rect(px, w, h, 7, 5, 16, 2, hi)
                    rect(px, w, h, 23, 3, 4, 6, dark); rect(px, w, h, 24, 4, 2, 4, brass)
                    rect(px, w, h, 9, 1, 9, 3, dark); setPx(px, w, h, 17, 2, brass)
                    rect(px, w, h, 14, 8, 4, 4, steel)
                }
                "omega_annihilator" -> {
                    rect(px, w, h, 1, 4, 11, 7, out); rect(px, w, h, 2, 5, 9, 5, 0xFF7F1D1D.toInt())
                    rect(px, w, h, 6, 9, 6, 4, brass)
                    rect(px, w, h, 12, 4, 15, 2, hi)
                    rect(px, w, h, 12, 6, 15, 2, 0xFFDC2626.toInt())
                    rect(px, w, h, 12, 8, 15, 2, hi)
                }
                else -> { // Admin RPG
                    rect(px, w, h, 1, 4, 20, 6, out); rect(px, w, h, 2, 5, 18, 4, 0xFF581C87.toInt())
                    rect(px, w, h, 6, 5, 10, 1, brass)
                    rect(px, w, h, 21, 3, 6, 8, 0xFFD946EF.toInt())
                    rect(px, w, h, 24, 4, 3, 6, brass)
                    rect(px, w, h, 9, 9, 3, 4, dark)
                }
            }
            // Add subtle steel pixel wear to all non-outline pixels
            for (y in 0 until h) for (x in 0 until w) {
                val c = px[y * w + x]
                if (c != 0 && c != out && hash(x, y, 55) % 9 == 0) px[y * w + x] = shade(c, -12)
            }
        }
    }
}
