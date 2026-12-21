package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameCatalog
import com.example.data.model.PlayerProfile
import com.example.data.model.RoomBoss
import com.example.data.model.RoomChest
import com.example.data.model.RoomEvent
import com.example.data.model.RoomPlayer
import com.example.game.GameEngine
import com.example.ui.AppScreen
import com.example.ui.components.drawBossSprite
import com.example.ui.components.drawEnemySprite
import com.example.ui.components.drawMapWorldLayer
import com.example.ui.components.drawMinimapOverlay
import com.example.ui.components.drawPixelChest
import com.example.ui.components.drawRemotePlayer
import com.example.ui.components.drawTopDownPlayer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBg
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class HudSnapshot(
    val hp: Int = 115,
    val maxHp: Int = 115,
    val armor: Int = 30,
    val maxArmor: Int = 30,
    val alive: Boolean = true,
    val respawnSec: Int = 0,
    val ammoInMag: Int = 12,
    val maxAmmo: Int = 12,
    val reloading: Boolean = false,
    val nearChest: Boolean = false,
    val mapName: String = "",
    val explorationPct: Int = 0,
    val bossAlive: Boolean = true,
    val bossName: String = "",
    val bossHp: Int = 1,
    val bossMaxHp: Int = 1,
    val bossPhase: Int = 1,
    val bossDist: Float = 9999f
)

