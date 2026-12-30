package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb

/** Cached top-down pixel-art torso and head sprites (facing +X). */
object HeroTextures {
    private val torsoCache = HashMap<Int, ImageBitmap>()
    private val headCache = HashMap<Triple<Int, Int, Int>, ImageBitmap>()

    private const val OUTLINE = 0xFF0D0F10.toInt()

    private fun build(rows: Array<String>, colors: Map<Char, Int>): ImageBitmap {
        val w = rows[0].length
        val pixels = IntArray(w * rows.size)
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch -> pixels[y * w + x] = colors[ch] ?: 0 }
        }
        return Bitmap.createBitmap(pixels, w, rows.size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun light(c: Color) = lerp(c, Color.White, 0.28f).toArgb()
    private fun dark(c: Color) = lerp(c, Color.Black, 0.35f).toArgb()

    fun torso(base: Color): ImageBitmap = torsoCache.getOrPut(base.toArgb()) {
        build(
            arrayOf(
                "...OOOOO...",
                "..OLLLLLO..",
                ".OLLBBBBBO.",
                ".OLBBPPBBO.",
                "OSBBBPPBBBO",
                "OSBBBBBBBBO",
                "OSBBBBBHBBO",
                "OSBBBBBHBBO",
                "OSBBBBBBBBO",
                "OSBBBPPBBDO",
                ".OSBBPPBDO.",
                ".OSDBBBDDO.",
                "..ODDDDDO..",
                "...OOOOO..."
            ),
            mapOf(
                'O' to OUTLINE, 'B' to base.toArgb(), 'L' to light(base), 'D' to dark(base),
                'S' to 0xFF3A2B1E.toInt(), 'P' to dark(base), 'H' to light(base)
            )
        )
    }

    fun head(skin: Color, hair: Color, hairStyle: Int): ImageBitmap =
        headCache.getOrPut(Triple(skin.toArgb(), hair.toArgb(), hairStyle)) {
            val rows = arrayOf(
                "....OOOO....",
                "..OOHHHHOO..",
                ".OHHGGHHKKO.",
                ".OHGGHHHKKO.",
                "OHHHHHHKKKEO",
                "OHHHHHHKKKKO",
                "OHHHHHHKKKKO",
                "OHHHHHHKKKEO",
                ".OHHHHHHKKO.",
                ".OHHHHHHKKO.",
                "..OOHHHHOO..",
                "....OOOO...."
            )
            val chars = Array(rows.size) { rows[it].toCharArray() }
            if (hairStyle == 1) {
                // Mohawk: shaved sides, bright crest
                for (y in chars.indices) for (x in chars[y].indices) {
                    if (chars[y][x] == 'H' || chars[y][x] == 'G') {
                        chars[y][x] = if (y in 4..7) 'G' else 'K'
                    }
                }
            } else if (hairStyle == 5) {
                for (y in 3..8) chars[y][9] = 'V'
            }
            build(
                Array(chars.size) { String(chars[it]) },
                mapOf(
                    'O' to OUTLINE, 'H' to hair.toArgb(), 'G' to light(hair),
                    'K' to skin.toArgb(), 'E' to dark(skin), 'V' to 0xFF00E5FF.toInt()
                )
            )
        }
}
