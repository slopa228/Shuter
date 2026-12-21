package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.model.GameCatalog
import com.example.data.model.RoomChest
import com.example.data.model.RoomPlayer
import com.example.game.BossEntity
import com.example.game.EnemyKind
import com.example.game.GameEnemy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun parseHexColor(hex: String, fallback: Color = Color(0xFF00E5FF)): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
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
    val wingsDef = com.example.data.model.ExtraCatalog.cosmeticById(wingsId)
    val auraDef = com.example.data.model.ExtraCatalog.cosmeticById(auraId)

    Canvas(modifier = modifier) {
        val px = minOf(size.width, size.height) / 18f
        val ox = (size.width - px * 18f) / 2f
        val oy = (size.height - px * 18f) / 2f
        fun block(gx: Float, gy: Float, gw: Float, gh: Float, c: Color) {
            drawRect(c, Offset(ox + gx * px, oy + gy * px), Size(gw * px, gh * px))
        }

        // Aura ring behind hero
        if (auraDef != null) {
            drawCircle(Color(auraDef.colorHex).copy(alpha = 0.24f), radius = 8.4f * px, center = Offset(ox + 9f * px, oy + 9.5f * px))
            drawCircle(Color(auraDef.secondaryHex).copy(alpha = 0.72f), radius = 8.2f * px, center = Offset(ox + 9f * px, oy + 9.5f * px), style = Stroke(px * 0.5f))
        }

        // Wings behind torso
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

        // Ground shadow
        drawOval(Color.Black.copy(alpha = 0.42f), Offset(ox + 4f * px, oy + 15.6f * px), Size(10f * px, 2f * px))

        // Boots & legs
        block(6f, 13f, 2.5f, 3f, Color(0xFF1E293B))
        block(9.5f, 13f, 2.5f, 3f, Color(0xFF1E293B))
        block(6f, 15.2f, 2.7f, 1f, Color(0xFF0F172A))
        block(9.3f, 15.2f, 2.7f, 1f, Color(0xFF0F172A))

        // Torso & outfit
        block(5f, 8.5f, 8f, 4.8f, Color(0xFF0B101A)) // outline
        block(5.5f, 9f, 7f, 4f, outfit)
        // Armor plate overlay if equipped
        if (armorColor != null) {
            block(6f, 9.2f, 6f, 2.6f, armorColor)
            block(7.5f, 9.8f, 3f, 1.2f, Color.White.copy(alpha = 0.35f))
        }
        // Belt
        block(5.5f, 12.2f, 7f, 0.8f, Color(0xFF334155))
        block(8.2f, 12.1f, 1.6f, 1f, Color(0xFFFFB800))

        // Arms
        block(3.8f, 9.2f, 1.7f, 3.2f, outfit)
        block(3.8f, 11.8f, 1.7f, 1.2f, skin)
        block(12.5f, 9.2f, 1.7f, 3.2f, outfit)
        block(12.5f, 11.8f, 1.7f, 1.2f, skin)

        // Head
        block(5f, 2.5f, 8f, 6.4f, Color(0xFF0B101A))
        block(5.5f, 3f, 7f, 5.4f, skin)
        // Eyes
        block(6.8f, 5.5f, 1.3f, 1.5f, Color(0xFF0F172A))
        block(9.9f, 5.5f, 1.3f, 1.5f, Color(0xFF0F172A))
        block(7.2f, 5.7f, 0.5f, 0.5f, Color.White)
        block(10.3f, 5.7f, 0.5f, 0.5f, Color.White)
        // Mouth
        block(8.2f, 7.3f, 1.8f, 0.5f, Color(0xFF7C2D12).copy(alpha = 0.55f))

        // Hairstyles (0..5)
        when (hairStyle % 6) {
            0 -> { // Короткая
                block(5f, 2f, 8f, 2.1f, hair)
                block(5f, 3.5f, 1.2f, 2.0f, hair)
                block(11.8f, 3.5f, 1.2f, 2.0f, hair)
            }
            1 -> { // Ирокез
                block(7.4f, 0.5f, 3.2f, 2.6f, hair)
                block(8.0f, 0.0f, 2.0f, 1.0f, hair)
                block(5.3f, 2.6f, 7.4f, 1.2f, hair)
            }
            2 -> { // Ёжик
                block(5.0f, 1.7f, 8f, 1.9f, hair)
                block(5.5f, 1.0f, 1.5f, 1f, hair)
                block(8.0f, 0.8f, 2.0f, 1.1f, hair)
                block(11.0f, 1.0f, 1.5f, 1f, hair)
            }
            3 -> { // Удлинённая
                block(4.5f, 1.9f, 9f, 2.3f, hair)
                block(4.2f, 3.5f, 1.6f, 5.2f, hair)
                block(12.2f, 3.5f, 1.6f, 5.2f, hair)
            }
            4 -> { // Кепка
                block(4.8f, 1.8f, 8.4f, 2.2f, hair)
                block(4.5f, 3.6f, 9.8f, 1.0f, Color(0xFF0F172A))
                block(7.8f, 2.3f, 2.4f, 1.1f, Color(0xFFFFB800))
            }
            5 -> { // Шлем
                block(4.6f, 1.6f, 8.8f, 3.8f, hair)
                block(5.8f, 4.9f, 6.4f, 1.6f, Color(0xFF00E5FF).copy(alpha = 0.78f))
                block(6.4f, 5.1f, 2.4f, 0.5f, Color.White.copy(alpha = 0.6f))
            }
        }

        // Equipped weapon in right hand
        val wc = Color(weapon.bulletColor)
        block(12.4f, 10.6f, 4.2f, 1.5f, Color(0xFF1E293B))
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
    val hair = if (hitFlash > 0f) Color.White else parseHexColor(hairHex, Color(0xFF1F2937))
    val outfit = if (hitFlash > 0f) Color.White else parseHexColor(outfitHex, Color(0xFF00E5FF))
    val weapon = GameCatalog.weaponById(weaponId)
    val bob = if (isMoving) sin(walkCycle) * 2.5f else 0f
    val legSwing = if (isMoving) sin(walkCycle) * 5f else 0f

    // Equipped Aura ring
    val auraDef = com.example.data.model.ExtraCatalog.cosmeticById(auraId)
    if (auraDef != null) {
        drawCircle(Color(auraDef.colorHex).copy(alpha = 0.20f + pulse * 0.14f), radius = 32f + pulse * 4f, center = Offset(x, y))
        drawCircle(Color(auraDef.secondaryHex).copy(alpha = 0.72f), radius = 31f + pulse * 4f, center = Offset(x, y), style = Stroke(2.6f))
    }
    if (rageActive) {
        drawCircle(Color(0xFFA855F7).copy(alpha = 0.30f + pulse * 0.15f), radius = 38f, center = Offset(x, y))
        drawCircle(Color(0xFFD946EF), radius = 38f, center = Offset(x, y), style = Stroke(3f))
    }

    // Ground selection ring & shadow
    drawOval(Color.Black.copy(alpha = 0.45f), Offset(x - 16f, y + 6f), Size(32f, 18f))
    if (isLocal) {
        drawCircle(Color(0xFF00E5FF).copy(alpha = 0.35f), radius = 24f, center = Offset(x, y), style = Stroke(2.5f))
    }

    val angleDeg = (aimAngle * 180.0 / PI).toFloat()
    rotate(degrees = angleDeg, pivot = Offset(x, y)) {
        // Equipped Wings flapping behind shoulders
        val wingsDef = com.example.data.model.ExtraCatalog.cosmeticById(wingsId)
        if (wingsDef != null) {
            val flap = sin(walkCycle * 1.4f + pulse * 3f) * 4f
            drawRect(Color(wingsDef.colorHex), Offset(x - 20f, y - 26f - flap), Size(14f, 13f))
            drawRect(Color(wingsDef.secondaryHex), Offset(x - 24f, y - 22f - flap), Size(8f, 9f))
            drawRect(Color(wingsDef.colorHex), Offset(x - 20f, y + 13f + flap), Size(14f, 13f))
            drawRect(Color(wingsDef.secondaryHex), Offset(x - 24f, y + 13f + flap), Size(8f, 9f))
        }
        // Legs walking
        drawRect(Color(0xFF1E293B), Offset(x - 9f + legSwing, y - 12f), Size(8f, 6f))
        drawRect(Color(0xFF1E293B), Offset(x - 9f - legSwing, y + 6f), Size(8f, 6f))

        // Shoulders/outfit
        drawRoundRect(Color(0xFF0B101A), Offset(x - 12f, y - 14f + bob * 0.3f), Size(22f, 28f), CornerRadius(5f))
        drawRoundRect(outfit, Offset(x - 10f, y - 12f + bob * 0.3f), Size(18f, 24f), CornerRadius(4f))

        // Weapon barrel
        val barrelLen = when (weapon.id) {
            "admin_reaper" -> 36f
            "omega_annihilator" -> 34f
            "solar_railgun" -> 30f
            "plasma_rifle", "frost_cannon" -> 26f
            "shotgun_boom" -> 24f
            "smg_viper" -> 21f
            else -> 18f
        }
        drawRect(Color(0xFF0B101A), Offset(x + 4f, y + 3f), Size(barrelLen + 2f, 9f))
        val bodyCol = when {
            weapon.mapWipe -> Color(0xFF6B21A8)
            weapon.oneShot -> Color(0xFF7F1D1D)
            else -> Color(0xFF475569)
        }
        drawRect(bodyCol, Offset(x + 5f, y + 4f), Size(barrelLen, 7f))
        drawRect(Color(weapon.bulletColor), Offset(x + barrelLen - 2f, y + 5f), Size(6f, 5f))
        if (weapon.oneShot) {
            drawRect(Color(0xFFFFB800), Offset(x + 12f, y + 5.5f), Size(barrelLen - 16f, 4f))
        }

        // Muzzle flash
        if (muzzleFlash > 0f) {
            drawCircle(Color(0xFFFFF8DC), radius = 10f, center = Offset(x + barrelLen + 9f, y + 7.5f))
            drawCircle(Color(weapon.bulletColor).copy(alpha = 0.7f), radius = 15f, center = Offset(x + barrelLen + 9f, y + 7.5f))
        }

        // Head
        drawCircle(Color(0xFF0B101A), radius = 11.5f, center = Offset(x, y + bob * 0.25f))
        drawCircle(skin, radius = 9.8f, center = Offset(x, y + bob * 0.25f))

        // Hair cap from top-down view
        drawArc(
            color = hair,
            startAngle = 95f,
            sweepAngle = 170f,
            useCenter = true,
            topLeft = Offset(x - 10f, y - 10f + bob * 0.25f),
            size = Size(20f, 20f)
        )
        if (hairStyle == 1) { // mohawk ridge
            drawRect(hair, Offset(x - 8f, y - 2.5f + bob * 0.25f), Size(14f, 5f))
        } else if (hairStyle == 5) { // helmet visor
            drawRect(Color(0xFF00E5FF), Offset(x + 4f, y - 6f + bob * 0.25f), Size(4f, 12f))
        }
    }

    // Engineer protective shield dome
    if (domeActive) {
        drawCircle(Color(0xFF22C55E).copy(alpha = 0.16f), radius = 68f, center = Offset(x, y))
        drawCircle(Color(0xFF22C55E).copy(alpha = 0.85f), radius = 68f, center = Offset(x, y), style = Stroke(4f))
    }
}

