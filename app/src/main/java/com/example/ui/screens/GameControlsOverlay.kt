package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExtraCatalog
import com.example.data.model.HeroClass
import com.example.data.model.RoomEvent
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBg
import kotlin.math.hypot

/**
 * Twin-stick Aim & Fire trigger:
 * - Drag in any direction to manually aim AND fire smoothly.
 * - Simply hold in the center to auto-aim and fire at the nearest enemy.
 */
@Composable
fun AimFireStick(
    onAimAndFire: (ax: Float, ay: Float, firing: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val maxR = size.width * 0.34f
                val center = Offset(size.width / 2f, size.height / 2f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    var cur = down.position - center
                    val d0 = hypot(cur.x, cur.y)
                    if (d0 > maxR) cur = Offset(cur.x / d0 * maxR, cur.y / d0 * maxR)
                    knobOffset = cur
                    onAimAndFire(cur.x / maxR, cur.y / maxR, true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val p = ev.changes.firstOrNull { it.id == down.id }
                        if (p == null || !p.pressed) break
                        var delta = p.position - center
                        val dist = hypot(delta.x, delta.y)
                        if (dist > maxR) delta = Offset(delta.x / dist * maxR, delta.y / dist * maxR)
                        knobOffset = delta
                        onAimAndFire(delta.x / maxR, delta.y / maxR, true)
                    }
                    active = false
                    knobOffset = Offset.Zero
                    onAimAndFire(0f, 0f, false)
                }
            }
            .testTag("shoot_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outer = size.width * 0.45f
            val baseCol = if (active) DangerCrimson else AmberGold
            drawCircle(VoidBg.copy(alpha = 0.50f), outer, c)
            drawCircle(baseCol.copy(alpha = 0.85f), outer, c, style = Stroke(3.dp.toPx()))
            drawCircle(baseCol.copy(alpha = 0.90f), outer * 0.50f, c + knobOffset)
            drawCircle(Color.White.copy(alpha = 0.65f), outer * 0.14f, c + knobOffset)
        }
        Icon(
            Icons.Default.GpsFixed,
            contentDescription = "Огонь и прицел",
            tint = VoidBg,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
fun UltActionButton(
    heroClass: HeroClass,
    readyFraction: Float,
    cooldownLeftSec: Float,
    sizeDp: Int = 58,
    onClick: () -> Unit
) {
    val ready = readyFraction >= 0.99f
    val accent = Color(heroClass.color)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (ready) accent else SlateSurface.copy(alpha = 0.92f))
            .clickable(enabled = ready) { onClick() }
            .testTag("ult_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.25f), style = Stroke(3.dp.toPx()))
            drawArc(
                color = if (ready) Color.White else accent,
                startAngle = -90f,
                sweepAngle = 360f * readyFraction.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(3.5.dp.toPx())
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.FlashOn,
                contentDescription = "Ульта",
                tint = if (ready) VoidBg else accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (ready) heroClass.ultName else "${cooldownLeftSec.toInt() + 1}с",
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) VoidBg else Color.White,
                fontSize = 8.sp
            )
        }
    }
}

@Composable
fun ChatAndPingPanel(
    events: List<RoomEvent>,
    onSendChat: (String) -> Unit,
    onSendPing: (String, Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var msg by remember { mutableStateOf("") }
    val chatLines = remember(events) {
        events.filter { it.message.isNotBlank() && (it.eventType == "CHAT" || it.eventType == "PING" || it.eventType == "BOSS_KILL") }.take(5)
    }

    Surface(
        color = VoidBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.5.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ЧАТ И МЕТКИ", style = MaterialTheme.typography.labelLarge, color = ElectricCyan, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Закрыть чат", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            // One-tap tactical ping chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ExtraCatalog.quickPings.forEach { (label, col) ->
                    Surface(
                        color = Color(col).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, Color(col), RoundedCornerShape(6.dp))
                            .clickable { onSendPing(label, col) }
                    ) {
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 9.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            chatLines.reversed().forEach { ev ->
                Text(
                    text = ev.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when (ev.eventType) {
                        "BOSS_KILL" -> AmberGold
                        "PING" -> ElectricCyan
                        else -> Color.White
                    },
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { if (it.length <= 100) msg = it },
                    placeholder = { Text("Сообщение...", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = SlateBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (msg.isNotBlank()) {
                            onSendChat(msg)
                            msg = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberGold)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить", tint = VoidBg)
                }
            }
        }
    }
}

@Composable
fun CompactSideDockButton(
    icon: ImageVector,
    desc: String,
    tint: Color,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SlateSurface.copy(alpha = 0.88f))
            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(DangerCrimson),
                contentAlignment = Alignment.Center
            ) {
                Text("$badgeCount", color = Color.White, fontSize = 8.sp)
            }
        }
    }
}
