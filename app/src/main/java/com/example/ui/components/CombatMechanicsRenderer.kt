package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.ActiveGrenade
import com.example.game.ExplosiveBarrel
import com.example.game.GroundPickup
import com.example.game.PickupKind
import com.example.game.ShockwaveRing
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight zero-allocation Canvas renderers for the new combat mechanics:
 * explosive fuel barrels, magnetic ground pickups, arcing frag grenades, and shockwaves.
 */
fun DrawScope.drawExplosiveBarrel(barrel: ExplosiveBarrel, pulse: Float) {
    if (barrel.exploded) return
    val cx = barrel.x
    val cy = barrel.y
    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.38f),
        topLeft = Offset(cx - 17f, cy + 8f),
        size = Size(34f, 12f)
    )
    // Drum body
    val bodyColor = if (barrel.hitFlash > 0f) Color.White else Color(0xFFB91C1C)
    drawRect(
        color = bodyColor,
        topLeft = Offset(cx - 13f, cy - 16f),
        size = Size(26f, 30f)
    )
    // Dark metal rim + highlight stripes
    drawRect(color = Color(0xFF450A0A), topLeft = Offset(cx - 14f, cy - 17f), size = Size(28f, 4f))
    drawRect(color = Color(0xFF450A0A), topLeft = Offset(cx - 14f, cy + 12f), size = Size(28f, 4f))
    // Hazard yellow stripe
    drawRect(
        color = Color(0xFFFACC15).copy(alpha = 0.85f + pulse * 0.15f),
        topLeft = Offset(cx - 13f, cy - 3f),
        size = Size(26f, 6f)
    )
    // Small hazard flame diamond
    drawCircle(color = Color(0xFFEF4444), radius = 3.5f, center = Offset(cx, cy))
    // Cap highlight on top
    drawOval(
        color = if (barrel.hitFlash > 0f) Color(0xFFFFF3C4) else Color(0xFFEF4444),
        topLeft = Offset(cx - 13f, cy - 19f),
        size = Size(26f, 7f)
    )
    drawCircle(color = Color(0xFFFDE047), radius = 2.6f, center = Offset(cx + 5f, cy - 15.5f))

    // Faint damage indicator bar when barrel has been hit
    if (barrel.hp < barrel.maxHp) {
        val ratio = (barrel.hp.toFloat() / barrel.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
        drawRect(color = Color.Black.copy(alpha = 0.7f), topLeft = Offset(cx - 14f, cy - 26f), size = Size(28f, 4f))
        drawRect(color = Color(0xFFFACC15), topLeft = Offset(cx - 14f, cy - 26f), size = Size(28f * ratio, 4f))
    }
}

