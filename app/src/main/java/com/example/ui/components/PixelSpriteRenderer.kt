package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.model.ExtraCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.RoomChest
import com.example.data.model.RoomPlayer
import com.example.game.BossEntity
import com.example.game.EnemyKind
import com.example.game.GameEnemy
import com.example.game.GroundDecal
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val hexColorCache = HashMap<String, Color>(32)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF00E5FF)): Color {
    return hexColorCache.getOrPut(hex) {
        try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }
}

/**
 * Gritty retro pixel-art survivor face portrait for the top-left HUD box
 * (matches the classic zombie survival RPG HUD style).
 */
@Composable
fun PixelHeroPortrait(
    skinHex: String,
    hairStyle: Int,
    hairHex: String,
    modifier: Modifier = Modifier
) {
    val skin = parseHexColor(skinHex, Color(0xFFF1C27D))
    val hair = parseHexColor(hairHex, Color(0xFF7F1D1D))
    Canvas(modifier = modifier) {
        val px = minOf(size.width, size.height) / 14f
        val ox = (size.width - px * 14f) / 2f
        val oy = (size.height - px * 14f) / 2f
        fun b(x: Float, y: Float, w: Float, h: Float, c: Color) {
            drawRect(c, Offset(ox + x * px, oy + y * px), Size(w * px, h * px))
        }
        // Dark steel background
        drawRect(Color(0xFF1F2426))
        // Neck & collar
        b(5f, 11f, 4f, 3f, skin.copy(alpha = 0.85f))
        b(3f, 12f, 8f, 2f, Color(0xFF2B3033))
        // Face outline + skin
        b(3f, 2.5f, 8f, 9f, Color(0xFF0D0F10))
        b(3.6f, 3.2f, 6.8f, 7.6f, skin)
        // Determined shadow under jaw
        b(3.8f, 9.8f, 6.4f, 1f, Color(0xFF0D0F10).copy(alpha = 0.25f))
        // Heavy eyebrows & dark eyes
        b(4.3f, 5.6f, 2.2f, 0.8f, hair)
        b(7.5f, 5.6f, 2.2f, 0.8f, hair)
        b(4.7f, 6.6f, 1.4f, 1.2f, Color(0xFF0D0F10))
        b(7.9f, 6.6f, 1.4f, 1.2f, Color(0xFF0D0F10))
        // Scar + stern mouth
        b(8.2f, 8.2f, 0.6f, 1.4f, Color(0xFF7F1D1D).copy(alpha = 0.65f))
        b(5.6f, 9.1f, 2.8f, 0.6f, Color(0xFF5C2816))
        // Hair cap
        b(3f, 1.6f, 8f, 2.5f, hair)
        b(2.6f, 3.0f, 1.4f, 3.6f, hair)
        b(10f, 3.0f, 1.4f, 3.6f, hair)
        if (hairStyle == 1) {
            b(5.5f, 0.2f, 3f, 2.2f, hair)
        } else if (hairStyle == 5) {
            b(3.6f, 6.1f, 6.8f, 1.8f, Color(0xFF00E5FF).copy(alpha = 0.72f))
        }
    }
}

/**
 * Distinct gritty retro pixel-art weapon icon for Shop & Inventory cards.
 */