fun DrawScope.drawPixelChest(chest: RoomChest, pulse: Float) {
    val x = chest.x.toFloat()
    val y = chest.y.toFloat()
    val (body, trim, glow) = when (chest.tier) {
        "GOLD" -> Triple(Color(0xFFB45309), Color(0xFFFFB800), Color(0xFFFFD54F))
        "SILVER" -> Triple(Color(0xFF475569), Color(0xFF38BDF8), Color(0xFF7DD3FC))
        else -> Triple(Color(0xFF78350F), Color(0xFFD97706), Color(0xFFFCD34D))
    }
    if (!chest.opened) {
        drawCircle(glow.copy(alpha = 0.14f + pulse * 0.12f), radius = 30f + pulse * 6f, center = Offset(x, y))
    }
    drawRect(Color.Black.copy(alpha = 0.45f), Offset(x - 18f, y - 10f), Size(36f, 28f))
    drawRect(Color(0xFF0B101A), Offset(x - 17f, y - 14f), Size(34f, 26f))
    drawRect(if (chest.opened) body.copy(alpha = 0.55f) else body, Offset(x - 15f, y - 12f), Size(30f, 22f))
    // Trim bands
    drawRect(trim, Offset(x - 15f, y - 2f), Size(30f, 3f))
    drawRect(trim, Offset(x - 4f, y - 5f), Size(8f, 9f))
    if (chest.opened) {
        drawRect(Color(0xFF090D16), Offset(x - 12f, y - 9f), Size(24f, 7f))
    } else {
        drawRect(Color(0xFFFFF8DC), Offset(x - 1.5f, y - 2.5f), Size(3f, 4f))
    }
}