fun DrawScope.drawGroundPickup(pickup: GroundPickup, timeSec: Float) {
    val bob = sin(timeSec * 4.5f + pickup.bobPhase) * 4f
    val fade = if (pickup.life < 3f) (sin(timeSec * 16f) * 0.35f + 0.65f).coerceIn(0.25f, 1f) else 1f
    val cx = pickup.x
    val cy = pickup.y + bob

    val color = when (pickup.kind) {
        PickupKind.COINS -> Color(0xFFFFB800)
        PickupKind.MEDKIT -> Color(0xFF22C55E)
        PickupKind.SHIELD -> Color(0xFF00E5FF)
        PickupKind.TURBO -> Color(0xFFF97316)
        PickupKind.MAGNET -> Color(0xFFA855F7)
    }

    // Soft ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f * fade),
        topLeft = Offset(cx - 10f, pickup.y + 8f),
        size = Size(20f, 7f)
    )
    // Glowing outer aura
    drawCircle(color = color.copy(alpha = 0.24f * fade), radius = 16f, center = Offset(cx, cy))
    drawCircle(color = color.copy(alpha = 0.65f * fade), radius = 12f, center = Offset(cx, cy), style = Stroke(2f))
    drawCircle(color = Color(0xFF0F172A).copy(alpha = 0.85f * fade), radius = 10f, center = Offset(cx, cy))

    when (pickup.kind) {
        PickupKind.COINS -> {
            drawCircle(color = color.copy(alpha = fade), radius = 6.5f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFFFF3C4).copy(alpha = fade), radius = 2.8f, center = Offset(cx - 1.5f, cy - 1.5f))
        }
        PickupKind.MEDKIT -> {
            drawRect(color = color.copy(alpha = fade), topLeft = Offset(cx - 2.2f, cy - 6f), size = Size(4.4f, 12f))
            drawRect(color = color.copy(alpha = fade), topLeft = Offset(cx - 6f, cy - 2.2f), size = Size(12f, 4.4f))
        }
        PickupKind.SHIELD -> {
            drawCircle(color = color.copy(alpha = fade), radius = 5.5f, center = Offset(cx, cy), style = Stroke(2.6f))
            drawCircle(color = Color.White.copy(alpha = 0.85f * fade), radius = 2.2f, center = Offset(cx, cy))
        }
        PickupKind.TURBO -> {
            drawRect(color = color.copy(alpha = fade), topLeft = Offset(cx - 4f, cy - 6f), size = Size(8f, 4f))
            drawRect(color = color.copy(alpha = fade), topLeft = Offset(cx - 2f, cy - 2f), size = Size(6f, 4f))
            drawRect(color = Color(0xFFFFF3C4).copy(alpha = fade), topLeft = Offset(cx - 4f, cy + 2f), size = Size(5f, 4f))
        }
        PickupKind.MAGNET -> {
            drawCircle(color = color.copy(alpha = fade), radius = 5.8f, center = Offset(cx, cy), style = Stroke(3f))
            drawRect(color = Color(0xFF0F172A).copy(alpha = fade), topLeft = Offset(cx - 6f, cy + 1f), size = Size(12f, 6f))
            drawRect(color = Color.White.copy(alpha = fade), topLeft = Offset(cx - 6f, cy + 1f), size = Size(3f, 4f))
            drawRect(color = Color.White.copy(alpha = fade), topLeft = Offset(cx + 3f, cy + 1f), size = Size(3f, 4f))
        }
    }
}

fun DrawScope.drawActiveGrenade(g: ActiveGrenade, pulse: Float) {
    val flightT = (g.elapsed / g.flightSec.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
    val fuseT = (g.elapsed / g.fuseSec.coerceAtLeast(0.01f)).coerceIn(0f, 1f)

    // Danger blast zone telegraph at target
    val zoneColor = if (fuseT > 0.72f) Color(0xFFFF1744) else Color(0xFFF97316)
    drawCircle(
        color = zoneColor.copy(alpha = 0.08f + fuseT * 0.14f),
        radius = g.blastRadius,
        center = Offset(g.targetX, g.targetY)
    )
    drawCircle(
        color = zoneColor.copy(alpha = 0.65f + pulse * 0.3f),
        radius = g.blastRadius,
        center = Offset(g.targetX, g.targetY),
        style = Stroke(2.5f)
    )
    // Shrinking fuse ring inside blast zone
    drawCircle(
        color = Color(0xFFFFD54F).copy(alpha = 0.85f),
        radius = (g.blastRadius * (1f - fuseT)).coerceAtLeast(6f),
        center = Offset(g.targetX, g.targetY),
        style = Stroke(3f)
    )

    // Arcing grenade projectile position
    val gx = g.startX + (g.targetX - g.startX) * flightT
    val gy = g.startY + (g.targetY - g.startY) * flightT
    val arcHeight = sin(flightT * PI.toFloat()) * 64f
    // Shadow on floor
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(gx - 7f, gy - 3f),
        size = Size(14f, 6f)
    )
    // Grenade body in air / blinking on ground
    val blink = fuseT > 0.6f && sin(g.elapsed * 32f) > 0f
    drawCircle(
        color = if (blink) Color(0xFFFF1744) else Color(0xFF374151),
        radius = 8f,
        center = Offset(gx, gy - arcHeight)
    )
    drawCircle(
        color = if (blink) Color(0xFFFFF3C4) else Color(0xFF65A30D),
        radius = 4.5f,
        center = Offset(gx, gy - arcHeight)
    )
}

fun DrawScope.drawShockwaveRing(s: ShockwaveRing) {
    val alpha = (s.life / s.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
    drawCircle(
        color = Color(s.color).copy(alpha = alpha * 0.25f),
        radius = s.radius,
        center = Offset(s.x, s.y)
    )
    drawCircle(
        color = Color(s.color).copy(alpha = alpha * 0.9f),
        radius = s.radius,
        center = Offset(s.x, s.y),
        style = Stroke(width = 4f + alpha * 6f)
    )
}
