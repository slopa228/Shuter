package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Whatshot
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.local.LocalExtrasState
import com.example.data.model.ExtraCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.HeroClass
import com.example.data.model.PlayerProfile
import com.example.data.model.RoomBoss
import com.example.data.model.RoomChest
import com.example.data.model.RoomEvent
import com.example.data.model.RoomPlayer
import com.example.game.ArenaEventKind
import com.example.game.GameEngine
import com.example.ui.AppScreen
import com.example.ui.components.PixelHeroPortrait
import com.example.ui.components.drawActiveGrenade
import com.example.ui.components.drawBossSprite
import com.example.ui.components.drawBreakableWall
import com.example.ui.components.drawCompanionDrone
import com.example.ui.components.drawEnemySprite
import com.example.ui.components.drawExplosiveBarrel
import com.example.ui.components.drawGroundDecal
import com.example.ui.components.drawGroundPickup
import com.example.ui.components.drawMapWorldLayer
import com.example.ui.components.drawMinimapOverlay
import com.example.ui.components.drawPixelChest
import com.example.ui.components.drawRemotePlayer
import com.example.game.DeadReckoning
import com.example.ui.components.drawShockwaveRing
import com.example.ui.components.drawTeleporterPad
import com.example.ui.components.drawTopDownPlayer
import com.example.ui.components.drawTrapPad
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBg
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private class RemotePlayerSmoothState(
    var x: Float,
    var y: Float,
    var aimAngle: Float,
    var targetX: Float,
    var targetY: Float,
    var targetAimAngle: Float,
    var walkCycle: Float = 0f,
    var isMoving: Boolean = false,
    var moveHoldTimer: Float = 0f,
    var muzzleFlash: Float = 0f,
    var shooting: Boolean = false,
    var alive: Boolean = true,
    val motion: DeadReckoning = DeadReckoning().apply { onSnapshot(targetX, targetY) }
)

private fun lerpAngleRad(current: Float, target: Float, alpha: Float): Float {
    var diff = (target - current) % (2f * PI.toFloat())
    if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
    if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
    return current + diff * alpha
}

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
    val fireReadyFraction: Float = 1f,
    val ultReadyFraction: Float = 1f,
    val ultCooldownSec: Float = 0f,
    val nearChest: Boolean = false,
    val mapName: String = "",
    val explorationPct: Int = 0,
    val bossAlive: Boolean = true,
    val bossGolden: Boolean = false,
    val bossName: String = "",
    val bossHp: Int = 1,
    val bossMaxHp: Int = 1,
    val bossPhase: Int = 1,
    val showBossBar: Boolean = false,
    val survivalWave: Int = 1,
    val isSurvival: Boolean = false,
    val enemiesLeft: Int = 0,
    val comboCount: Int = 0,
    val comboTimerFrac: Float = 0f,
    val dodgeCooldownSec: Float = 0f,
    val grenadeCooldownSec: Float = 0f,
    val turboSec: Int = 0,
    val magnetSec: Int = 0,
    val activeEvent: ArenaEventKind = ArenaEventKind.NONE,
    val eventBannerText: String = "",
    val eventBannerVisible: Boolean = false
)