@Composable
fun PixelWeaponIcon(
    weaponId: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val px = minOf(size.width / 22f, size.height / 12f)
        val ox = (size.width - px * 22f) / 2f
        val oy = (size.height - px * 12f) / 2f
        fun b(x: Float, y: Float, w: Float, h: Float, c: Color) {
            drawRect(c, Offset(ox + x * px, oy + y * px), Size(w * px, h * px))
        }
        val outline = Color(0xFF0D0F10)
        val steel = Color(0xFF52585E)
        val darkSteel = Color(0xFF282C30)
        val lightSteel = Color(0xFF9CA3AF)
        val wood = Color(0xFF7C4A22)
        val woodDark = Color(0xFF4E2D12)
        val brass = Color(0xFFE5A93B)

        when (weaponId) {
            "rusty_pistol" -> {
                // Colt 1911 pistol
                b(6f, 3f, 10f, 4f, outline)
                b(6.5f, 3.5f, 9f, 2.8f, steel)
                b(7f, 3.7f, 6f, 1.0f, lightSteel)
                b(6f, 6.5f, 3.8f, 4.5f, outline)
                b(6.6f, 6.8f, 2.6f, 3.6f, wood)
                b(15.5f, 4.1f, 1.6f, 1.6f, darkSteel)
            }
            "smg_viper" -> {
                // Boxy Uzi SMG w/ extended mag
                b(3f, 3.5f, 13f, 4.5f, outline)
                b(3.6f, 4.1f, 11.8f, 3.2f, darkSteel)
                b(4.5f, 4.3f, 8f, 1.2f, steel)
                b(8.2f, 7.5f, 3.0f, 4.2f, outline)
                b(8.8f, 7.8f, 1.8f, 3.4f, steel)
                b(5.0f, 7.5f, 2.6f, 3.0f, darkSteel)
                b(16f, 4.8f, 3.4f, 1.8f, steel)
            }
            "shotgun_boom" -> {
                // Wooden-stock pump shotgun
                b(1f, 4.8f, 5.5f, 4.4f, outline)
                b(1.5f, 5.3f, 4.5f, 3.2f, wood)
                b(6f, 3.5f, 14.5f, 3.6f, outline)
                b(6.5f, 4.0f, 13.5f, 1.6f, lightSteel)
                b(6.5f, 5.6f, 11.5f, 1.1f, darkSteel)
                b(11.5f, 6.4f, 5.0f, 2.1f, woodDark)
                b(12.0f, 6.7f, 4.0f, 1.3f, wood)
            }
            "plasma_rifle" -> {
                // Iconic wooden-stock AK-47 with curved mag
                b(0.5f, 4.8f, 5.5f, 4.2f, outline)
                b(1.0f, 5.3f, 4.5f, 3.0f, wood)
                b(5.5f, 3.4f, 10.5f, 3.8f, outline)
                b(6.0f, 3.9f, 9.5f, 2.6f, darkSteel)
                b(11.8f, 4.0f, 4.0f, 2.4f, wood)
                b(16f, 4.2f, 5.2f, 1.7f, steel)
                b(19.5f, 2.8f, 1.1f, 1.8f, darkSteel)
                b(10.0f, 7.0f, 3.0f, 4.4f, outline)
                b(10.5f, 7.2f, 2.0f, 3.5f, steel)
                b(11.2f, 9.2f, 2.2f, 1.8f, steel)
            }
            "frost_cannon" -> {
                // Liquid nitrogen cryo cannon w/ pressurized cyan tank
                b(1.5f, 4.5f, 5f, 4f, woodDark)
                b(5.5f, 2.2f, 11f, 5.4f, outline)
                b(6.0f, 2.8f, 10f, 4.2f, Color(0xFF38BDF8))
                b(6.8f, 3.4f, 8.4f, 1.4f, Color(0xFFE0F2FE))
                b(16f, 3.6f, 5.0f, 3.4f, darkSteel)
                b(19.8f, 3.0f, 1.8f, 4.6f, Color(0xFF7DD3FC))
                b(7.2f, 7.2f, 3f, 3.6f, darkSteel)
            }
            "solar_railgun" -> {
                // Long SVD sniper rifle w/ optical scope
                b(0.5f, 5.2f, 5.2f, 3.8f, woodDark)
                b(1.0f, 5.6f, 4.2f, 2.8f, wood)
                b(5.2f, 4.4f, 16.5f, 2.6f, outline)
                b(5.8f, 4.9f, 15.2f, 1.4f, steel)
                b(11.5f, 4.7f, 4.0f, 1.8f, wood)
                // Scope mounted on top
                b(7.5f, 2.0f, 6.2f, 2.2f, darkSteel)
                b(12.8f, 2.2f, 1.2f, 1.8f, brass)
                b(9.4f, 6.8f, 2.6f, 3.4f, darkSteel)
            }
            "hunting_rifle" -> {
                // Classic wooden bolt-action hunting rifle
                b(0.5f, 5.2f, 6.2f, 3.8f, woodDark)
                b(1.0f, 5.6f, 5.2f, 2.8f, wood)
                b(6.5f, 4.6f, 14.5f, 2.2f, outline)
                b(7.0f, 5.0f, 13.5f, 1.2f, steel)
                b(9.5f, 3.8f, 1.6f, 1.2f, lightSteel) // bolt handle
                b(19.5f, 3.5f, 1.0f, 1.4f, darkSteel)
            }
            "dual_glocks" -> {
                // Pair of akimbo tactical pistols
                b(2.0f, 2.2f, 8.2f, 3.2f, outline)
                b(2.5f, 2.6f, 7.2f, 2.2f, darkSteel)
                b(2.2f, 5.0f, 2.8f, 3.0f, steel)
                b(11.5f, 4.0f, 8.5f, 3.2f, outline)
                b(12.0f, 4.4f, 7.5f, 2.2f, steel)
                b(11.8f, 6.8f, 2.8f, 3.0f, darkSteel)
                b(18.0f, 4.8f, 1.5f, 1.0f, brass)
            }
            "combat_saiga" -> {
                // Tactical box-mag Saiga-12 shotgun
                b(0.8f, 4.8f, 4.8f, 4.0f, darkSteel)
                b(5.4f, 3.4f, 11.2f, 3.8f, outline)
                b(5.9f, 3.9f, 10.2f, 2.6f, darkSteel)
                b(10.0f, 4.2f, 5.0f, 1.2f, Color(0xFFF97316))
                b(16.6f, 4.0f, 4.2f, 2.2f, steel)
                b(9.2f, 7.0f, 3.6f, 4.2f, outline)
                b(9.8f, 7.2f, 2.4f, 3.4f, steel)
            }
            "flamethrower_mk1" -> {
                // Heavy orange-tank flamethrower
                b(1.0f, 2.8f, 6.2f, 6.4f, outline)
                b(1.6f, 3.4f, 5.0f, 5.2f, Color(0xFFEA580C))
                b(2.2f, 4.0f, 3.8f, 1.6f, Color(0xFFFDE047))
                b(7.2f, 4.2f, 11.5f, 3.2f, outline)
                b(7.6f, 4.8f, 10.5f, 2.0f, darkSteel)
                b(18.5f, 3.6f, 2.6f, 4.4f, Color(0xFFFB923C))
                b(9.5f, 7.2f, 2.4f, 3.2f, steel)
            }
            "vss_vintorez" -> {
                // Suppressed VSS DMR w/ integrated barrel & scope
                b(0.5f, 5.0f, 5.4f, 4.0f, woodDark)
                b(1.0f, 5.4f, 4.4f, 2.8f, wood)
                b(5.6f, 4.2f, 8.2f, 3.0f, outline)
                b(6.1f, 4.6f, 7.2f, 2.0f, darkSteel)
                b(13.6f, 4.0f, 7.8f, 3.4f, Color(0xFF1F2937)) // thick silencer
                b(7.4f, 2.2f, 5.5f, 2.0f, darkSteel)
                b(12.2f, 2.4f, 1.1f, 1.5f, Color(0xFF22D3EE))
                b(9.6f, 7.0f, 2.6f, 3.6f, steel)
            }
            "m249_saw" -> {
                // Belt-fed LMG M249 w/ big olive ammo box
                b(1.0f, 4.6f, 4.6f, 3.8f, darkSteel)
                b(5.4f, 3.4f, 11.2f, 3.8f, outline)
                b(6.0f, 3.9f, 10.0f, 2.6f, steel)
                b(8.0f, 7.0f, 5.2f, 4.2f, Color(0xFF4D7C0F))
                b(10.0f, 5.6f, 3.2f, 1.6f, brass) // ammo belt
                b(16.6f, 4.2f, 4.8f, 1.8f, lightSteel)
                b(18.5f, 6.0f, 1.2f, 3.6f, darkSteel) // bipod
            }
            "barrett_50" -> {
                // Massive .50 cal anti-materiel sniper w/ muzzle brake
                b(0.5f, 4.8f, 4.8f, 3.8f, darkSteel)
                b(5.0f, 4.0f, 14.5f, 3.2f, outline)
                b(5.5f, 4.5f, 13.5f, 2.0f, steel)
                b(19.2f, 3.2f, 2.4f, 4.6f, darkSteel) // chunky muzzle brake
                b(19.6f, 3.8f, 1.6f, 3.4f, brass)
                b(7.2f, 1.8f, 7.0f, 2.2f, darkSteel)
                b(13.2f, 2.0f, 1.2f, 1.8f, brass)
                b(11.0f, 7.0f, 3.4f, 3.2f, steel)
            }
            "omega_annihilator" -> {
                // Heavy rotary Minigun "Мясорубка" w/ brass drum & crimson glow
                b(1.5f, 4.2f, 8.5f, 5.6f, outline)
                b(2.2f, 4.8f, 7.2f, 4.4f, Color(0xFF7F1D1D))
                b(5.5f, 8.2f, 5.2f, 3.6f, brass)
                b(10f, 3.4f, 11f, 1.6f, steel)
                b(10f, 5.4f, 11.4f, 1.6f, lightSteel)
                b(10f, 7.4f, 11f, 1.6f, steel)
                b(18.5f, 3.0f, 2.0f, 6.4f, Color(0xFFDC2626))
                b(13.5f, 3.0f, 1.5f, 6.4f, darkSteel)
            }
            else -> {
                // Admin RPG Launcher "Судный День"
                b(1f, 3.8f, 17f, 4.8f, outline)
                b(1.5f, 4.4f, 16f, 3.6f, Color(0xFF581C87))
                b(4f, 4.2f, 11f, 1.2f, brass)
                b(17.5f, 3.0f, 4.0f, 6.2f, Color(0xFFD946EF))
                b(19.5f, 3.8f, 2.0f, 4.6f, brass)
                b(7f, 8.0f, 2.6f, 3.2f, darkSteel)
            }
        }
    }
}

/**
 * Large crisp pixel-art character portrait for Character Creator, Profile, and Inventory.
 */
