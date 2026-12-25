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
        val tex = EntityTextures.weaponIconTex(weaponId)
        val scale = minOf(size.width / tex.width, size.height / tex.height)
        val dw = (tex.width * scale).roundToInt().coerceAtLeast(1)
        val dh = (tex.height * scale).roundToInt().coerceAtLeast(1)
        val ox = ((size.width - dw) / 2f).roundToInt()
        val oy = ((size.height - dh) / 2f).roundToInt()
        drawImage(
            image = tex,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(dw, dh),
            filterQuality = FilterQuality.None
        )
    }
}

/**
 * Cached pixel-art tactical vest icon for Shop & Inventory cards.
 */
@Composable
fun PixelArmorIcon(
    colorHex: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val tex = EntityTextures.armorIcon(colorHex)
        val scale = minOf(size.width / tex.width, size.height / tex.height)
        val dw = (tex.width * scale).roundToInt().coerceAtLeast(1)
        val dh = (tex.height * scale).roundToInt().coerceAtLeast(1)
        val ox = ((size.width - dw) / 2f).roundToInt()
        val oy = ((size.height - dh) / 2f).roundToInt()
        drawImage(
            image = tex,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(dw, dh),
            filterQuality = FilterQuality.None
        )
    }
}

/**
 * Cached pixel-art consumable icon (medkit / armor plate) for Shop & Inventory cards.
 */