@Composable
fun GameScreen(
    engine: GameEngine,
    profile: PlayerProfile,
    extras: LocalExtrasState,
    currentUserId: String,
    remotePlayers: List<RoomPlayer>,
    remoteChests: List<RoomChest>,
    remoteBoss: RoomBoss?,
    recentEvents: List<RoomEvent>,
    giftCount: Int,
    cameraZoom: Float,
    isAdmin: Boolean,
    isOffline: Boolean = false,
    medkitCount: Int,
    mapResetSecondsLeft: Int = 300,
    onZoomChange: (Float) -> Unit,
    onSyncTick: (shooting: Boolean, syncBoss: Boolean) -> Unit,
    onUseMedkit: () -> Unit,
    onTriggerUlt: () -> Unit,
    onSendChat: (String) -> Unit,
    onSendPing: (String, Long) -> Unit,
    onExitOffline: () -> Unit = {},
    onNavigate: (AppScreen) -> Unit
) {
    BackHandler { onNavigate(AppScreen.MENU) }
    val haptics = LocalHapticFeedback.current
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var aimX by remember { mutableFloatStateOf(0f) }
    var aimY by remember { mutableFloatStateOf(0f) }
    var firing by remember { mutableStateOf(false) }
    var showMinimap by remember { mutableStateOf(true) }
    var showChat by remember { mutableStateOf(false) }
    var expandSideDock by remember { mutableStateOf(true) }
    var renderTrigger by remember { mutableLongStateOf(0L) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    val heroClass = remember(extras.heroClassId) { HeroClass.byId(extras.heroClassId) }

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
                bossGolden = engine.boss.isGolden,
                bossName = engine.mapDef.bossName,
                bossHp = engine.boss.hp,
                bossMaxHp = engine.boss.maxHp,
                bossPhase = engine.boss.phase,
                isSurvival = engine.isSurvivalMode(),
                survivalWave = engine.survivalWave
            )
        )
    }

    LaunchedEffect(profile) { engine.applyProfileStats(profile) }
    LaunchedEffect(remoteChests) { engine.applyRemoteChests(remoteChests) }
    LaunchedEffect(remoteBoss) { engine.applyRemoteBoss(remoteBoss) }
    // Push incoming remote team pings into world map
    LaunchedEffect(recentEvents) {
        recentEvents.filter { it.eventType == "PING" && it.userId != currentUserId }.take(5).forEach { ev ->
            engine.addOrRefreshWorldPing(ev.docId, ev.x.toFloat(), ev.y.toFloat(), ev.message.substringAfter(": ").ifBlank { "Метка" }, 0xFF00E5FFL)
        }
    }

    // Hoisted drawing objects to eliminate GC allocations inside the 60 FPS Canvas loop
    val pingPaint = remember {
        android.graphics.Paint().apply {
            textSize = 18f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val playerNamePaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 20f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val floatTextPaint = remember {
        android.graphics.Paint().apply {
            textSize = 22f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val conePath = remember { Path() }
    val arrowPath = remember { Path() }

    val otherPlayers = remember(remotePlayers, currentUserId) {
        remotePlayers.filter { it.userId != currentUserId }
    }
    val remoteSmoothStates = remember { mutableMapOf<String, RemotePlayerSmoothState>() }
    val remoteMinimapPositions = remember { mutableMapOf<String, Offset>() }

    LaunchedEffect(otherPlayers) {
        val activeIds = HashSet<String>(otherPlayers.size)
        for (rp in otherPlayers) {
            activeIds.add(rp.userId)
            val tx = rp.x.toFloat()
            val ty = rp.y.toFloat()
            val ta = rp.aimAngle.toFloat()
            val existing = remoteSmoothStates[rp.userId]
            existing?.motion?.onSnapshot(tx, ty)
            if (existing == null) {
                remoteSmoothStates[rp.userId] = RemotePlayerSmoothState(
                    x = tx,
                    y = ty,
                    aimAngle = ta,
                    targetX = tx,
                    targetY = ty,
                    targetAimAngle = ta,
                    shooting = rp.shooting,
                    alive = rp.alive
                )
            } else {
                val dist = hypot(tx - existing.x, ty - existing.y)
                val shouldSnap = (!existing.alive && rp.alive) || dist > 420f
                existing.targetX = tx
                existing.targetY = ty
                existing.targetAimAngle = ta
                existing.shooting = rp.shooting
                existing.alive = rp.alive
                if (rp.shooting) existing.muzzleFlash = max(existing.muzzleFlash, 0.09f)
                if (shouldSnap) {
                    existing.x = tx
                    existing.y = ty
                    existing.aimAngle = ta
                    existing.isMoving = false
                    existing.moveHoldTimer = 0f
                } else if (dist > 2.0f) {
                    existing.moveHoldTimer = 0.16f
                }
            }
        }
        val it = remoteSmoothStates.keys.iterator()
        while (it.hasNext()) {
            if (it.next() !in activeIds) it.remove()
        }
    }

    LaunchedEffect(engine, profile.equippedWeaponId, heroClass) {
        var lastNanos = 0L
        var syncAccum = 0f
        var hudAccum = 0f
        var lastSentX = engine.playerX
        var lastSentY = engine.playerY
        var lastSentAim = engine.aimAngle
        var lastSentFiring = false
        var lastSentAlive = engine.alive
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                elapsedSec += dt
                val syncBoss = engine.step(dt, joyX, joyY, firing, profile, aimX, aimY)
                if (remoteSmoothStates.isNotEmpty()) {
                    val posAlpha = 1f - exp(-12f * dt)
                    val aimAlpha = 1f - exp(-16f * dt)
                    for (st in remoteSmoothStates.values) {
                        val prevX = st.x
                        val prevY = st.y
                        st.targetX = st.motion.predictX()
                        st.targetY = st.motion.predictY()
                        st.x += (st.targetX - st.x) * posAlpha
                        st.y += (st.targetY - st.y) * posAlpha
                        st.aimAngle = lerpAngleRad(st.aimAngle, st.targetAimAngle, aimAlpha)
                        val moved = hypot(st.x - prevX, st.y - prevY)
                        if (moved > 0.25f || hypot(st.targetX - st.x, st.targetY - st.y) > 2.5f) {
                            st.moveHoldTimer = 0.14f
                        } else if (st.moveHoldTimer > 0f) {
                            st.moveHoldTimer = max(0f, st.moveHoldTimer - dt)
                        }
                        st.isMoving = st.moveHoldTimer > 0f && st.alive
                        if (st.isMoving) {
                            st.walkCycle += dt * 11f
                        }
                        if (st.muzzleFlash > 0f) st.muzzleFlash = max(0f, st.muzzleFlash - dt)
                        if (st.shooting && st.alive) st.muzzleFlash = max(st.muzzleFlash, 0.08f)
                    }
                }
                syncAccum += dt
                val movedSinceSync = hypot(engine.playerX - lastSentX, engine.playerY - lastSentY) > 2.5f
                val aimChangedSinceSync = abs(engine.aimAngle - lastSentAim) > 0.06f
                val stateChanged = (firing != lastSentFiring) || (engine.alive != lastSentAlive)
                val shouldSync = syncBoss ||
                    stateChanged ||
                    ((movedSinceSync || aimChangedSinceSync || firing) && syncAccum >= 0.12f) ||
                    syncAccum >= 0.85f
                if (shouldSync) {
                    syncAccum = 0f
                    lastSentX = engine.playerX
                    lastSentY = engine.playerY
                    lastSentAim = engine.aimAngle
                    lastSentFiring = firing
                    lastSentAlive = engine.alive
                    onSyncTick(firing, syncBoss)
                }
                hudAccum += dt
                if (hudAccum >= 0.1f) {
                    hudAccum = 0f
                    val bDist = hypot(engine.boss.x - engine.playerX, engine.boss.y - engine.playerY)
                    val activeW = GameCatalog.weaponById(profile.equippedWeaponId)
                    val readyFrac = when {
                        engine.reloadTimer > 0f -> (1f - engine.reloadTimer / activeW.reloadSec.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        engine.fireCooldown > 0f -> (1f - engine.fireCooldown / activeW.fireCooldownSec.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val ultFrac = (1f - engine.ultCooldown / heroClass.cooldownSec.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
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
                        fireReadyFraction = readyFrac,
                        ultReadyFraction = ultFrac,
                        ultCooldownSec = engine.ultCooldown,
                        nearChest = engine.nearbyChestId != null,
                        mapName = engine.mapDef.name,
                        explorationPct = engine.explorationPercent(),
                        bossAlive = engine.boss.alive,
                        bossGolden = engine.boss.isGolden,
                        bossName = if (engine.boss.isGolden) "Золотой ${engine.mapDef.bossName}" else engine.mapDef.bossName,
                        bossHp = engine.boss.hp,
                        bossMaxHp = engine.boss.maxHp.coerceAtLeast(1),
                        bossPhase = engine.boss.phase,
                        showBossBar = engine.boss.alive && (bDist < 960f || engine.boss.hp < engine.boss.maxHp),
                        survivalWave = engine.survivalWave,
                        isSurvival = engine.isSurvivalMode(),
                        enemiesLeft = engine.enemies.size,
                        comboCount = engine.comboCount,
                        comboTimerFrac = (engine.comboTimer / engine.comboMaxTime.coerceAtLeast(0.1f)).coerceIn(0f, 1f),
                        dodgeCooldownSec = engine.dodgeCooldown,
                        grenadeCooldownSec = engine.grenadeCooldown,
                        turboSec = if (engine.turboTimer > 0f) engine.turboTimer.toInt() + 1 else 0,
                        magnetSec = if (engine.magnetTimer > 0f) engine.magnetTimer.toInt() + 1 else 0,
                        activeEvent = engine.activeEvent,
                        eventBannerText = engine.eventBannerText,
                        eventBannerVisible = engine.eventBannerTimer > 0f
                    )
                    if (nextHud != hud) hud = nextHud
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

    val weapon = GameCatalog.weaponById(profile.equippedWeaponId)
    val latestEventText = recentEvents.firstOrNull { it.message.isNotBlank() }?.message
    val droneDef = remember(extras.equippedDroneId) { ExtraCatalog.droneById(extras.equippedDroneId) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        val isLandscape = maxWidth > maxHeight

        // FULL-BLEED 2D PIXEL TOP-DOWN WORLD CANVAS
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = renderTrigger
            val pulse = (sin(tick * 0.08f) + 1f) * 0.5f
            val map = engine.mapDef
            val shakeX = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f
            val shakeY = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f

            val camX = engine.playerX + shakeX
            val camY = engine.playerY + shakeY
            val halfW = (size.width / 2f) / cameraZoom
            val halfH = (size.height / 2f) / cameraZoom

            withTransform({
                translate(left = size.width / 2f, top = size.height / 2f)
                scale(scaleX = cameraZoom, scaleY = cameraZoom, pivot = Offset.Zero)
                translate(left = -camX, top = -camY)
            }) {
                drawMapWorldLayer(
                    map = map,
                    minX = camX - halfW - 64f,
                    maxX = camX + halfW + 64f,
                    minY = camY - halfH - 64f,
                    maxY = camY + halfH + 64f,
                    zoom = cameraZoom,
                    pulse = pulse,
                    timeSec = elapsedSec
                )

                // Ground blood splatters & skeleton bone decals
                engine.decals.forEach { d -> drawGroundDecal(d) }

                // Floor traps & teleporters
                engine.traps.forEach { t -> drawTrapPad(t, engine.isTrapActive(t), engine.isTrapWarning(t)) }
                engine.teleporters.forEach { tp ->
                    drawTeleporterPad(tp.ax, tp.ay, tp.color, elapsedSec)
                    drawTeleporterPad(tp.bx, tp.by, tp.color, elapsedSec)
                }

                // Breakable secret crates/walls & explosive fuel barrels
                engine.breakables.forEach { bw -> drawBreakableWall(bw) }
                engine.barrels.forEach { barrel -> drawExplosiveBarrel(barrel, pulse) }

                // Live magnetic ground pickups
                engine.pickups.forEach { p -> drawGroundPickup(p, elapsedSec) }

                // Chests
                engine.chests.forEach { chest -> drawPixelChest(chest, pulse) }

                // Shockwave blast rings & active arcing frag grenades
                engine.shockwaves.forEach { s -> drawShockwaveRing(s) }
                engine.grenades.forEach { g -> drawActiveGrenade(g, pulse) }

                // Fast zero-allocation warm lantern pool & translucent flashlight cone
                if (engine.alive) {
                    drawCircle(Color(0xFFFFB74D).copy(alpha = 0.06f), radius = 225f, center = Offset(engine.playerX, engine.playerY))
                    drawCircle(Color(0xFFFFD885).copy(alpha = 0.10f), radius = 128f, center = Offset(engine.playerX, engine.playerY))
                    val spread = 0.34f
                    val beamLen = 275f
                    conePath.reset()
                    conePath.moveTo(engine.playerX, engine.playerY)
                    conePath.lineTo(engine.playerX + cos(engine.aimAngle - spread) * beamLen, engine.playerY + sin(engine.aimAngle - spread) * beamLen)
                    conePath.lineTo(engine.playerX + cos(engine.aimAngle + spread) * beamLen, engine.playerY + sin(engine.aimAngle + spread) * beamLen)
                    conePath.close()
                    drawPath(path = conePath, color = Color(0xFFFFF3C4).copy(alpha = 0.10f))
                }

                // Enemies (Zombies & Shooting Skeletons)
                engine.enemies.forEach { e -> drawEnemySprite(e) }

                // Boss with laser charge telegraph line
                drawBossSprite(engine.boss, map.bossType, pulse, engine.playerX, engine.playerY)

                // World Team Pings (reuses hoisted pingPaint)
                engine.worldPings.forEach { pg ->
                    drawCircle(Color(pg.color).copy(alpha = 0.25f + pulse * 0.2f), radius = 36f + pulse * 10f, center = Offset(pg.x, pg.y))
                    drawCircle(Color(pg.color), radius = 36f, center = Offset(pg.x, pg.y), style = Stroke(3f))
                    pingPaint.color = pg.color.toInt()
                    drawContext.canvas.nativeCanvas.drawText(pg.text, pg.x, pg.y - 44f, pingPaint)
                }

                // Remote online players (smoothed 60 FPS position, aim & walk cycle)
                otherPlayers.forEach { rp ->
                    val st = remoteSmoothStates[rp.userId]
                    val rx = st?.x ?: rp.x.toFloat()
                    val ry = st?.y ?: rp.y.toFloat()
                    val ra = st?.aimAngle ?: rp.aimAngle.toFloat()
                    val wc = st?.walkCycle ?: 0f
                    val mv = st?.isMoving ?: false
                    val mf = st?.muzzleFlash ?: (if (rp.shooting) 0.08f else 0f)
                    drawRemotePlayer(
                        rp = rp,
                        renderX = rx,
                        renderY = ry,
                        renderAimAngle = ra,
                        walkCycle = wc,
                        isMoving = mv,
                        muzzleFlash = mf
                    )
                    if (rp.alive) {
                        drawContext.canvas.nativeCanvas.drawText(rp.nickname, rx, ry - 36f, playerNamePaint)
                    }
                }

                // Companion drone
                if (droneDef != null && engine.alive) {
                    drawCompanionDrone(engine.droneX, engine.droneY, engine.droneAngle, droneDef.colorHex, pulse)
                }

                // Local player with wings, aura, dome shield, rage ring
                if (engine.alive) {
                    if (engine.godMode) {
                        drawCircle(AmberGold.copy(alpha = 0.24f + pulse * 0.14f), radius = 38f + pulse * 5f, center = Offset(engine.playerX, engine.playerY))
                        drawCircle(AmberGold, radius = 38f + pulse * 5f, center = Offset(engine.playerX, engine.playerY), style = Stroke(3.5f))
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
                        isLocal = true,
                        wingsId = extras.equippedWingsId,
                        auraId = extras.equippedAuraId,
                        domeActive = engine.domeTimer > 0f,
                        rageActive = engine.rageTimer > 0f,
                        pulse = pulse,
                        armorHex = GameCatalog.armorById(profile.equippedArmorId)?.colorHex
                    )
                }

                // Bullets
                engine.bullets.forEach { b ->
                    drawCircle(Color(b.color).copy(alpha = 0.45f), b.radius * 1.9f, Offset(b.x, b.y))
                    drawCircle(Color(b.color), b.radius, Offset(b.x, b.y))
                    drawCircle(Color.White, b.radius * 0.45f, Offset(b.x, b.y))
                }

                // Particles
                engine.particles.forEach { p ->
                    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                    drawRect(Color(p.color).copy(alpha = alpha), Offset(p.x, p.y), Size(p.size, p.size))
                }

                // Floating text (reuses hoisted floatTextPaint)
                engine.floatingTexts.forEach { ft ->
                    floatTextPaint.color = ft.color.toInt()
                    floatTextPaint.alpha = (ft.life * 255f).toInt().coerceIn(0, 255)
                    drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, floatTextPaint)
                }
            }

            // Fast zero-allocation edge vignette bars (avoids allocating a full-screen radialGradient shader every frame!)
            val edgeCol = Color(0xFF050705).copy(alpha = 0.44f)
            val edgeT = size.height * 0.14f
            val edgeS = size.width * 0.12f
            drawRect(edgeCol, Offset.Zero, Size(size.width, edgeT))
            drawRect(edgeCol, Offset(0f, size.height - edgeT), Size(size.width, edgeT))
            drawRect(edgeCol.copy(alpha = 0.30f), Offset.Zero, Size(edgeS, size.height))
            drawRect(edgeCol.copy(alpha = 0.30f), Offset(size.width - edgeS, 0f), Size(edgeS, size.height))

            // Off-screen boss compass arrow (reuses hoisted arrowPath)
            if (engine.boss.alive) {
                val dx = engine.boss.x - camX
                val dy = engine.boss.y - camY
                val screenDist = hypot(dx * cameraZoom, dy * cameraZoom)
                val edgeR = minOf(size.width, size.height) * 0.37f
                if (screenDist > edgeR) {
                    val angle = atan2(dy, dx)
                    val ax = size.width / 2f + cos(angle) * edgeR
                    val ay = size.height / 2f + sin(angle) * edgeR
                    rotate(degrees = (angle * 180.0 / PI).toFloat(), pivot = Offset(ax, ay)) {
                        arrowPath.reset()
                        arrowPath.moveTo(ax + 16f, ay)
                        arrowPath.lineTo(ax - 10f, ay - 10f)
                        arrowPath.lineTo(ax - 5f, ay)
                        arrowPath.lineTo(ax - 10f, ay + 10f)
                        arrowPath.close()
                        drawPath(arrowPath, color = if (engine.boss.isGolden) AmberGold else EpicViolet.copy(alpha = 0.9f))
                        drawPath(arrowPath, color = Color.White, style = Stroke(2f))
                    }
                }
            }

            // Magnet / Omega drone chest pointer arrow
            if (droneDef?.chestPointer == true) {
                val nearC = engine.chests.filter { !it.opened }.minByOrNull { hypot(it.x.toFloat() - engine.playerX, it.y.toFloat() - engine.playerY) }
                if (nearC != null) {
                    val cdx = nearC.x.toFloat() - camX
                    val cdy = nearC.y.toFloat() - camY
                    val distPx = hypot(cdx * cameraZoom, cdy * cameraZoom)
                    val r = minOf(size.width, size.height) * 0.31f
                    if (distPx > r) {
                        val ang = atan2(cdy, cdx)
                        val px = size.width / 2f + cos(ang) * r
                        val py = size.height / 2f + sin(ang) * r
                        rotate(degrees = (ang * 180.0 / PI).toFloat(), pivot = Offset(px, py)) {
                            drawCircle(AmberGold, radius = 6f, center = Offset(px, py))
                        }
                    }
                }
            }

            // Minimap placement adjusted cleanly for landscape vs portrait
            if (showMinimap) {
                val mapPx = if (isLandscape) 104.dp.toPx() else 112.dp.toPx()
                val topOffset = if (isLandscape) 66.dp.toPx() else 112.dp.toPx()
                remoteMinimapPositions.clear()
                remoteSmoothStates.forEach { (uid, st) ->
                    remoteMinimapPositions[uid] = Offset(st.x, st.y)
                }
                drawMinimapOverlay(
                    topLeft = Offset(size.width - mapPx - 12.dp.toPx(), topOffset),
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
                    gridSize = engine.gridSize,
                    pings = engine.worldPings,
                    remotePositions = remoteMinimapPositions
                )
            }
        }

        // --- TOP HUD (ADAPTIVE: ultra-sleek single row in LANDSCAPE!) ---
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left compact retro survival portrait + HP/Shield card
                Surface(
                    color = Color(0xFF1A1D1E).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.width(226.dp).border(2.dp, Color(0xFFB5B9BC), RoundedCornerShape(4.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PixelHeroPortrait(
                            skinHex = profile.skinColor,
                            hairStyle = profile.hairStyle,
                            hairHex = profile.hairColor,
                            modifier = Modifier
                                .size(38.dp)
                                .border(1.5.dp, Color(0xFFE5E7EB), RoundedCornerShape(2.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (engine.godMode) "HP ∞" else "${hud.hp}/${hud.maxHp}", style = MaterialTheme.typography.labelLarge, color = if (engine.godMode) AmberGold else EmeraldHp, fontSize = 10.sp)
                                Spacer(modifier = Modifier.weight(1f))
                                Text("Ур.${profile.level}", style = MaterialTheme.typography.bodyMedium, color = AmberGold, fontSize = 10.sp)
                            }
                            LinearProgressIndicator(
                                progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = if (hud.hp < hud.maxHp * 0.3f) DangerCrimson else Color(0xFF65A30D),
                                trackColor = Color(0xFF0D0F10),
                                modifier = Modifier.fillMaxWidth().height(6.dp)
                            )
                            LinearProgressIndicator(
                                progress = { if (hud.maxArmor > 0) (hud.armor.toFloat() / hud.maxArmor).coerceIn(0f, 1f) else 0f },
                                color = Color(0xFF3B82F6),
                                trackColor = Color(0xFF0D0F10),
                                modifier = Modifier.fillMaxWidth().height(5.dp)
                            )
                        }
                    }
                }

                // Center: Boss HP bar or Survival Wave badge!
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                    if (hud.isSurvival) {
                        Surface(
                            color = VoidBg.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(1.5.dp, AmberGold, RoundedCornerShape(8.dp))
                        ) {
                            Text(
                                "ВОЛНА ${hud.survivalWave}  •  Врагов: ${hud.enemiesLeft + if (hud.bossAlive) 1 else 0}",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else if (hud.showBossBar) {
                        Surface(
                            color = VoidBg.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, if (hud.bossGolden) AmberGold else EpicViolet, RoundedCornerShape(8.dp))
                                .testTag("boss_health_card")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(hud.bossName, style = MaterialTheme.typography.labelLarge, color = if (hud.bossGolden) AmberGold else EpicViolet, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                    Text("Ф.${hud.bossPhase} • ${hud.bossHp}/${hud.bossMaxHp}", style = MaterialTheme.typography.bodyMedium, color = AmberGold, fontSize = 10.sp)
                                }
                                LinearProgressIndicator(
                                    progress = { animatedBossProgress },
                                    color = if (hud.bossGolden) AmberGold else DangerCrimson,
                                    trackColor = SlateSurface,
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    } else if (!latestEventText.isNullOrBlank()) {
                        Surface(color = VoidBg.copy(alpha = 0.68f), shape = RoundedCornerShape(6.dp)) {
                            Text(latestEventText, style = MaterialTheme.typography.bodyMedium, color = AmberGold, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }

                // Right compact controls & coins
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = SlateSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.dp, if (isOffline) ElectricCyan.copy(alpha = 0.7f) else AmberGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .then(if (isOffline) Modifier.clickable { onExitOffline() } else Modifier)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), horizontalAlignment = Alignment.End) {
                            Text("${ExtraCatalog.formatCoins(profile.coins)} 🪙", style = MaterialTheme.typography.labelLarge, color = AmberGold, fontSize = 11.sp)
                            Text(if (isOffline) "Офлайн • Войти" else "Онлайн: ${otherPlayers.size + 1}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan, fontSize = 9.sp)
                        }
                    }
                    HudMiniButton(Icons.Default.ZoomOut, "Отдалить") { onZoomChange(cameraZoom - 0.22f) }
                    HudMiniButton(Icons.Default.ZoomIn, "Приблизить") { onZoomChange(cameraZoom + 0.22f) }
                    HudMiniButton(Icons.Default.Map, "Вся карта") { showMinimap = !showMinimap }
                    HudMiniButton(Icons.Default.Chat, "Чат") { showChat = !showChat }
                }
            }

            // Landscape collapsible left-edge hub dock
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .safeDrawingPadding()
                    .padding(start = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactSideDockButton(Icons.Default.Menu, "Меню", AmberGold) { expandSideDock = !expandSideDock }
                if (expandSideDock) {
                    CompactSideDockButton(Icons.Default.Home, "В меню", AmberGold) { onNavigate(AppScreen.MENU) }
                    CompactSideDockButton(Icons.Default.Map, "Карты", ElectricCyan) { onNavigate(AppScreen.MAPS) }
                    CompactSideDockButton(Icons.Default.Backpack, "Сумка", AmberGold) { onNavigate(AppScreen.INVENTORY) }
                    CompactSideDockButton(Icons.Default.Storefront, "Магазин", EmeraldHp) { onNavigate(AppScreen.SHOP) }
                    CompactSideDockButton(Icons.Default.GpsFixed, "ПвП", DangerCrimson) { onNavigate(AppScreen.PVP) }
                    CompactSideDockButton(Icons.Default.EmojiEvents, "Классы и задания", AmberGold, giftCount) { onNavigate(AppScreen.EXTRAS) }
                    CompactSideDockButton(Icons.Default.Face, "Герой", Color.White) { onNavigate(AppScreen.CREATOR) }
                    if (isAdmin) {
                        CompactSideDockButton(Icons.Default.AdminPanelSettings, "Админ", EpicViolet) { onNavigate(AppScreen.ADMIN) }
                    }
                }
            }
        } else {
            // PORTRAIT TOP HUD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFF1A1D1E).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).border(2.dp, Color(0xFFB5B9BC), RoundedCornerShape(4.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PixelHeroPortrait(
                                skinHex = profile.skinColor,
                                hairStyle = profile.hairStyle,
                                hairHex = profile.hairColor,
                                modifier = Modifier
                                    .size(42.dp)
                                    .border(1.5.dp, Color(0xFFE5E7EB), RoundedCornerShape(2.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (engine.godMode) "HP ∞ GOD" else "HP ${hud.hp}/${hud.maxHp}", style = MaterialTheme.typography.bodyMedium, color = if (engine.godMode) AmberGold else EmeraldHp)
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text("Ур.${profile.level}", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                                }
                                LinearProgressIndicator(
                                    progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    color = if (hud.hp < hud.maxHp * 0.3f) DangerCrimson else Color(0xFF65A30D),
                                    trackColor = Color(0xFF0D0F10),
                                    modifier = Modifier.fillMaxWidth().height(7.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { if (hud.maxArmor > 0) (hud.armor.toFloat() / hud.maxArmor).coerceIn(0f, 1f) else 0f },
                                    color = Color(0xFF3B82F6),
                                    trackColor = Color(0xFF0D0F10),
                                    modifier = Modifier.fillMaxWidth().height(5.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        color = SlateSurface.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, if (isOffline) ElectricCyan.copy(alpha = 0.7f) else AmberGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .then(if (isOffline) Modifier.clickable { onExitOffline() } else Modifier)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.End) {
                            Text("${ExtraCatalog.formatCoins(profile.coins)} 🪙", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            Text(if (isOffline) "Офлайн • Войти" else "Онлайн: ${otherPlayers.size + 1}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudMiniButton(Icons.Default.Home, "В меню") { onNavigate(AppScreen.MENU) }
                        HudMiniButton(Icons.Default.ZoomOut, "Отдалить") { onZoomChange(cameraZoom - 0.22f) }
                        HudMiniButton(Icons.Default.ZoomIn, "Приблизить") { onZoomChange(cameraZoom + 0.22f) }
                        HudMiniButton(Icons.Default.Map, "Вся карта") {
                            onZoomChange(if (cameraZoom > 0.38f) 0.25f else 0.95f)
                            showMinimap = !showMinimap
                        }
                        HudMiniButton(Icons.Default.Chat, "Чат") { showChat = !showChat }
                    }
                    Surface(color = SlateSurface.copy(alpha = 0.85f), shape = RoundedCornerShape(8.dp)) {
                        val secLeft = mapResetSecondsLeft.coerceAtLeast(0)
                        val resetText = "${secLeft / 60}:${(secLeft % 60).toString().padStart(2, '0')}"
                        val badgeLabel = if (hud.isSurvival) {
                            "Волна ${hud.survivalWave} • ${hud.enemiesLeft} • ↻ $resetText"
                        } else {
                            "${hud.mapName} • ${hud.explorationPct}% • ↻ $resetText"
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (secLeft <= 30) AmberGold else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (hud.showBossBar) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = VoidBg.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().border(1.5.dp, if (hud.bossGolden) AmberGold else EpicViolet, RoundedCornerShape(8.dp)).testTag("boss_health_card")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("БОСС: ${hud.bossName}", style = MaterialTheme.typography.labelLarge, color = if (hud.bossGolden) AmberGold else EpicViolet)
                                Spacer(modifier = Modifier.weight(1f))
                                Text("Ф.${hud.bossPhase} • ${hud.bossHp}/${hud.bossMaxHp}", style = MaterialTheme.typography.bodyMedium, color = AmberGold)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { animatedBossProgress },
                                color = if (hud.bossGolden) AmberGold else DangerCrimson,
                                trackColor = SlateSurface,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Event / Buff / Combo Status Pills
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = if (isLandscape) 56.dp else 118.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hud.eventBannerVisible || hud.activeEvent != ArenaEventKind.NONE) {
                val evColor = Color(if (hud.activeEvent != ArenaEventKind.NONE) hud.activeEvent.accentHex else 0xFFFFB800L)
                Surface(
                    color = VoidBg.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.5.dp, evColor, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = hud.eventBannerText.ifBlank { hud.activeEvent.title },
                        style = MaterialTheme.typography.labelLarge,
                        color = evColor,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (hud.comboCount >= 2) {
                    Surface(
                        color = VoidBg.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.5.dp, AmberGold, RoundedCornerShape(8.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "COMBO ×${hud.comboCount}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hud.comboCount >= 4) DangerCrimson else AmberGold,
                                fontSize = 11.sp
                            )
                            LinearProgressIndicator(
                                progress = { hud.comboTimerFrac },
                                color = if (hud.comboCount >= 4) DangerCrimson else AmberGold,
                                trackColor = SlateSurface,
                                modifier = Modifier.width(68.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
                if (hud.turboSec > 0) {
                    Surface(
                        color = Color(0xFFF97316).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.border(1.dp, Color(0xFFF97316), RoundedCornerShape(6.dp))
                    ) {
                        Text(
                            text = "ТУРБО ${hud.turboSec}с",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFF97316),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (hud.magnetSec > 0) {
                    Surface(
                        color = EpicViolet.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.border(1.dp, EpicViolet, RoundedCornerShape(6.dp))
                    ) {
                        Text(
                            text = "МАГНИТ ${hud.magnetSec}с",
                            style = MaterialTheme.typography.labelLarge,
                            color = EpicViolet,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Chat & Ping Floating Drawer
        if (showChat) {
            ChatAndPingPanel(
                events = recentEvents,
                onSendChat = onSendChat,
                onSendPing = onSendPing,
                onClose = { showChat = false },
                modifier = Modifier
                    .align(if (isLandscape) Alignment.TopCenter else Alignment.Center)
                    .padding(top = if (isLandscape) 64.dp else 0.dp, start = 16.dp, end = 16.dp)
                    .width(if (isLandscape) 380.dp else 320.dp)
            )
        }

        // Death / Respawn Overlay
        if (!hud.alive) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(SlateSurface).border(2.dp, DangerCrimson, RoundedCornerShape(14.dp)).padding(24.dp)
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

        // --- BOTTOM CONTROLS (Twin-Stick Aim & Move + Ergonomic Ult Arc!) ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = if (isLandscape) 20.dp else 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(
                    onMove = { x, y -> joyX = x; joyY = y },
                    modifier = Modifier.size(if (isLandscape) 128.dp else 132.dp).testTag("virtual_joystick")
                )

                // Right Twin-Stick + Action Cluster
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 8.dp)) {
                    // Weapon + Cooldown bar pill
                    Surface(
                        color = VoidBg.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (hud.reloading) "Перезарядка..." else "${weapon.name}  ${hud.ammoInMag}/${hud.maxAmmo}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hud.reloading) AmberGold else ElectricCyan,
                                fontSize = if (isLandscape) 11.sp else 12.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            LinearProgressIndicator(
                                progress = { hud.fireReadyFraction },
                                color = if (hud.reloading) AmberGold else ElectricCyan,
                                trackColor = SlateSurface,
                                modifier = Modifier.size(width = 136.dp, height = 3.dp).clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                        // Left secondary buttons stack with Dash Roll & Frag Grenade
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val dodgeReady = hud.dodgeCooldownSec <= 0f
                                CircleActionButton(
                                    icon = Icons.Default.Bolt,
                                    label = if (dodgeReady) "РЫВОК" else "${hud.dodgeCooldownSec.toInt() + 1}с",
                                    accent = if (dodgeReady) ElectricCyan else SlateBorder,
                                    highlighted = dodgeReady,
                                    sizeDp = 48,
                                    modifier = Modifier.testTag("dodge_button")
                                ) {
                                    if (engine.triggerDodge(joyX, joyY)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                val grenReady = hud.grenadeCooldownSec <= 0f
                                CircleActionButton(
                                    icon = Icons.Default.Whatshot,
                                    label = if (grenReady) "ГРН" else "${hud.grenadeCooldownSec.toInt() + 1}с",
                                    accent = if (grenReady) Color(0xFFF97316) else SlateBorder,
                                    highlighted = grenReady,
                                    sizeDp = 48,
                                    modifier = Modifier.testTag("grenade_button")
                                ) {
                                    if (engine.triggerGrenade(profile)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircleActionButton(Icons.Default.MedicalServices, "$medkitCount", EmeraldHp, sizeDp = 48) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUseMedkit()
                                }
                                val nearChest = hud.nearChest
                                CircleActionButton(Icons.Default.TouchApp, if (nearChest) "ОТКР" else "ЛУТ", if (nearChest) AmberGold else SlateBorder, nearChest, sizeDp = 50) {
                                    if (engine.interactWithNearbyChest() != null) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircleActionButton(Icons.Default.Refresh, "R", ElectricCyan, sizeDp = 52) {
                                    engine.startReload(profile)
                                }
                                UltActionButton(
                                    heroClass = heroClass,
                                    readyFraction = hud.ultReadyFraction,
                                    cooldownLeftSec = hud.ultCooldownSec,
                                    sizeDp = 54
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTriggerUlt()
                                }
                            }
                        }

                        // Twin-Stick Aim & Shoot pad
                        AimFireStick(
                            onAimAndFire = { ax, ay, isF ->
                                aimX = ax
                                aimY = ay
                                if (isF && !firing) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                firing = isF
                            },
                            modifier = Modifier.size(if (isLandscape) 104.dp else 94.dp)
                        )
                    }
                }
            }

            // Bottom Hub Navigation bar only in PORTRAIT (in landscape it lives cleanly on the left side dock!)
            if (!isLandscape) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = SlateSurface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        HubBarItem(Icons.Default.Map, "Карты", ElectricCyan) { onNavigate(AppScreen.MAPS) }
                        HubBarItem(Icons.Default.Backpack, "Сумка", AmberGold) { onNavigate(AppScreen.INVENTORY) }
                        HubBarItem(Icons.Default.Storefront, "Магазин", EmeraldHp) { onNavigate(AppScreen.SHOP) }
                        HubBarItem(Icons.Default.GpsFixed, "ПвП", DangerCrimson) { onNavigate(AppScreen.PVP) }
                        HubBarItem(Icons.Default.EmojiEvents, if (giftCount > 0) "Топ+$giftCount" else "Топ", AmberGold) { onNavigate(AppScreen.EXTRAS) }
                        HubBarItem(Icons.Default.Face, "Герой", Color.White) { onNavigate(AppScreen.CREATOR) }
                        if (isAdmin) {
                            HubBarItem(Icons.Default.AdminPanelSettings, "Админ", EpicViolet) { onNavigate(AppScreen.ADMIN) }
                        }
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
        modifier = modifier.pointerInput(Unit) {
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (highlighted) accent else SlateSurface.copy(alpha = 0.90f))
            .border(2.dp, accent, CircleShape)
            .clickable { onClick() },
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (highlighted) VoidBg else accent, modifier = Modifier.size(20.dp))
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
        Icon(icon, contentDescription = desc, tint = ElectricCyan, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun HubBarItem(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 3.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontSize = 9.sp, maxLines = 1)
    }
}