@Composable
fun PixelCharacterPreview(
    skinHex: String,
    hairStyle: Int,
    hairHex: String,
    outfitHex: String,
    weaponId: String = "rusty_pistol",
    armorHex: String? = null,
    wingsId: String = "",
    auraId: String = "",
    modifier: Modifier = Modifier
) {
    val skin = parseHexColor(skinHex, Color(0xFFF1C27D))
    val hair = parseHexColor(hairHex, Color(0xFF1F2937))
    val outfit = parseHexColor(outfitHex, Color(0xFF00E5FF))
    val armorColor = armorHex?.let { parseHexColor(it, outfit) }
    val weapon = GameCatalog.weaponById(weaponId)
    val wingsDef = ExtraCatalog.cosmeticById(wingsId)
    val auraDef = ExtraCatalog.cosmeticById(auraId)

    Canvas(modifier = modifier) {
        val px = minOf(size.width, size.height) / 18f
        val ox = (size.width - px * 18f) / 2f
        val oy = (size.height - px * 18f) / 2f
        fun block(gx: Float, gy: Float, gw: Float, gh: Float, c: Color) {
            drawRect(c, Offset(ox + gx * px, oy + gy * px), Size(gw * px, gh * px))
        }

        if (auraDef != null) {
            drawCircle(Color(auraDef.colorHex).copy(alpha = 0.24f), radius = 8.4f * px, center = Offset(ox + 9f * px, oy + 9.5f * px))
            drawCircle(Color(auraDef.secondaryHex).copy(alpha = 0.72f), radius = 8.2f * px, center = Offset(ox + 9f * px, oy + 9.5f * px), style = Stroke(px * 0.5f))
        }

        if (wingsDef != null) {
            val w1 = Color(wingsDef.colorHex)
            val w2 = Color(wingsDef.secondaryHex)
            block(0.5f, 7.2f, 4.8f, 2.2f, w1)
            block(1.2f, 9.4f, 4.0f, 2.0f, w2)
            block(2.0f, 11.4f, 3.2f, 1.5f, w1)
            block(12.7f, 7.2f, 4.8f, 2.2f, w1)
            block(12.8f, 9.4f, 4.0f, 2.0f, w2)
            block(12.8f, 11.4f, 3.2f, 1.5f, w1)
        }

        drawOval(Color.Black.copy(alpha = 0.5f), Offset(ox + 4f * px, oy + 15.6f * px), Size(10f * px, 2f * px))
        block(6f, 13f, 2.5f, 3f, Color(0xFF1F2426))
        block(9.5f, 13f, 2.5f, 3f, Color(0xFF1F2426))
        block(6f, 15.2f, 2.7f, 1f, Color(0xFF0D0F10))
        block(9.3f, 15.2f, 2.7f, 1f, Color(0xFF0D0F10))

        block(5f, 8.5f, 8f, 4.8f, Color(0xFF0B101A))
        block(5.5f, 9f, 7f, 4f, outfit)
        if (armorColor != null) {
            block(6f, 9.2f, 6f, 2.6f, armorColor)
            block(7.5f, 9.8f, 3f, 1.2f, Color.White.copy(alpha = 0.3f))
        }
        block(5.5f, 12.2f, 7f, 0.8f, Color(0xFF334155))
        block(8.2f, 12.1f, 1.6f, 1f, Color(0xFFD9A326))

        block(3.8f, 9.2f, 1.7f, 3.2f, outfit)
        block(3.8f, 11.8f, 1.7f, 1.2f, skin)
        block(12.5f, 9.2f, 1.7f, 3.2f, outfit)
        block(12.5f, 11.8f, 1.7f, 1.2f, skin)

        block(5f, 2.5f, 8f, 6.4f, Color(0xFF0B101A))
        block(5.5f, 3f, 7f, 5.4f, skin)
        block(6.8f, 5.5f, 1.3f, 1.5f, Color(0xFF0F172A))
        block(9.9f, 5.5f, 1.3f, 1.5f, Color(0xFF0F172A))
        block(7.2f, 5.7f, 0.5f, 0.5f, Color.White)
        block(10.3f, 5.7f, 0.5f, 0.5f, Color.White)
        block(8.2f, 7.3f, 1.8f, 0.5f, Color(0xFF7C2D12).copy(alpha = 0.55f))

        when (hairStyle % 6) {
            0 -> { block(5f, 2f, 8f, 2.1f, hair); block(5f, 3.5f, 1.2f, 2.0f, hair); block(11.8f, 3.5f, 1.2f, 2.0f, hair) }
            1 -> { block(7.4f, 0.5f, 3.2f, 2.6f, hair); block(8.0f, 0.0f, 2.0f, 1.0f, hair); block(5.3f, 2.6f, 7.4f, 1.2f, hair) }
            2 -> { block(5.0f, 1.7f, 8f, 1.9f, hair); block(5.5f, 1.0f, 1.5f, 1f, hair); block(8.0f, 0.8f, 2.0f, 1.1f, hair); block(11.0f, 1.0f, 1.5f, 1f, hair) }
            3 -> { block(4.5f, 1.9f, 9f, 2.3f, hair); block(4.2f, 3.5f, 1.6f, 5.2f, hair); block(12.2f, 3.5f, 1.6f, 5.2f, hair) }
            4 -> { block(4.8f, 1.8f, 8.4f, 2.2f, hair); block(4.5f, 3.6f, 9.8f, 1.0f, Color(0xFF0F172A)); block(7.8f, 2.3f, 2.4f, 1.1f, Color(0xFFFFB800)) }
            5 -> { block(4.6f, 1.6f, 8.8f, 3.8f, hair); block(5.8f, 4.9f, 6.4f, 1.6f, Color(0xFF00E5FF).copy(alpha = 0.78f)); block(6.4f, 5.1f, 2.4f, 0.5f, Color.White.copy(alpha = 0.6f)) }
        }

        val wc = Color(weapon.bulletColor)
        block(12.4f, 10.6f, 4.2f, 1.5f, Color(0xFF1F2426))
        block(13.2f, 10.8f, 2.8f, 0.8f, wc)
        if (weapon.mapWipe) {
            block(12.0f, 9.8f, 5.6f, 2.8f, Color(0xFFD946EF))
            block(14.5f, 9.5f, 2.5f, 3.4f, Color(0xFFFFB800))
        } else if (weapon.oneShot) {
            block(12.2f, 10.0f, 5.2f, 2.4f, Color(0xFFFF1744))
            block(14.8f, 9.8f, 2.2f, 2.8f, Color(0xFFFFB800))
        } else if (weapon.piercing) {
            block(15.6f, 10.3f, 2.0f, 1.8f, Color(0xFFFFB800))
        }
    }
}