@Composable
fun GameScreen(
    engine: GameEngine,
    profile: PlayerProfile,
    currentUserId: String,
    remotePlayers: List<RoomPlayer>,
    remoteChests: List<RoomChest>,
    remoteBoss: RoomBoss?,
    recentEvents: List<RoomEvent>,
    cameraZoom: Float,
    isAdmin: Boolean,
    medkitCount: Int,
    onZoomChange: (Float) -> Unit,
    onSyncTick: (shooting: Boolean, syncBoss: Boolean) -> Unit,
    onUseMedkit: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var firing by remember { mutableStateOf(false) }
    var showMinimap by remember { mutableStateOf(true) }
    var renderTrigger by remember { mutableLongStateOf(0L) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var hud by remember {
        mutableStateOf(
            HudSnapshot(
                hp = engine.hp,
                maxHp = engine.maxHp,
                armor = engine.armor,
                maxArmor = engine.maxArmor,
                alive = engine.alive,
                mapName = engine.mapDef.name,
                bossAlive = engine.boss.alive,
                bossName = engine.mapDef.bossName,
                bossHp = engine.boss.hp,
                bossMaxHp = engine.boss.maxHp,
                bossPhase = engine.boss.phase
            )
        )
    }

    // Keep profile stats & remote entities synced into the engine
    LaunchedEffect(profile) {
        engine.applyProfileStats(profile)
    }
    LaunchedEffect(remoteChests) {
        engine.applyRemoteChests(remoteChests)
    }
    LaunchedEffect(remoteBoss) {
        engine.applyRemoteBoss(remoteBoss)
    }

    // Main 60 FPS game loop + ~6 Hz multiplayer Firestore sync
    LaunchedEffect(engine, profile.equippedWeaponId) {
        var lastNanos = 0L
        var syncAccum = 0f
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                elapsedSec += dt
                val syncBoss = engine.step(dt, joyX, joyY, firing, profile)
                syncAccum += dt
                if (syncAccum >= 0.18f || syncBoss) {
                    syncAccum = 0f
                    onSyncTick(firing, syncBoss)
                }
                val bDist = hypot(engine.boss.x - engine.playerX, engine.boss.y - engine.playerY)
                val nextHud = HudSnapshot(
                    hp = engine.hp,
                    maxHp = engine.maxHp,
                    armor = engine.armor,
                    maxArmor = engine.maxArmor,
                    alive = engine.alive,
                    respawnSec = (engine.respawnTimer.toInt() + 1).coerceAtLeast(1),
                    ammoInMag = engine.ammoInMag,
                    maxAmmo = engine.maxAmmo,
                    reloading = engine.reloadTimer > 0f,
                    nearChest = engine.nearbyChestId != null,
                    mapName = engine.mapDef.name,
                    explorationPct = engine.explorationPercent(),
                    bossAlive = engine.boss.alive,
                    bossName = engine.mapDef.bossName,
                    bossHp = engine.boss.hp,
                    bossMaxHp = engine.boss.maxHp.coerceAtLeast(1),
                    bossPhase = engine.boss.phase,
                    bossDist = bDist
                )
                if (nextHud != hud) {
                    hud = nextHud
                }
                renderTrigger++
            }
        }
    }

    val animatedBossProgress by animateFloatAsState(
        targetValue = (hud.bossHp.toFloat() / hud.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "bossHpProgress"
    )

    val otherPlayers = remember(remotePlayers, currentUserId) {
        remotePlayers.filter { it.userId != currentUserId }
    }
    val weapon = GameCatalog.weaponById(profile.equippedWeaponId)
    val latestEventText = recentEvents.firstOrNull { it.message.isNotBlank() }?.message

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        // FULL-BLEED 2D PIXEL TOP-DOWN WORLD CANVAS
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = renderTrigger // subscribe to 60fps updates
            val pulse = (sin(tick * 0.08f) + 1f) * 0.5f
            val map = engine.mapDef
            val shakeX = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f
            val shakeY = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f

            val camX = engine.playerX + shakeX
            val camY = engine.playerY + shakeY

            val halfW = (size.width / 2f) / cameraZoom
            val halfH = (size.height / 2f) / cameraZoom
            val minVisX = camX - halfW - 64f
            val maxVisX = camX + halfW + 64f
            val minVisY = camY - halfH - 64f
            val maxVisY = camY + halfH + 64f

            withTransform({
                translate(left = size.width / 2f, top = size.height / 2f)
                scale(scaleX = cameraZoom, scaleY = cameraZoom, pivot = Offset.Zero)
                translate(left = -camX, top = -camY)
            }) {
                // Detailed viewport-culled biome terrain, roads, landmarks, animated props & walls
                drawMapWorldLayer(
                    map = map,
                    minX = minVisX,
                    maxX = maxVisX,
                    minY = minVisY,
                    maxY = maxVisY,
                    zoom = cameraZoom,
                    pulse = pulse,
                    timeSec = elapsedSec
                )

                // Chests
                engine.chests.forEach { chest -> drawPixelChest(chest, pulse) }

                // Enemies
                engine.enemies.forEach { e -> drawEnemySprite(e) }

                // Boss
                drawBossSprite(engine.boss, map.bossType, pulse)

                // Remote online players + nicknames
                val textPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 20f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }
                otherPlayers.forEach { rp ->
                    drawRemotePlayer(rp)
                    drawContext.canvas.nativeCanvas.drawText(rp.nickname, rp.x.toFloat(), rp.y.toFloat() - 36f, textPaint)
                }

                // Local player
                if (engine.alive) {
                    if (engine.godMode) {
                        drawCircle(
                            AmberGold.copy(alpha = 0.24f + pulse * 0.14f),
                            radius = 34f + pulse * 5f,
                            center = Offset(engine.playerX, engine.playerY)
                        )
                        drawCircle(
                            AmberGold,
                            radius = 34f + pulse * 5f,
                            center = Offset(engine.playerX, engine.playerY),
                            style = Stroke(3.5f)
                        )
                    }
                    drawTopDownPlayer(
                        x = engine.playerX,
                        y = engine.playerY,
                        aimAngle = engine.aimAngle,
                        walkCycle = engine.walkCycle,
                        isMoving = engine.isMoving,
                        skinHex = profile.skinColor,
                        hairStyle = profile.hairStyle,
                        hairHex = profile.hairColor,
                        outfitHex = profile.outfitColor,
                        weaponId = profile.equippedWeaponId,
                        hitFlash = engine.hitFlash,
                        muzzleFlash = engine.muzzleFlash,
                        isLocal = true
                    )
                }

                // Bullets
                engine.bullets.forEach { b ->
                    drawCircle(Color(b.color).copy(alpha = 0.45f), b.radius * 1.9f, Offset(b.x, b.y))
                    drawCircle(Color(b.color), b.radius, Offset(b.x, b.y))
                    drawCircle(Color.White, b.radius * 0.45f, Offset(b.x, b.y))
                }

                // Pixel particles
                engine.particles.forEach { p ->
                    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                    drawRect(Color(p.color).copy(alpha = alpha), Offset(p.x, p.y), Size(p.size, p.size))
                }

                // Floating combat numbers & loot popups
                val floatPaint = android.graphics.Paint().apply {
                    textSize = 22f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }
                engine.floatingTexts.forEach { ft ->
                    floatPaint.color = ft.color.toInt()
                    floatPaint.alpha = (ft.life * 255f).toInt().coerceIn(0, 255)
                    drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, floatPaint)
                }
            }

            // Off-screen boss compass arrow so players can find the boss on big 2800x2800 maps
            if (engine.boss.alive) {
                val dx = engine.boss.x - camX
                val dy = engine.boss.y - camY
                val screenDist = hypot(dx * cameraZoom, dy * cameraZoom)
                val edgeR = minOf(size.width, size.height) * 0.36f
                if (screenDist > edgeR) {
                    val angle = atan2(dy, dx)
                    val ax = size.width / 2f + cos(angle) * edgeR
                    val ay = size.height / 2f + sin(angle) * edgeR
                    val deg = (angle * 180.0 / PI).toFloat()
                    rotate(degrees = deg, pivot = Offset(ax, ay)) {
                        val arrow = Path().apply {
                            moveTo(ax + 16f, ay)
                            lineTo(ax - 10f, ay - 10f)
                            lineTo(ax - 5f, ay)
                            lineTo(ax - 10f, ay + 10f)
                            close()
                        }
                        drawPath(arrow, color = EpicViolet.copy(alpha = 0.9f))
                        drawPath(arrow, color = Color.White, style = Stroke(2f))
                    }
                }
            }

            // Minimap top-right
            if (showMinimap) {
                val mapPx = 118.dp.toPx()
                drawMinimapOverlay(
                    topLeft = Offset(size.width - mapPx - 12.dp.toPx(), 108.dp.toPx()),
                    mapSizePx = mapPx,
                    worldSize = map.worldSize,
                    walls = map.walls,
                    playerX = engine.playerX,
                    playerY = engine.playerY,
                    remotePlayers = otherPlayers,
                    chests = engine.chests,
                    enemies = engine.enemies,
                    boss = engine.boss,
                    explored = engine.exploredGrid(),
                    gridSize = engine.gridSize
                )
            }
        }

        // --- TOP HUD ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // HP & Armor Card
                Surface(
                    color = SlateSurface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (engine.godMode) "HP ∞ GOD" else "HP ${hud.hp}/${hud.maxHp}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (engine.godMode) AmberGold else EmeraldHp
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text("Ур.${profile.level}", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        }
                        LinearProgressIndicator(
                            progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = if (hud.hp < hud.maxHp * 0.3f) DangerCrimson else EmeraldHp,
                            trackColor = VoidBg,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                        LinearProgressIndicator(
                            progress = { if (hud.maxArmor > 0) (hud.armor.toFloat() / hud.maxArmor).coerceIn(0f, 1f) else 0f },
                            color = ElectricCyan,
                            trackColor = VoidBg,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                }

                // Coins & Online badge
                Surface(
                    color = SlateSurface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("${profile.coins} 🪙", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        Text("Онлайн: ${otherPlayers.size + 1}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Quick Hub + Zoom toolbar row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudMiniButton(Icons.Default.ZoomOut, "Отдалить") { onZoomChange(cameraZoom - 0.22f) }
                    HudMiniButton(Icons.Default.ZoomIn, "Приблизить") { onZoomChange(cameraZoom + 0.22f) }
                    HudMiniButton(Icons.Default.Map, "Вся карта") {
                        onZoomChange(if (cameraZoom > 0.38f) 0.25f else 0.95f)
                        showMinimap = !showMinimap
                    }
                }
                Surface(
                    color = SlateSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${hud.mapName} • ${hud.explorationPct}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Boss Health Bar (reactively driven by HudSnapshot so it updates instantly on every hit)
            if (hud.bossAlive && (hud.bossDist < 920f || hud.bossHp < hud.bossMaxHp)) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = VoidBg.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, EpicViolet, RoundedCornerShape(8.dp))
                        .testTag("boss_health_card")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("БОСС: ${hud.bossName}", style = MaterialTheme.typography.labelLarge, color = EpicViolet)
                            Spacer(modifier = Modifier.weight(1f))
                            Text("Ф.${hud.bossPhase} • ${hud.bossHp}/${hud.bossMaxHp}", style = MaterialTheme.typography.bodyMedium, color = AmberGold)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { animatedBossProgress },
                            color = DangerCrimson,
                            trackColor = SlateSurface,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // Live online event ticker
            if (!latestEventText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = VoidBg.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = latestEventText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberGold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // --- DEATH / RESPAWN OVERLAY ---
        if (!hud.alive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(SlateSurface)
                        .border(2.dp, DangerCrimson, RoundedCornerShape(14.dp))
                        .padding(24.dp)
                ) {
                    Text("ВЫ ПОГИБЛИ", style = MaterialTheme.typography.headlineLarge, color = DangerCrimson)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Возрождение через ${hud.respawnSec} с", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { engine.instantRespawn() },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                        modifier = Modifier.height(48.dp).testTag("respawn_button")
                    ) {
                        Text("ВОЗРОДИТЬСЯ", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // --- BOTTOM CONTROLS (Joystick + Action Buttons + Hub Navigation Strip) ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Virtual Joystick
                VirtualJoystick(
                    onMove = { x, y ->
                        joyX = x
                        joyY = y
                    },
                    modifier = Modifier.size(134.dp).testTag("virtual_joystick")
                )

                // Right-side Mobile Action Cluster
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Ammo & Weapon Indicator
                    Surface(
                        color = VoidBg.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = if (hud.reloading) "Перезарядка..." else "${weapon.name}  ${hud.ammoInMag}/${hud.maxAmmo}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hud.reloading) AmberGold else ElectricCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Quick Medkit
                        CircleActionButton(
                            icon = Icons.Default.MedicalServices,
                            label = "$medkitCount",
                            accent = EmeraldHp,
                            sizeDp = 52
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUseMedkit()
                        }

                        // Interact (Chest)
                        val nearChest = hud.nearChest
                        CircleActionButton(
                            icon = Icons.Default.TouchApp,
                            label = if (nearChest) "ОТКР" else "ЛУТ",
                            accent = if (nearChest) AmberGold else SlateBorder,
                            highlighted = nearChest,
                            sizeDp = 56
                        ) {
                            if (engine.interactWithNearbyChest() != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Reload button
                        CircleActionButton(
                            icon = Icons.Default.Refresh,
                            label = "R",
                            accent = ElectricCyan,
                            sizeDp = 58
                        ) {
                            engine.startReload(profile)
                        }

                        // Hold-to-Shoot Trigger
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(if (firing) DangerCrimson else AmberGold)
                                .border(3.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        firing = true
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        do {
                                            val ev = awaitPointerEvent()
                                        } while (ev.changes.any { it.pressed })
                                        firing = false
                                    }
                                }
                                .testTag("shoot_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = "Огонь", tint = VoidBg, modifier = Modifier.size(38.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Hub Navigation Bar
            Surface(
                color = SlateSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HubBarItem(Icons.Default.Map, "Карты", ElectricCyan) { onNavigate(AppScreen.MAPS) }
                    HubBarItem(Icons.Default.Backpack, "Сумка", AmberGold) { onNavigate(AppScreen.INVENTORY) }
                    HubBarItem(Icons.Default.Storefront, "Магазин", EmeraldHp) { onNavigate(AppScreen.SHOP) }
                    HubBarItem(Icons.Default.Face, "Герой", Color.White) { onNavigate(AppScreen.CREATOR) }
                    if (isAdmin) {
                        HubBarItem(Icons.Default.AdminPanelSettings, "Админ", EpicViolet) { onNavigate(AppScreen.ADMIN) }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                val center = Offset(size.width / 2f, size.height / 2f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var cur = down.position - center
                    val d0 = hypot(cur.x, cur.y)
                    if (d0 > maxR) cur = Offset(cur.x / d0 * maxR, cur.y / d0 * maxR)
                    knobOffset = cur
                    onMove(cur.x / maxR, cur.y / maxR)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val p = ev.changes.firstOrNull { it.id == down.id }
                        if (p == null || !p.pressed) break
                        var delta = p.position - center
                        val dist = hypot(delta.x, delta.y)
                        if (dist > maxR) delta = Offset(delta.x / dist * maxR, delta.y / dist * maxR)
                        knobOffset = delta
                        onMove(delta.x / maxR, delta.y / maxR)
                    }
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outer = size.width * 0.44f
            drawCircle(VoidBg.copy(alpha = 0.55f), outer, c)
            drawCircle(ElectricCyan.copy(alpha = 0.55f), outer, c, style = Stroke(3.dp.toPx()))
            drawCircle(ElectricCyan.copy(alpha = 0.85f), outer * 0.42f, c + knobOffset)
            drawCircle(Color.White.copy(alpha = 0.5f), outer * 0.16f, c + knobOffset)
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean = false,
    sizeDp: Int,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (highlighted) accent else SlateSurface.copy(alpha = 0.90f))
            .border(2.dp, accent, CircleShape)
            .clickable { onClick() },
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (highlighted) VoidBg else accent, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (highlighted) VoidBg else Color.White, fontSize = 8.sp)
    }
}

@Composable
private fun HudMiniButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SlateSurface.copy(alpha = 0.85f))
            .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
    ) {
        Icon(icon, contentDescription = desc, tint = ElectricCyan, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun HubBarItem(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontSize = 11.sp)
    }
}