fun DrawScope.drawEnemySprite(e: GameEnemy) {
    val base = when {
        e.hitFlash > 0f -> Color.White
        e.slowTimer > 0f -> Color(0xFF38BDF8)
        e.kind == EnemyKind.TANK -> Color(0xFF991B1B)
        e.kind == EnemyKind.GUNNER -> Color(0xFF7E22CE)
        e.kind == EnemyKind.MINION -> Color(0xFFF97316)
        else -> Color(0xFFEF4444)
    }
    drawOval(Color.Black.copy(alpha = 0.4f), Offset(e.x - e.radius, e.y + e.radius * 0.35f), Size(e.radius * 2f, e.radius * 0.9f))
    val angleDeg = (e.angle * 180.0 / PI).toFloat()
    rotate(degrees = angleDeg, pivot = Offset(e.x, e.y)) {
        drawRoundRect(
            Color(0xFF0B101A),
            Offset(e.x - e.radius - 2f, e.y - e.radius - 2f),
            Size((e.radius + 2f) * 2f, (e.radius + 2f) * 2f),
            CornerRadius(6f)
        )
        drawRoundRect(
            base,
            Offset(e.x - e.radius, e.y - e.radius),
            Size(e.radius * 2f, e.radius * 2f),
            CornerRadius(5f)
        )
        // Angry glowing eyes
        drawRect(Color(0xFFFFEB3B), Offset(e.x + e.radius * 0.25f, e.y - e.radius * 0.45f), Size(5f, 4f))
        drawRect(Color(0xFFFFEB3B), Offset(e.x + e.radius * 0.25f, e.y + e.radius * 0.12f), Size(5f, 4f))
        if (e.kind == EnemyKind.GUNNER) {
            drawRect(Color(0xFF0F172A), Offset(e.x + 6f, e.y + 4f), Size(18f, 6f))
        }
    }
    // Mini HP bar when damaged
    if (e.hp < e.maxHp) {
        val bw = e.radius * 2.2f
        val pct = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
        drawRect(Color(0xFF0B101A), Offset(e.x - bw / 2f, e.y - e.radius - 10f), Size(bw, 5f))
        drawRect(Color(0xFFFF3B5C), Offset(e.x - bw / 2f + 1f, e.y - e.radius - 9f), Size((bw - 2f) * pct, 3f))
    }
}