fun DrawScope.drawGroundDecal(d: GroundDecal) {
    val alpha = (d.life / d.maxLife).coerceIn(0f, 1f) * 0.78f
    if (d.isBones) {
        // Scattered pale skeleton rib/femur bone shards
        drawLine(Color(0xFFD6D3D1).copy(alpha = alpha), Offset(d.x - 10f, d.y - 4f), Offset(d.x + 8f, d.y + 5f), strokeWidth = 3.5f)
        drawLine(Color(0xFFA8A29E).copy(alpha = alpha), Offset(d.x - 6f, d.y + 7f), Offset(d.x + 9f, d.y - 5f), strokeWidth = 2.8f)
        drawCircle(Color(0xFFE7E5E4).copy(alpha = alpha), radius = 4f, center = Offset(d.x - 8f, d.y - 2f))
    } else {
        drawOval(Color(d.color).copy(alpha = alpha), Offset(d.x - d.radius, d.y - d.radius * 0.7f), Size(d.radius * 2f, d.radius * 1.4f))
    }
}

fun DrawScope.drawTopDownPlayer(
    x: Float,
    y: Float,
    aimAngle: Float,
    walkCycle: Float,
    isMoving: Boolean,
    skinHex: String,
    hairStyle: Int,
    hairHex: String,
    outfitHex: String,
    weaponId: String,
    hitFlash: Float,
    muzzleFlash: Float,
    isLocal: Boolean,
    wingsId: String = "",
    auraId: String = "",
    domeActive: Boolean = false,
    rageActive: Boolean = false,
    pulse: Float = 0.5f
) {
    val skin = if (hitFlash > 0f) Color.White else parseHexColor(skinHex, Color(0xFFF1C27D))
    val hair = if (hitFlash > 0f) Color.White else parseHexColor(hairHex, Color(0xFF7F1D1D))
    val outfit = if (hitFlash > 0f) Color.White else parseHexColor(outfitHex, Color(0xFF3F4B52))
    val weapon = GameCatalog.weaponById(weaponId)
    val bob = if (isMoving) sin(walkCycle) * 2.5f else 0f
    val legSwing = if (isMoving) sin(walkCycle) * 5f else 0f

    val auraDef = ExtraCatalog.cosmeticById(auraId)
    if (auraDef != null) {
        drawCircle(Color(auraDef.colorHex).copy(alpha = 0.20f + pulse * 0.14f), radius = 32f + pulse * 4f, center = Offset(x, y))
        drawCircle(Color(auraDef.secondaryHex).copy(alpha = 0.72f), radius = 31f + pulse * 4f, center = Offset(x, y), style = Stroke(2.6f))
    }
    if (rageActive) {
        drawCircle(Color(0xFFA855F7).copy(alpha = 0.30f + pulse * 0.15f), radius = 38f, center = Offset(x, y))
        drawCircle(Color(0xFFD946EF), radius = 38f, center = Offset(x, y), style = Stroke(3f))
    }

    // Crisp grounded shadow
    drawOval(Color.Black.copy(alpha = 0.58f), Offset(x - 16f, y + 6f), Size(32f, 18f))
    if (isLocal) {
        drawCircle(Color(0xFFFFD580).copy(alpha = 0.22f), radius = 24f, center = Offset(x, y), style = Stroke(2f))
    }

    val angleDeg = (aimAngle * 180.0 / PI).toFloat()
    rotate(degrees = angleDeg, pivot = Offset(x, y)) {
        val wingsDef = ExtraCatalog.cosmeticById(wingsId)
        if (wingsDef != null) {
            val flap = sin(walkCycle * 1.4f + pulse * 3f) * 4f
            drawRect(Color(wingsDef.colorHex), Offset(x - 20f, y - 26f - flap), Size(14f, 13f))
            drawRect(Color(wingsDef.secondaryHex), Offset(x - 24f, y - 22f - flap), Size(8f, 9f))
            drawRect(Color(wingsDef.colorHex), Offset(x - 20f, y + 13f + flap), Size(14f, 13f))
            drawRect(Color(wingsDef.secondaryHex), Offset(x - 24f, y + 13f + flap), Size(8f, 9f))
        }
        // Survivor boots
        drawRect(Color(0xFF1A1D1F), Offset(x - 9f + legSwing, y - 12f), Size(8f, 6f))
        drawRect(Color(0xFF1A1D1F), Offset(x - 9f - legSwing, y + 6f), Size(8f, 6f))
        // Backpack on back
        drawRect(Color(0xFF111315), Offset(x - 17f, y - 9f + bob * 0.3f), Size(8f, 18f))
        drawRect(Color(0xFF5A4632), Offset(x - 15.5f, y - 7.5f + bob * 0.3f), Size(5.5f, 15f))
        // Shoulders & survivor jacket
        drawRoundRect(Color(0xFF0D0F10), Offset(x - 12f, y - 14f + bob * 0.3f), Size(22f, 28f), CornerRadius(5f))
        drawRoundRect(outfit, Offset(x - 10f, y - 12f + bob * 0.3f), Size(18f, 24f), CornerRadius(4f))

        // Distinct top-down weapon silhouette per firearm!
        val outlineCol = Color(0xFF0B0D0E)
        val steelCol = Color(0xFF4B5563)
        val woodCol = Color(0xFF7C4A22)
        val brassCol = Color(0xFFE5A93B)
        val barrelLen = when (weapon.id) {
            "admin_reaper", "omega_annihilator" -> 34f
            "barrett_50" -> 39f
            "solar_railgun", "vss_vintorez" -> 36f
            "m249_saw" -> 31f
            "plasma_rifle", "combat_saiga", "flamethrower_mk1" -> 27f
            "hunting_rifle" -> 29f
            "frost_cannon" -> 25f
            "shotgun_boom" -> 24f
            "smg_viper", "dual_glocks" -> 20f
            else -> 16f
        }
        when (weapon.id) {
            "rusty_pistol" -> {
                drawRect(outlineCol, Offset(x + 5f, y + 3.5f), Size(13f, 7f))
                drawRect(steelCol, Offset(x + 6f, y + 4.5f), Size(11f, 5f))
            }
            "hunting_rifle" -> {
                drawRect(woodCol, Offset(x - 3f, y + 4f), Size(11f, 6f))
                drawRect(outlineCol, Offset(x + 6f, y + 3.8f), Size(26f, 6.5f))
                drawRect(steelCol, Offset(x + 7f, y + 4.8f), Size(24f, 4.5f))
            }
            "dual_glocks" -> {
                drawRect(outlineCol, Offset(x + 5f, y - 9.5f), Size(13f, 6.5f))
                drawRect(steelCol, Offset(x + 6f, y - 8.5f), Size(11f, 4.5f))
                drawRect(outlineCol, Offset(x + 5f, y + 3.5f), Size(13f, 6.5f))
                drawRect(steelCol, Offset(x + 6f, y + 4.5f), Size(11f, 4.5f))
            }
            "smg_viper" -> {
                drawRect(outlineCol, Offset(x + 4f, y + 2.5f), Size(17f, 9f))
                drawRect(Color(0xFF282C30), Offset(x + 5f, y + 3.5f), Size(15f, 7f))
                drawRect(steelCol, Offset(x + 17f, y + 5f), Size(4f, 4f))
            }
            "shotgun_boom" -> {
                drawRect(woodCol, Offset(x - 2f, y + 4f), Size(10f, 6f))
                drawRect(outlineCol, Offset(x + 5f, y + 2.5f), Size(20f, 9f))
                drawRect(Color(0xFF9CA3AF), Offset(x + 6f, y + 3.8f), Size(18f, 3f))
                drawRect(Color(0xFF9CA3AF), Offset(x + 6f, y + 7.2f), Size(18f, 3f))
            }
            "combat_saiga" -> {
                drawRect(outlineCol, Offset(x + 3f, y + 2.5f), Size(25f, 9f))
                drawRect(Color(0xFF282C30), Offset(x + 4f, y + 3.5f), Size(23f, 7f))
                drawRect(Color(0xFFF97316), Offset(x + 10f, y + 3.5f), Size(7f, 2.5f))
            }
            "flamethrower_mk1" -> {
                drawRect(outlineCol, Offset(x + 2f, y + 1.5f), Size(26f, 11f))
                drawRect(Color(0xFFEA580C), Offset(x + 4f, y + 2.5f), Size(11f, 9f))
                drawRect(Color(0xFF282C30), Offset(x + 15f, y + 4f), Size(11f, 6f))
                drawRect(Color(0xFFFDE047), Offset(x + 25f, y + 3f), Size(4f, 8f))
            }
            "plasma_rifle" -> { // AK-47
                drawRect(woodCol, Offset(x - 3f, y + 4f), Size(10f, 6f))
                drawRect(outlineCol, Offset(x + 5f, y + 3f), Size(24f, 8f))
                drawRect(Color(0xFF282C30), Offset(x + 6f, y + 4f), Size(13f, 6f))
                drawRect(woodCol, Offset(x + 14f, y + 4f), Size(6f, 6f))
                drawRect(steelCol, Offset(x + 20f, y + 5f), Size(8f, 4f))
            }
            "frost_cannon" -> { // Nitrogen cryo gun w/ side cyan tank
                drawRect(outlineCol, Offset(x + 4f, y + 1.5f), Size(22f, 11f))
                drawRect(Color(0xFF38BDF8), Offset(x + 6f, y + 2.5f), Size(12f, 9f))
                drawRect(Color(0xFF282C30), Offset(x + 18f, y + 3.5f), Size(8f, 7f))
            }
            "solar_railgun" -> { // Long SVD sniper w/ scope
                drawRect(woodCol, Offset(x - 4f, y + 4f), Size(12f, 6f))
                drawRect(outlineCol, Offset(x + 6f, y + 3.5f), Size(32f, 7f))
                drawRect(steelCol, Offset(x + 7f, y + 4.5f), Size(30f, 5f))
                drawRect(brassCol, Offset(x + 10f, y + 2f), Size(9f, 3f))
            }
            "vss_vintorez" -> { // Suppressed DMR w/ cyan scope glint
                drawRect(woodCol, Offset(x - 3f, y + 4f), Size(10f, 6f))
                drawRect(outlineCol, Offset(x + 5f, y + 3f), Size(30f, 8f))
                drawRect(Color(0xFF1F2937), Offset(x + 6f, y + 4f), Size(28f, 6f))
                drawRect(Color(0xFF22D3EE), Offset(x + 11f, y + 2f), Size(8f, 2.5f))
            }
            "m249_saw" -> { // Belt-fed LMG w/ olive ammo box
                drawRect(outlineCol, Offset(x + 2f, y + 2f), Size(30f, 10f))
                drawRect(steelCol, Offset(x + 4f, y + 3.2f), Size(26f, 7.6f))
                drawRect(Color(0xFF4D7C0F), Offset(x + 9f, y + 10.5f), Size(9f, 6f))
                drawRect(brassCol, Offset(x + 11f, y + 8f), Size(5f, 3f))
            }
            "barrett_50" -> { // Heavy .50 cal w/ muzzle brake
                drawRect(outlineCol, Offset(x + 2f, y + 2.8f), Size(38f, 8.4f))
                drawRect(steelCol, Offset(x + 4f, y + 3.8f), Size(32f, 6.4f))
                drawRect(brassCol, Offset(x + 11f, y + 2f), Size(10f, 2.8f))
                drawRect(Color(0xFF282C30), Offset(x + 35f, y + 1.8f), Size(6f, 10.4f))
            }
            "omega_annihilator" -> { // Giant rotary Minigun
                drawRect(outlineCol, Offset(x + 2f, y + 1f), Size(34f, 13f))
                drawRect(Color(0xFF7F1D1D), Offset(x + 3f, y + 2.5f), Size(13f, 10f))
                drawRect(brassCol, Offset(x + 5f, y + 11f), Size(9f, 5f))
                drawRect(Color(0xFF9CA3AF), Offset(x + 16f, y + 2.5f), Size(19f, 2.5f))
                drawRect(Color(0xFFDC2626), Offset(x + 16f, y + 6.2f), Size(19f, 2.5f))
                drawRect(Color(0xFF9CA3AF), Offset(x + 16f, y + 10f), Size(19f, 2.5f))
            }
            else -> { // Admin RPG Launcher
                drawRect(outlineCol, Offset(x + 0f, y + 1f), Size(35f, 12f))
                drawRect(Color(0xFF581C87), Offset(x + 1f, y + 2.5f), Size(32f, 9f))
                drawRect(brassCol, Offset(x + 10f, y + 2.5f), Size(12f, 3f))
                drawRect(Color(0xFFD946EF), Offset(x + 31f, y + 1.5f), Size(6f, 11f))
            }
        }

        // Bright warm muzzle flash
        if (muzzleFlash > 0f) {
            drawCircle(Color(0xFFFFF8DC), radius = 11f, center = Offset(x + barrelLen + 9f, y + 7.5f))
            drawCircle(Color(0xFFFFB74D).copy(alpha = 0.72f), radius = 18f, center = Offset(x + barrelLen + 9f, y + 7.5f))
        }

        // Head
        drawCircle(Color(0xFF0D0F10), radius = 11.5f, center = Offset(x, y + bob * 0.25f))
        drawCircle(skin, radius = 9.8f, center = Offset(x, y + bob * 0.25f))
        drawArc(
            color = hair,
            startAngle = 95f,
            sweepAngle = 170f,
            useCenter = true,
            topLeft = Offset(x - 10f, y - 10f + bob * 0.25f),
            size = Size(20f, 20f)
        )
        if (hairStyle == 1) {
            drawRect(hair, Offset(x - 8f, y - 2.5f + bob * 0.25f), Size(14f, 5f))
        } else if (hairStyle == 5) {
            drawRect(Color(0xFF00E5FF), Offset(x + 4f, y - 6f + bob * 0.25f), Size(4f, 12f))
        }
    }

    if (domeActive) {
        drawCircle(Color(0xFF22C55E).copy(alpha = 0.16f), radius = 68f, center = Offset(x, y))
        drawCircle(Color(0xFF22C55E).copy(alpha = 0.85f), radius = 68f, center = Offset(x, y), style = Stroke(4f))
    }
}