@Composable
fun PixelConsumableIcon(
    consumableId: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val tex = if (consumableId.contains("armor", ignoreCase = true) || consumableId.contains("plate", ignoreCase = true) || consumableId.contains("shield", ignoreCase = true)) {
            EntityTextures.armorPlateIcon
        } else {
            EntityTextures.medkitIcon
        }
        val scale = minOf(size.width / tex.width, size.height / tex.height)
        val dw = (tex.width * scale).roundToInt().coerceAtLeast(1)
        val dh = (tex.height * scale).roundToInt().coerceAtLeast(1)
        val ox = ((size.width - dw) / 2f).roundToInt()
        val oy = ((size.height - dh) / 2f).roundToInt()
        drawImage(
            image = tex,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(dw, dh),
            filterQuality = FilterQuality.None
        )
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
        block(5.5f, 9f, 7f, 4f, armorColor ?: outfit)
        drawImage(
            image = EntityTextures.heroVestOverlay,
            dstOffset = IntOffset((ox + 5.5f * px).roundToInt(), (oy + 9f * px).roundToInt()),
            dstSize = IntSize((7f * px).roundToInt().coerceAtLeast(1), (4f * px).roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.None
        )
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

        val wTex = EntityTextures.weaponIconTex(weapon.id)
        drawImage(
            image = wTex,
            dstOffset = IntOffset((ox + 11.4f * px).roundToInt(), (oy + 9.6f * px).roundToInt()),
            dstSize = IntSize((6.6f * px).roundToInt().coerceAtLeast(1), (3.3f * px).roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.None
        )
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
    pulse: Float = 0.5f,
    armorHex: String? = null
) {
    val skin = if (hitFlash > 0f) Color.White else parseHexColor(skinHex, Color(0xFFF1C27D))
    val hair = if (hitFlash > 0f) Color.White else parseHexColor(hairHex, Color(0xFF7F1D1D))
    val outfit = if (hitFlash > 0f) Color.White else parseHexColor(outfitHex, Color(0xFF3F4B52))
    val torsoColor = if (hitFlash > 0f) Color.White else armorHex?.let { parseHexColor(it, outfit) } ?: outfit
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
        // Textured backpack on back
        drawImage(
            image = EntityTextures.heroBackpack,
            dstOffset = IntOffset((x - 18f).roundToInt(), (y - 9f + bob * 0.3f).roundToInt()),
            dstSize = IntSize(10, 18),
            filterQuality = FilterQuality.None
        )
        // Shoulders & survivor jacket / equipped armor texture overlay
        drawRoundRect(Color(0xFF0D0F10), Offset(x - 12f, y - 14f + bob * 0.3f), Size(22f, 28f), CornerRadius(5f))
        drawRoundRect(torsoColor, Offset(x - 10f, y - 12f + bob * 0.3f), Size(18f, 24f), CornerRadius(4f))
        if (hitFlash <= 0f) {
            drawImage(
                image = EntityTextures.heroVestOverlay,
                dstOffset = IntOffset((x - 10f).roundToInt(), (y - 12f + bob * 0.3f).roundToInt()),
                dstSize = IntSize(18, 24),
                filterQuality = FilterQuality.None
            )
        }

        // Textured pixel-art weapon sprite in hand!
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
        val wTex = EntityTextures.weaponIconTex(weapon.id)
        if (weapon.id == "dual_glocks") {
            val singleTex = EntityTextures.weaponIconTex("rusty_pistol")
            drawImage(
                image = singleTex,
                dstOffset = IntOffset((x + 2f).roundToInt(), (y - 13f).roundToInt()),
                dstSize = IntSize(20, 10),
                filterQuality = FilterQuality.None
            )
            drawImage(
                image = singleTex,
                dstOffset = IntOffset((x + 2f).roundToInt(), (y + 3f).roundToInt()),
                dstSize = IntSize(20, 10),
                filterQuality = FilterQuality.None
            )
        } else {
            val drawW = (barrelLen + 14f).roundToInt()
            val drawH = (drawW * 0.50f).roundToInt().coerceIn(11, 20)
            drawImage(
                image = wTex,
                dstOffset = IntOffset((x - 3f).roundToInt(), (y + 7f - drawH / 2f).roundToInt()),
                dstSize = IntSize(drawW, drawH),
                filterQuality = FilterQuality.None
            )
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

    val r = e.radius
    if (e.kind == EnemyKind.GUNNER) {
        val tex = when {
            e.hitFlash > 0f -> EntityTextures.skeletonHit
            e.slowTimer > 0f -> EntityTextures.skeletonFrozen
            else -> EntityTextures.skeletonGunner
        }
        val dw = (r * 3.05f).roundToInt()
        val dh = (r * 2.68f).roundToInt()
        rotate(degrees = angleDeg, pivot = Offset(e.x, e.y)) {
            drawImage(
                image = tex,
                dstOffset = IntOffset((e.x - dw * 0.44f).roundToInt(), (e.y - dh * 0.50f).roundToInt()),
                dstSize = IntSize(dw, dh),
                filterQuality = FilterQuality.None
            )
        }
    } else {
        val tex = when {
            e.hitFlash > 0f -> EntityTextures.zombieHit
            e.slowTimer > 0f -> EntityTextures.zombieFrozen
            e.kind == EnemyKind.TANK -> EntityTextures.zombieTank
            e.kind == EnemyKind.MINION -> EntityTextures.zombieMinion
            else -> EntityTextures.zombieShambler
        }
        val sz = (r * 2.85f).roundToInt()
        rotate(degrees = angleDeg, pivot = Offset(e.x, e.y)) {
            drawImage(
                image = tex,
                dstOffset = IntOffset((e.x - sz * 0.48f).roundToInt(), (e.y - sz * 0.50f).roundToInt()),
                dstSize = IntSize(sz, sz),
                filterQuality = FilterQuality.None
            )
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
    val bossTex = when {
        boss.hitFlash > 0f -> EntityTextures.bossHit
        boss.isGolden -> EntityTextures.bossGolden
        bossType == "MECHA" -> EntityTextures.bossMecha
        bossType == "TITAN" -> EntityTextures.bossTitan
        else -> EntityTextures.bossZombie
    }
    drawImage(
        image = bossTex,
        dstOffset = IntOffset((x - 54f).roundToInt(), (y - 54f).roundToInt()),
        dstSize = IntSize(108, 108),
        filterQuality = FilterQuality.None
    )
    if (boss.slowTimer > 0f && boss.hitFlash <= 0f) {
        drawCircle(Color(0xFF38BDF8).copy(alpha = 0.25f), radius = 44f, center = Offset(x, y))
    }
    if (boss.phase >= 2 && boss.hitFlash <= 0f) {
        drawCircle(veinColor.copy(alpha = 0.20f + pulse * 0.14f), radius = 50f + pulse * 6f, center = Offset(x, y), style = Stroke(3f))
    }
}

fun DrawScope.drawCompanionDrone(x: Float, y: Float, angle: Float, colorHex: Long, pulse: Float) {
    val c = Color(colorHex)
    drawCircle(c.copy(alpha = 0.22f + pulse * 0.12f), radius = 19f, center = Offset(x, y))
    drawCircle(c.copy(alpha = 0.65f), radius = 17f, center = Offset(x, y), style = Stroke(1.8f))
    val deg = (angle * 180.0 / PI).toFloat()
    rotate(degrees = deg, pivot = Offset(x, y)) {
        drawImage(
            image = EntityTextures.droneBase,
            dstOffset = IntOffset((x - 13f).roundToInt(), (y - 13f).roundToInt()),
            dstSize = IntSize(26, 26),
            filterQuality = FilterQuality.None
        )
        drawCircle(c, radius = 3.2f, center = Offset(x + 6f, y))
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
    val tex = when {
        active -> EntityTextures.trapActive
        warning -> EntityTextures.trapWarn
        else -> EntityTextures.trapOff
    }
    val tile = 28f
    var py = t.y
    while (py < t.y + t.h) {
        val dh = minOf(tile, t.y + t.h - py).roundToInt().coerceAtLeast(1)
        var px = t.x
        while (px < t.x + t.w) {
            val dw = minOf(tile, t.x + t.w - px).roundToInt().coerceAtLeast(1)
            drawImage(
                image = tex,
                dstOffset = IntOffset(px.roundToInt(), py.roundToInt()),
                dstSize = IntSize(dw, dh),
                filterQuality = FilterQuality.None
            )
            px += tile
        }
        py += tile
    }
    val borderCol = when {
        active -> Color(0xFFFF1744)
        warning -> Color(0xFFFFB800)
        else -> Color(0xFF4B5563)
    }
    drawRect(borderCol, Offset(t.x, t.y), Size(t.w, t.h), style = Stroke(2.5f))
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

fun DrawScope.drawRemotePlayer(
    rp: RoomPlayer,
    renderX: Float = rp.x.toFloat(),
    renderY: Float = rp.y.toFloat(),
    renderAimAngle: Float = rp.aimAngle.toFloat(),
    walkCycle: Float = 0f,
    isMoving: Boolean = false,
    muzzleFlash: Float = if (rp.shooting) 0.08f else 0f
) {
    if (!rp.alive) return
    drawTopDownPlayer(
        x = renderX,
        y = renderY,
        aimAngle = renderAimAngle,
        walkCycle = walkCycle,
        isMoving = isMoving,
        skinHex = rp.skinColor,
        hairStyle = rp.hairStyle.toInt(),
        hairHex = rp.hairColor,
        outfitHex = rp.outfitColor,
        weaponId = rp.weaponId,
        hitFlash = 0f,
        muzzleFlash = muzzleFlash,
        isLocal = false
    )
    val pct = if (rp.maxHp > 0) (rp.hp.toFloat() / rp.maxHp).coerceIn(0f, 1f) else 1f
    drawRect(Color(0xFF0D0F10), Offset(renderX - 20f, renderY - 30f), Size(40f, 5f))
    drawRect(Color(0xFF22C55E), Offset(renderX - 19f, renderY - 29f), Size(38f * pct, 3f))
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
    pings: List<com.example.game.WorldPing> = emptyList(),
    remotePositions: Map<String, Offset>? = null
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
            val pos = remotePositions?.get(rp.userId)
            val rx = pos?.x ?: rp.x.toFloat()
            val ry = pos?.y ?: rp.y.toFloat()
            drawCircle(Color(0xFF22C55E), radius = 3.2f, center = Offset(topLeft.x + rx * scale, topLeft.y + ry * scale))
        }
    }
    drawCircle(Color(0xFFFFD580), radius = 3.8f, center = Offset(topLeft.x + playerX * scale, topLeft.y + playerY * scale))
}