fun DrawScope.drawBossSprite(boss: BossEntity, bossType: String, pulse: Float, playerX: Float = 0f, playerY: Float = 0f) {
    if (!boss.alive) return
    val x = boss.x
    val y = boss.y
    val bodyColor = when {
        boss.hitFlash > 0f -> Color.White
        boss.isGolden -> Color(0xFFFFB800)
        boss.slowTimer > 0f -> Color(0xFF38BDF8)
        bossType == "MECHA" -> Color(0xFF0EA5E9)
        bossType == "TITAN" -> Color(0xFFEA580C)
        else -> Color(0xFF10B981)
    }
    val coreColor = when (boss.phase) {
        3 -> Color(0xFFFF1744)
        2 -> Color(0xFFFFB800)
        else -> Color(0xFF00E5FF)
    }
    if (boss.isGolden) {
        drawCircle(Color(0xFFFFB800).copy(alpha = 0.22f + pulse * 0.16f), radius = 66f + pulse * 10f, center = Offset(x, y))
        drawCircle(Color(0xFFFDE047), radius = 64f, center = Offset(x, y), style = Stroke(3.5f))
    }

    // Telegraph warning zones before boss executes special ability
    if (boss.telegraphTimer > 0f) {
        when (boss.ability) {
            "NOVA" -> {
                drawCircle(Color(0xFFFF3B5C).copy(alpha = 0.22f + pulse * 0.14f), radius = 220f, center = Offset(x, y))
                drawCircle(Color(0xFFFF3B5C), radius = 220f, center = Offset(x, y), style = Stroke(3f))
            }
            "BARRAGE" -> drawCircle(Color(0xFFA855F7).copy(alpha = 0.35f), radius = 64f, center = Offset(x, y), style = Stroke(4f))
            "CHARGE" -> {
                drawCircle(Color(0xFFFFB800).copy(alpha = 0.45f), radius = 58f, center = Offset(x, y), style = Stroke(4f))
                if (playerX != 0f || playerY != 0f) {
                    drawLine(
                        color = Color(0xFFFF3B5C).copy(alpha = 0.72f),
                        start = Offset(x, y),
                        end = Offset(playerX, playerY),
                        strokeWidth = 6f
                    )
                }
            }
            "SUMMON" -> drawCircle(Color(0xFF22C55E).copy(alpha = 0.35f), radius = 78f, center = Offset(x, y), style = Stroke(4f))
        }
    }
    if (boss.novaRadius > 0f) {
        drawCircle(Color(0xFFFF6D00).copy(alpha = 0.6f), radius = boss.novaRadius, center = Offset(x, y), style = Stroke(12f))
    }

    // Boss shadow & massive pixelated chassis
    drawOval(Color.Black.copy(alpha = 0.55f), Offset(x - 44f, y + 18f), Size(88f, 34f))
    drawRoundRect(Color(0xFF0B101A), Offset(x - 42f, y - 42f), Size(84f, 84f), CornerRadius(12f))
    drawRoundRect(bodyColor, Offset(x - 38f, y - 38f), Size(76f, 76f), CornerRadius(10f))
    // Armored shoulders
    drawRect(if (boss.isGolden) Color(0xFFB45309) else Color(0xFF1E293B), Offset(x - 48f, y - 22f), Size(16f, 44f))
    drawRect(if (boss.isGolden) Color(0xFFB45309) else Color(0xFF1E293B), Offset(x + 32f, y - 22f), Size(16f, 44f))
    // Glowing reactor core & visor
    drawCircle(coreColor, radius = 14f + pulse * 3f, center = Offset(x, y))
    drawRect(Color(0xFFFFF8DC), Offset(x - 18f, y - 24f), Size(12f, 8f))
    drawRect(Color(0xFFFFF8DC), Offset(x + 6f, y - 24f), Size(12f, 8f))
}