fun DrawScope.drawPixelChest(chest: RoomChest, pulse: Float) {
    val x = chest.x.toFloat()
    val y = chest.y.toFloat()
    val glow = when (chest.tier) {
        "GOLD" -> Color(0xFFFFE082)
        "SILVER" -> Color(0xFFBFDBFE)
        else -> Color(0xFFFCD34D)
    }
    if (!chest.opened) {
        drawCircle(glow.copy(alpha = 0.16f + pulse * 0.10f), radius = 32f + pulse * 5f, center = Offset(x, y))
    }
    val tex = when {
        chest.opened -> WorldTextures.chestOpen
        chest.tier == "GOLD" -> WorldTextures.chestGold
        chest.tier == "SILVER" -> WorldTextures.chestSilver
        else -> WorldTextures.chestWood
    }
    drawRect(Color.Black.copy(alpha = 0.55f), Offset(x - 19f, y - 9f), Size(42f, 29f))
    drawImage(
        image = tex,
        dstOffset = IntOffset((x - 21f).roundToInt(), (y - 17f).roundToInt()),
        dstSize = IntSize(42, 34),
        filterQuality = FilterQuality.None
    )
}

/**
 * Gritty retro enemies:
 * - CHARGER / MINION / TANK -> ZOMBIES (olive rotten skin, reaching arms, bloodstained rags)
 * - GUNNER -> SHOOTING SKELETON (cracked bone skull, ribcage, rifle firing glowing bone rounds)
 */
fun DrawScope.drawEnemySprite(e: GameEnemy) {
    val angleDeg = (e.angle * 180.0 / PI).toFloat()
    drawOval(Color.Black.copy(alpha = 0.52f), Offset(e.x - e.radius, e.y + e.radius * 0.35f), Size(e.radius * 2f, e.radius * 0.9f))

    if (e.kind == EnemyKind.GUNNER) {
        // --- SHOOTING SKELETON ---
        val bone = when {
            e.hitFlash > 0f -> Color.White
            e.slowTimer > 0f -> Color(0xFFBAE6FD)
            else -> Color(0xFFE7E5E4)
        }
        val ribShade = if (e.hitFlash > 0f) Color.White else Color(0xFF9CA3AF)
        rotate(degrees = angleDeg, pivot = Offset(e.x, e.y)) {
            // Bony shoulders & ribcage
            drawRoundRect(Color(0xFF0D0F10), Offset(e.x - 10f, e.y - 12f), Size(18f, 24f), CornerRadius(4f))
            drawRect(ribShade, Offset(e.x - 7f, e.y - 9f), Size(12f, 4f))
            drawRect(ribShade, Offset(e.x - 7f, e.y - 2f), Size(12f, 4f))
            drawRect(ribShade, Offset(e.x - 7f, e.y + 5f), Size(12f, 4f))
            // Bony arm holding rusted rifle
            drawRect(bone, Offset(e.x + 2f, e.y + 5f), Size(12f, 4f))
            drawRect(Color(0xFF111315), Offset(e.x + 5f, e.y + 4f), Size(22f, 7f))
            drawRect(Color(0xFF4B5563), Offset(e.x + 6f, e.y + 5f), Size(20f, 5f))
            drawRect(Color(0xFFBCEE68), Offset(e.x + 22f, e.y + 6f), Size(4f, 3f))
            // Pale cracked skull
            drawCircle(Color(0xFF0D0F10), radius = 11.2f, center = Offset(e.x, e.y))
            drawCircle(bone, radius = 9.4f, center = Offset(e.x, e.y))
            // Dark hollow eye sockets
            drawRect(Color(0xFF111315), Offset(e.x + 2f, e.y - 5.5f), Size(4.5f, 4f))
            drawRect(Color(0xFF111315), Offset(e.x + 2f, e.y + 1.5f), Size(4.5f, 4f))
            // Eerie sickly-green glowing pupil dots
            drawRect(Color(0xFFBCEE68), Offset(e.x + 4f, e.y - 4.2f), Size(2f, 2f))
            drawRect(Color(0xFFBCEE68), Offset(e.x + 4f, e.y + 2.8f), Size(2f, 2f))
        }
    } else {
        // --- ZOMBIE (Shambler / Fast Ghoul / Brute Riot Zombie) ---
        val skin = when {
            e.hitFlash > 0f -> Color.White
            e.slowTimer > 0f -> Color(0xFF7DD3FC)
            e.kind == EnemyKind.TANK -> Color(0xFF4E6B47)
            e.kind == EnemyKind.MINION -> Color(0xFF738262)
            else -> Color(0xFF637A55)
        }
        val clothes = when {
            e.hitFlash > 0f -> Color.White
            e.kind == EnemyKind.TANK -> Color(0xFF262A2E) // Dark riot gear
            e.kind == EnemyKind.MINION -> Color(0xFF52342A)
            else -> Color(0xFF3E4239) // Tattered rags
        }
        val r = e.radius
        rotate(degrees = angleDeg, pivot = Offset(e.x, e.y)) {
            // Outstretched reaching zombie arms!
            drawRect(Color(0xFF0D0F10), Offset(e.x + 2f, e.y - r - 1f), Size(r * 1.15f, 7f))
            drawRect(skin, Offset(e.x + 3f, e.y - r + 0.5f), Size(r * 1.0f, 4f))
            drawRect(Color(0xFF0D0F10), Offset(e.x + 2f, e.y + r - 6f), Size(r * 1.15f, 7f))
            drawRect(skin, Offset(e.x + 3f, e.y + r - 4.5f), Size(r * 1.0f, 4f))
            // Broad torn shirt torso
            drawRoundRect(Color(0xFF0D0F10), Offset(e.x - r * 0.85f, e.y - r * 0.9f), Size(r * 1.6f, r * 1.8f), CornerRadius(5f))
            drawRoundRect(clothes, Offset(e.x - r * 0.72f, e.y - r * 0.76f), Size(r * 1.35f, r * 1.52f), CornerRadius(4f))
            // Blood stain smear on chest/mouth
            drawRect(Color(0xFF7F1D1D).copy(alpha = 0.8f), Offset(e.x + r * 0.1f, e.y - 4f), Size(7f, 8f))
            // Decaying zombie head
            drawCircle(Color(0xFF0D0F10), radius = r * 0.68f, center = Offset(e.x + 1f, e.y))
            drawCircle(skin, radius = r * 0.56f, center = Offset(e.x + 1f, e.y))
            // Hollow staring undead eyes
            drawRect(Color(0xFF111315), Offset(e.x + r * 0.25f, e.y - 5f), Size(4f, 3.5f))
            drawRect(Color(0xFF111315), Offset(e.x + r * 0.25f, e.y + 1.5f), Size(4f, 3.5f))
            if (e.kind == EnemyKind.TANK) {
                drawRect(Color(0xFFDC2626), Offset(e.x + r * 0.30f, e.y - 4f), Size(2.5f, 2f))
                drawRect(Color(0xFFDC2626), Offset(e.x + r * 0.30f, e.y + 2f), Size(2.5f, 2f))
                // Heavy shoulder plates
                drawRect(Color(0xFF3F454A), Offset(e.x - 10f, e.y - r - 2f), Size(14f, 6f))
                drawRect(Color(0xFF3F454A), Offset(e.x - 10f, e.y + r - 4f), Size(14f, 6f))
            }
        }
    }

    if (e.hp < e.maxHp) {
        val bw = e.radius * 2.3f
        val pct = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
        drawRect(Color(0xFF0D0F10), Offset(e.x - bw / 2f, e.y - e.radius - 11f), Size(bw, 5f))
        drawRect(if (e.kind == EnemyKind.GUNNER) Color(0xFFBCEE68) else Color(0xFFDC2626), Offset(e.x - bw / 2f + 1f, e.y - e.radius - 10f), Size((bw - 2f) * pct, 3f))
    }
}