fun DrawScope.drawCompanionDrone(x: Float, y: Float, angle: Float, colorHex: Long, pulse: Float) {
    val c = Color(colorHex)
    drawCircle(c.copy(alpha = 0.25f + pulse * 0.14f), radius = 18f, center = Offset(x, y))
    val deg = (angle * 180.0 / PI).toFloat()
    rotate(degrees = deg, pivot = Offset(x, y)) {
        drawRoundRect(Color(0xFF0B101A), Offset(x - 11f, y - 11f), Size(22f, 22f), CornerRadius(6f))
        drawRoundRect(c, Offset(x - 9f, y - 9f), Size(18f, 18f), CornerRadius(5f))
        drawRect(Color.White, Offset(x + 4f, y - 3f), Size(8f, 6f))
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
        else -> Color(0xFF334155)
    }
    drawRect(baseCol.copy(alpha = if (active) 0.50f else if (warning) 0.30f else 0.42f), Offset(t.x, t.y), Size(t.w, t.h))
    drawRect(baseCol, Offset(t.x, t.y), Size(t.w, t.h), style = Stroke(3f))
    if (active) {
        val step = 24f
        var py = t.y + 12f
        while (py < t.y + t.h - 8f) {
            var px = t.x + 12f
            while (px < t.x + t.w - 8f) {
                drawCircle(Color.White, radius = 4f, center = Offset(px, py))
                px += step
            }
            py += step
        }
    }
}