/**
 * Giant Mutant ZOMBIE Boss (hulking undead hulk with stitched flesh, toxic veins, bloody jaws,
 * or radiant Golden Plague Zombie when isGolden == true).
 */
fun DrawScope.drawBossSprite(boss: BossEntity, bossType: String, pulse: Float, playerX: Float = 0f, playerY: Float = 0f) {
    if (!boss.alive) return
    val x = boss.x
    val y = boss.y
    val flesh = when {
        boss.hitFlash > 0f -> Color.White
        boss.isGolden -> Color(0xFFD9A326)
        boss.slowTimer > 0f -> Color(0xFF38BDF8)
        bossType == "MECHA" -> Color(0xFF476357)
        bossType == "TITAN" -> Color(0xFF6B5342)
        else -> Color(0xFF4F6B43)
    }
    val veinColor = when {
        boss.isGolden -> Color(0xFFFFF59D)
        boss.phase == 3 -> Color(0xFFFF1744)
        boss.phase == 2 -> Color(0xFFFF9800)
        else -> Color(0xFF84CC16)
    }
    if (boss.isGolden) {
        drawCircle(Color(0xFFFFB800).copy(alpha = 0.24f + pulse * 0.16f), radius = 68f + pulse * 10f, center = Offset(x, y))
        drawCircle(Color(0xFFFDE047), radius = 65f, center = Offset(x, y), style = Stroke(3.5f))
    }

    if (boss.telegraphTimer > 0f) {
        when (boss.ability) {
            "NOVA" -> {
                drawCircle(Color(0xFFDC2626).copy(alpha = 0.22f + pulse * 0.14f), radius = 220f, center = Offset(x, y))
                drawCircle(Color(0xFFDC2626), radius = 220f, center = Offset(x, y), style = Stroke(3.5f))
            }
            "BARRAGE" -> drawCircle(Color(0xFF84CC16).copy(alpha = 0.35f), radius = 64f, center = Offset(x, y), style = Stroke(4f))
            "CHARGE" -> {
                drawCircle(Color(0xFFFFB800).copy(alpha = 0.45f), radius = 58f, center = Offset(x, y), style = Stroke(4f))
                if (playerX != 0f || playerY != 0f) {
                    drawLine(Color(0xFFFF3B5C).copy(alpha = 0.72f), Offset(x, y), Offset(playerX, playerY), strokeWidth = 6f)
                }
            }
            "SUMMON" -> drawCircle(Color(0xFF22C55E).copy(alpha = 0.35f), radius = 78f, center = Offset(x, y), style = Stroke(4f))
        }
    }
    if (boss.novaRadius > 0f) {
        drawCircle(Color(0xFF84CC16).copy(alpha = 0.58f), radius = boss.novaRadius, center = Offset(x, y), style = Stroke(12f))
    }

    // Massive dark drop shadow
    drawOval(Color.Black.copy(alpha = 0.65f), Offset(x - 48f, y + 18f), Size(96f, 38f))
    // Hulking undead shoulders & clawed arms
    drawRoundRect(Color(0xFF0D0F10), Offset(x - 52f, y - 24f), Size(18f, 48f), CornerRadius(6f))
    drawRoundRect(flesh, Offset(x - 49f, y - 21f), Size(14f, 42f), CornerRadius(5f))
    drawRoundRect(Color(0xFF0D0F10), Offset(x + 34f, y - 24f), Size(18f, 48f), CornerRadius(6f))
    drawRoundRect(flesh, Offset(x + 35f, y - 21f), Size(14f, 42f), CornerRadius(5f))
    // Bloodied fists
    drawRect(Color(0xFF7F1D1D), Offset(x - 49f, y + 14f), Size(14f, 8f))
    drawRect(Color(0xFF7F1D1D), Offset(x + 35f, y + 14f), Size(14f, 8f))

    // Massive stitched torso & torn overalls
    drawRoundRect(Color(0xFF0D0F10), Offset(x - 40f, y - 40f), Size(80f, 80f), CornerRadius(14f))
    drawRoundRect(flesh, Offset(x - 36f, y - 36f), Size(72f, 72f), CornerRadius(11f))
    drawRect(if (boss.isGolden) Color(0xFF78350F) else Color(0xFF282C30), Offset(x - 34f, y + 8f), Size(68f, 26f))
    // Exposed glowing mutant rib/vein cracks
    drawCircle(veinColor.copy(alpha = 0.85f), radius = 12f + pulse * 3f, center = Offset(x, y - 4f))
    drawLine(Color(0xFF111315), Offset(x - 24f, y - 16f), Offset(x + 20f, y + 14f), strokeWidth = 3f)
    // Bloodied roaring jaw + eyes
    drawRect(Color(0xFF111315), Offset(x - 18f, y - 26f), Size(11f, 9f))
    drawRect(Color(0xFF111315), Offset(x + 7f, y - 26f), Size(11f, 9f))
    drawRect(veinColor, Offset(x - 14f, y - 23f), Size(5f, 4f))
    drawRect(veinColor, Offset(x + 9f, y - 23f), Size(5f, 4f))
    drawRect(Color(0xFF7F1D1D), Offset(x - 16f, y - 14f), Size(32f, 8f))
    drawRect(Color(0xFFE7E5E4), Offset(x - 12f, y - 14f), Size(5f, 4f))
    drawRect(Color(0xFFE7E5E4), Offset(x + 7f, y - 14f), Size(5f, 4f))
}

fun DrawScope.drawCompanionDrone(x: Float, y: Float, angle: Float, colorHex: Long, pulse: Float) {
    val c = Color(colorHex)
    drawCircle(c.copy(alpha = 0.22f + pulse * 0.12f), radius = 18f, center = Offset(x, y))
    val deg = (angle * 180.0 / PI).toFloat()
    rotate(degrees = deg, pivot = Offset(x, y)) {
        drawRoundRect(Color(0xFF0D0F10), Offset(x - 11f, y - 11f), Size(22f, 22f), CornerRadius(6f))
        drawRoundRect(c, Offset(x - 9f, y - 9f), Size(18f, 18f), CornerRadius(5f))
        drawRect(Color(0xFFFFF8E1), Offset(x + 4f, y - 3f), Size(8f, 6f))
    }
}

fun DrawScope.drawTeleporterPad(x: Float, y: Float, colorHex: Long, timeSec: Float) {
    val c = Color(colorHex)
    drawCircle(c.copy(alpha = 0.20f), radius = 36f, center = Offset(x, y))
    drawCircle(c, radius = 34f, center = Offset(x, y), style = Stroke(4f))
    rotate(degrees = timeSec * 120f, pivot = Offset(x, y)) {
        drawRect(c.copy(alpha = 0.7f), Offset(x - 14f, y - 14f), Size(28f, 28f), style = Stroke(3f))
    }
    drawCircle(Color.White.copy(alpha = 0.8f), radius = 6f, center = Offset(x, y))
}