fun DrawScope.drawBreakableWall(bw: com.example.game.RuntimeBreakable) {
    if (bw.broken) return
    val hpFrac = (bw.hp.toFloat() / bw.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    drawRect(Color.Black.copy(alpha = 0.4f), Offset(bw.x + 5f, bw.y + 6f), Size(bw.w, bw.h))
    drawRect(Color(0xFF92400E), Offset(bw.x, bw.y), Size(bw.w, bw.h))
    drawRect(Color(0xFFD97706), Offset(bw.x + 5f, bw.y + 5f), Size(bw.w - 10f, bw.h - 10f))
    drawRect(Color(0xFFFFB800).copy(alpha = 0.8f), Offset(bw.x + bw.w / 2f - 6f, bw.y + bw.h / 2f - 6f), Size(12f, 12f))
    drawRect(Color(0xFF0B101A), Offset(bw.x, bw.y), Size(bw.w, bw.h), style = Stroke(3f))
    // Crack line when damaged
    if (hpFrac < 0.85f) {
        drawLine(Color(0xFF0B101A), Offset(bw.x + 12f, bw.y + 10f), Offset(bw.x + bw.w - 14f, bw.y + bw.h - 10f), strokeWidth = 3f)
    }
    if (hpFrac < 1f) {
        drawRect(Color(0xFF0B101A), Offset(bw.x + 4f, bw.y - 10f), Size(bw.w - 8f, 6f))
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
    // Ally HP bar
    val pct = if (rp.maxHp > 0) (rp.hp.toFloat() / rp.maxHp).coerceIn(0f, 1f) else 1f
    drawRect(Color(0xFF0B101A), Offset(x - 20f, y - 30f), Size(40f, 5f))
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
    // Backing
    drawRoundRect(Color(0xFF0B101A).copy(alpha = 0.90f), topLeft, Size(mapSizePx, mapSizePx), CornerRadius(8f))
    drawRoundRect(Color(0xFF2C3B57), topLeft, Size(mapSizePx, mapSizePx), CornerRadius(8f), style = Stroke(2f))

    // Fog-of-war explored cells
    val cellPx = mapSizePx / gridSize
    for (gy in 0 until gridSize) {
        for (gx in 0 until gridSize) {
            if (explored[gy * gridSize + gx]) {
                drawRect(
                    Color(0xFF1E293B).copy(alpha = 0.92f),
                    Offset(topLeft.x + gx * cellPx, topLeft.y + gy * cellPx),
                    Size(cellPx + 0.5f, cellPx + 0.5f)
                )
            }
        }
    }

    // Walls & lava channels on minimap
    walls.forEach { w ->
        val col = when (w.kind) {
            3 -> Color(0xFFEA580C).copy(alpha = 0.85f)
            2 -> Color(0xFF92400E).copy(alpha = 0.65f)
            else -> Color(0xFF64748B).copy(alpha = 0.78f)
        }
        drawRect(
            col,
            Offset(topLeft.x + w.x * scale, topLeft.y + w.y * scale),
            Size(maxOf(1.5f, w.w * scale), maxOf(1.5f, w.h * scale))
        )
    }

    // Chests
    chests.filter { !it.opened }.forEach { c ->
        drawCircle(
            if (c.tier == "GOLD") Color(0xFFFFB800) else Color(0xFF38BDF8),
            radius = if (c.tier == "GOLD") 2.9f else 2.2f,
            center = Offset(topLeft.x + c.x.toFloat() * scale, topLeft.y + c.y.toFloat() * scale)
        )
    }
    // Enemies
    enemies.forEach { e ->
        drawCircle(Color(0xFFFF3B5C), radius = 1.9f, center = Offset(topLeft.x + e.x * scale, topLeft.y + e.y * scale))
    }
    // Boss
    if (boss.alive) {
        val bx = topLeft.x + boss.x * scale
        val by = topLeft.y + boss.y * scale
        val bc = if (boss.isGolden) Color(0xFFFFB800) else Color(0xFFA855F7)
        drawCircle(bc.copy(alpha = 0.45f), radius = 6.8f, center = Offset(bx, by))
        drawCircle(bc, radius = 4.2f, center = Offset(bx, by))
    }
    // Team Pings
    pings.forEach { p ->
        drawCircle(Color(p.color), radius = 5.5f, center = Offset(topLeft.x + p.x * scale, topLeft.y + p.y * scale), style = Stroke(2f))
    }
    // Remote online players
    remotePlayers.forEach { rp ->
        if (rp.alive) {
            drawCircle(Color(0xFF22C55E), radius = 3.2f, center = Offset(topLeft.x + rp.x.toFloat() * scale, topLeft.y + rp.y.toFloat() * scale))
        }
    }
    // Local player
    drawCircle(Color(0xFF00E5FF), radius = 3.8f, center = Offset(topLeft.x + playerX * scale, topLeft.y + playerY * scale))
}