fun DrawScope.drawTrapPad(t: com.example.data.model.TrapPad, active: Boolean, warning: Boolean) {
    val baseCol = when {
        active -> Color(0xFFFF1744)
        warning -> Color(0xFFFFB800)
        else -> Color(0xFF3F454A)
    }
    drawRect(baseCol.copy(alpha = if (active) 0.50f else if (warning) 0.30f else 0.42f), Offset(t.x, t.y), Size(t.w, t.h))
    drawRect(baseCol, Offset(t.x, t.y), Size(t.w, t.h), style = Stroke(3f))
    if (active) {
        val step = 24f
        var py = t.y + 12f
        while (py < t.y + t.h - 8f) {
            var px = t.x + 12f
            while (px < t.x + t.w - 8f) {
                drawCircle(Color(0xFFE7E5E4), radius = 4f, center = Offset(px, py))
                px += step
            }
            py += step
        }
    }
}

fun DrawScope.drawBreakableWall(bw: com.example.game.RuntimeBreakable) {
    if (bw.broken) return
    val hpFrac = (bw.hp.toFloat() / bw.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    drawRect(Color.Black.copy(alpha = 0.5f), Offset(bw.x + 5f, bw.y + 6f), Size(bw.w, bw.h))
    drawImage(
        image = WorldTextures.breakableBarrel,
        dstOffset = IntOffset(bw.x.roundToInt(), bw.y.roundToInt()),
        dstSize = IntSize(bw.w.roundToInt(), bw.h.roundToInt()),
        filterQuality = FilterQuality.None
    )
    if (hpFrac < 0.85f) {
        drawLine(Color(0xFF0E100F), Offset(bw.x + 12f, bw.y + 10f), Offset(bw.x + bw.w - 14f, bw.y + bw.h - 10f), strokeWidth = 3f)
    }
    if (hpFrac < 1f) {
        drawRect(Color(0xFF0E100F), Offset(bw.x + 4f, bw.y - 10f), Size(bw.w - 8f, 6f))
        drawRect(Color(0xFFFFB800), Offset(bw.x + 5f, bw.y - 9f), Size((bw.w - 10f) * hpFrac, 4f))
    }
}

fun DrawScope.drawRemotePlayer(rp: RoomPlayer) {
    if (!rp.alive) return
    val x = rp.x.toFloat()
    val y = rp.y.toFloat()
    drawTopDownPlayer(
        x = x,
        y = y,
        aimAngle = rp.aimAngle.toFloat(),
        walkCycle = 0f,
        isMoving = false,
        skinHex = rp.skinColor,
        hairStyle = rp.hairStyle.toInt(),
        hairHex = rp.hairColor,
        outfitHex = rp.outfitColor,
        weaponId = rp.weaponId,
        hitFlash = 0f,
        muzzleFlash = if (rp.shooting) 0.08f else 0f,
        isLocal = false
    )
    val pct = if (rp.maxHp > 0) (rp.hp.toFloat() / rp.maxHp).coerceIn(0f, 1f) else 1f
    drawRect(Color(0xFF0D0F10), Offset(x - 20f, y - 30f), Size(40f, 5f))
    drawRect(Color(0xFF22C55E), Offset(x - 19f, y - 29f), Size(38f * pct, 3f))
}

fun DrawScope.drawMinimapOverlay(
    topLeft: Offset,
    mapSizePx: Float,
    worldSize: Float,
    walls: List<com.example.data.model.WallRect>,
    playerX: Float,
    playerY: Float,
    remotePlayers: List<RoomPlayer>,
    chests: List<RoomChest>,
    enemies: List<GameEnemy>,
    boss: BossEntity,
    explored: BooleanArray,
    gridSize: Int,
    pings: List<com.example.game.WorldPing> = emptyList()
) {
    val scale = mapSizePx / worldSize
    drawRoundRect(Color(0xFF141718).copy(alpha = 0.92f), topLeft, Size(mapSizePx, mapSizePx), CornerRadius(4f))
    drawRoundRect(Color(0xFF9CA3AF).copy(alpha = 0.78f), topLeft, Size(mapSizePx, mapSizePx), CornerRadius(4f), style = Stroke(2.5f))

    val cellPx = mapSizePx / gridSize
    for (gy in 0 until gridSize) {
        for (gx in 0 until gridSize) {
            if (explored[gy * gridSize + gx]) {
                drawRect(
                    Color(0xFF2F3824).copy(alpha = 0.90f),
                    Offset(topLeft.x + gx * cellPx, topLeft.y + gy * cellPx),
                    Size(cellPx + 0.5f, cellPx + 0.5f)
                )
            }
        }
    }

    walls.forEach { w ->
        val col = when (w.kind) {
            3 -> Color(0xFFEA580C).copy(alpha = 0.85f)
            2 -> Color(0xFF785A36).copy(alpha = 0.75f)
            else -> Color(0xFF6B7280).copy(alpha = 0.80f)
        }
        drawRect(col, Offset(topLeft.x + w.x * scale, topLeft.y + w.y * scale), Size(maxOf(1.5f, w.w * scale), maxOf(1.5f, w.h * scale)))
    }

    chests.filter { !it.opened }.forEach { c ->
        drawCircle(
            if (c.tier == "GOLD") Color(0xFFFFB800) else Color(0xFF93C5FD),
            radius = if (c.tier == "GOLD") 2.9f else 2.2f,
            center = Offset(topLeft.x + c.x.toFloat() * scale, topLeft.y + c.y.toFloat() * scale)
        )
    }
    enemies.forEach { e ->
        drawCircle(if (e.kind == EnemyKind.GUNNER) Color(0xFFE7E5E4) else Color(0xFFDC2626), radius = 1.9f, center = Offset(topLeft.x + e.x * scale, topLeft.y + e.y * scale))
    }
    if (boss.alive) {
        val bx = topLeft.x + boss.x * scale
        val by = topLeft.y + boss.y * scale
        val bc = if (boss.isGolden) Color(0xFFFFB800) else Color(0xFF84CC16)
        drawCircle(bc.copy(alpha = 0.45f), radius = 6.8f, center = Offset(bx, by))
        drawCircle(bc, radius = 4.2f, center = Offset(bx, by))
    }
    pings.forEach { p ->
        drawCircle(Color(p.color), radius = 5.5f, center = Offset(topLeft.x + p.x * scale, topLeft.y + p.y * scale), style = Stroke(2f))
    }
    remotePlayers.forEach { rp ->
        if (rp.alive) {
            drawCircle(Color(0xFF22C55E), radius = 3.2f, center = Offset(topLeft.x + rp.x.toFloat() * scale, topLeft.y + rp.y.toFloat() * scale))
        }
    }
    drawCircle(Color(0xFFFFD580), radius = 3.8f, center = Offset(topLeft.x + playerX * scale, topLeft.y + playerY * scale))
}
