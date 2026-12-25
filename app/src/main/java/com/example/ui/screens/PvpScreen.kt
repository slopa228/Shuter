package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameCatalog
import com.example.data.model.PlayerProfile
import com.example.data.model.PvpRoom
import com.example.game.PvpEngine
import com.example.ui.components.drawMapWorldLayer
import com.example.ui.components.drawTopDownPlayer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateRaised
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidBg
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun PvpScreen(
    engine: PvpEngine,
    profile: PlayerProfile,
    activeRoomCode: String?,
    activeRoom: PvpRoom?,
    isBotMode: Boolean,
    isOffline: Boolean,
    waitingRooms: List<PvpRoom>,
    onBackToGame: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onStartBot: () -> Unit,
    onSyncTick: (shooting: Boolean) -> Unit,
    onRematch: () -> Unit,
    onLeaveMatch: () -> Unit
) {
    BackHandler {
        if (activeRoomCode != null) onLeaveMatch() else onBackToGame()
    }

    if (activeRoomCode == null) {
        PvpLobbyView(
            profile = profile,
            isOffline = isOffline,
            waitingRooms = waitingRooms,
            onBack = onBackToGame,
            onCreateRoom = onCreateRoom,
            onJoinRoom = onJoinRoom,
            onStartBot = onStartBot
        )
    } else {
        PvpArenaView(
            engine = engine,
            profile = profile,
            roomCode = activeRoomCode,
            activeRoom = activeRoom,
            isBotMode = isBotMode,
            onSyncTick = onSyncTick,
            onRematch = onRematch,
            onLeave = onLeaveMatch
        )
    }
}

@Composable
private fun PvpLobbyView(
    profile: PlayerProfile,
    isOffline: Boolean,
    waitingRooms: List<PvpRoom>,
    onBack: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onStartBot: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    val weapon = GameCatalog.weaponById(profile.equippedWeaponId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("ПвП • ДУЭЛЬ С ДРУГОМ", style = MaterialTheme.typography.titleLarge, color = AmberGold)
                Text("Только ручной прицел и лазер • без автоприцела", style = MaterialTheme.typography.bodyMedium, color = SlateBorder, fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mode banner
            item {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, DangerCrimson.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(DangerCrimson.copy(alpha = 0.2f))
                                .border(1.5.dp, DangerCrimson, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = null, tint = DangerCrimson, modifier = Modifier.size(28.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("РЕЖИМ С ПРИЦЕЛОМ (ДО 5 ФРАГОВ)", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            Text("Оружие: ${weapon.name} • Наводите перекрестие правым стиком и стреляйте точно по лазеру.", style = MaterialTheme.typography.bodyMedium, color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Practice vs Bot (works offline and online!)
            item {
                Button(
                    onClick = onStartBot,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pvp_bot_button")
                ) {
                    Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ТРЕНИРОВКА С БОТОМ (+50🪙)", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Friend Room Create & Join
            item {
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, SlateBorder, RoundedCornerShape(4.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ДУЭЛЬ 1 НА 1 С ДРУГОМ", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        if (isOffline) {
                            Text(
                                "Для онлайн-дуэли с другом войдите через Google в меню выхода из офлайна.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmberGold,
                                fontSize = 12.sp
                            )
                        } else {
                            Button(
                                onClick = onCreateRoom,
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pvp_create_room_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("СОЗДАТЬ КОМНАТУ (+200🪙 ЗА ПОБЕДУ)", style = MaterialTheme.typography.labelLarge)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = codeInput,
                                    onValueChange = { codeInput = it.filter { ch -> ch.isLetterOrDigit() }.take(8) },
                                    placeholder = { Text("Код комнаты (напр. 4821)", fontSize = 12.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AmberGold,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { if (codeInput.isNotBlank()) onJoinRoom(codeInput) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.height(52.dp).testTag("pvp_join_room_button")
                                ) {
                                    Text("ВОЙТИ", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Open waiting rooms from friends
            if (!isOffline) {
                item {
                    Text("ОТКРЫТЫЕ КОМНАТЫ (${waitingRooms.size})", style = MaterialTheme.typography.labelLarge, color = SlateBorder)
                }
                if (waitingRooms.isEmpty()) {
                    item {
                        Surface(
                            color = SlateSurface.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Пока нет открытых дуэлей. Создайте комнату и скажите другу 4-значный код!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateBorder,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(waitingRooms, key = { it.roomCode }) { room ->
                        Surface(
                            color = SlateRaised,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .clickable { onJoinRoom(room.roomCode) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${room.hostNick} ждёт соперника", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    Text("Код комнаты: ${room.roomCode}", style = MaterialTheme.typography.bodyMedium, color = AmberGold, fontSize = 12.sp)
                                }
                                Text("В БОЙ →", style = MaterialTheme.typography.labelLarge, color = EmeraldHp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PvpArenaView(
    engine: PvpEngine,
    profile: PlayerProfile,
    roomCode: String,
    activeRoom: PvpRoom?,
    isBotMode: Boolean,
    onSyncTick: (shooting: Boolean) -> Unit,
    onRematch: () -> Unit,
    onLeave: () -> Unit
) {
    var moveX by remember { mutableFloatStateOf(0f) }
    var moveY by remember { mutableFloatStateOf(0f) }
    var aimX by remember { mutableFloatStateOf(0f) }
    var aimY by remember { mutableFloatStateOf(0f) }
    var aimActive by remember { mutableStateOf(false) }
    var firing by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val enemyNamePaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 16f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val pvpFloatPaint = remember {
        android.graphics.Paint().apply {
            textSize = 22f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    val waitingForFriend = !isBotMode && (activeRoom == null || activeRoom.status == "WAITING")
    val weapon = GameCatalog.weaponById(profile.equippedWeaponId)

    LaunchedEffect(engine, waitingForFriend, profile.equippedWeaponId) {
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
                if (!waitingForFriend) {
                    engine.step(dt, moveX, moveY, aimActive, aimX, aimY, firing, profile)
                    syncAccum += dt
                    if (syncAccum >= 0.12f) {
                        syncAccum = 0f
                        onSyncTick(firing)
                    }
                }
                frameTick++
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        val isLandscape = maxWidth > maxHeight
        val zoom = if (isLandscape) 1.05f else 0.92f

        // --- ARENA WORLD CANVAS WITH PRECISION CROSSHAIR & LASER SIGHT ---
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = frameTick
            val pulse = (sin(tick * 0.09f) + 1f) * 0.5f
            val shakeX = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f
            val shakeY = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 2f else 0f

            val camX = engine.playerX + shakeX
            val camY = engine.playerY + shakeY
            val halfW = (size.width / 2f) / zoom
            val halfH = (size.height / 2f) / zoom

            withTransform({
                translate(left = size.width / 2f, top = size.height / 2f)
                scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
                translate(left = -camX, top = -camY)
            }) {
                drawMapWorldLayer(
                    map = engine.arenaMap,
                    minX = (camX - halfW - 60f).coerceAtLeast(0f),
                    maxX = (camX + halfW + 60f).coerceAtMost(engine.arenaWidth),
                    minY = (camY - halfH - 60f).coerceAtLeast(0f),
                    maxY = (camY + halfH + 60f).coerceAtMost(engine.arenaHeight),
                    zoom = zoom,
                    pulse = pulse,
                    timeSec = engine.worldTimeSec
                )

                // Darken outside rectangular 1400x1000 duel courtyard
                drawRect(Color(0xFF0A0D0A), Offset(0f, engine.arenaHeight), Size(engine.arenaWidth + 600f, 900f))
                drawRect(Color(0xFF0A0D0A), Offset(engine.arenaWidth, 0f), Size(900f, engine.arenaHeight + 900f))

                // Laser sight & precision tactical crosshair reticle (PvP exclusive!)
                if (engine.alive && !waitingForFriend) {
                    val (chX, chY) = engine.computeCrosshairPoint(maxRange = 390f)
                    val gunStartX = engine.playerX + cos(engine.aimAngle) * 18f
                    val gunStartY = engine.playerY + sin(engine.aimAngle) * 18f
                    val sightColor = when {
                        firing -> DangerCrimson
                        engine.autoAimEnabled -> DangerCrimson
                        engine.wallbangEnabled -> ElectricCyan
                        else -> AmberGold
                    }
                    drawLine(
                        color = sightColor.copy(alpha = 0.55f),
                        start = Offset(gunStartX, gunStartY),
                        end = Offset(chX, chY),
                        strokeWidth = 2.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                    // Crosshair outer ring + ticks + dot
                    val r = 18f + if (firing) 4f else 0f
                    drawCircle(sightColor.copy(alpha = 0.9f), r, Offset(chX, chY), style = Stroke(2.4f))
                    drawLine(sightColor, Offset(chX - r - 8f, chY), Offset(chX - r + 5f, chY), 2.5f)
                    drawLine(sightColor, Offset(chX + r - 5f, chY), Offset(chX + r + 8f, chY), 2.5f)
                    drawLine(sightColor, Offset(chX, chY - r - 8f), Offset(chX, chY - r + 5f), 2.5f)
                    drawLine(sightColor, Offset(chX, chY + r - 5f), Offset(chX, chY + r + 8f), 2.5f)
                    drawCircle(Color.White, 2.8f, Offset(chX, chY))

                    // Crisp Hit Marker X on crosshair when shot lands!
                    if (engine.hitMarkerTimer > 0f) {
                        val hmCol = if (engine.killMarker) DangerCrimson else AmberGold
                        val m = 11f
                        drawLine(hmCol, Offset(chX - m, chY - m), Offset(chX - 4f, chY - 4f), 3.4f)
                        drawLine(hmCol, Offset(chX + m, chY - m), Offset(chX + 4f, chY - 4f), 3.4f)
                        drawLine(hmCol, Offset(chX - m, chY + m), Offset(chX - 4f, chY + 4f), 3.4f)
                        drawLine(hmCol, Offset(chX + m, chY + m), Offset(chX + 4f, chY + 4f), 3.4f)
                    }
                }

                // Opponent player
                val opp = engine.opponent
                if (opp.alive && !waitingForFriend) {
                    drawTopDownPlayer(
                        x = opp.x,
                        y = opp.y,
                        aimAngle = opp.aimAngle,
                        walkCycle = opp.walkCycle,
                        isMoving = opp.isMoving,
                        skinHex = opp.skinColor,
                        hairStyle = opp.hairStyle,
                        hairHex = opp.hairColor,
                        outfitHex = opp.outfitColor,
                        weaponId = opp.weaponId,
                        hitFlash = opp.hitFlash,
                        muzzleFlash = opp.muzzleFlash,
                        isLocal = false
                    )
                    // Enemy HP bar + name
                    val bw = 46f
                    val hpFrac = (opp.hp.toFloat() / opp.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    drawRect(Color(0xFF0A0A0A), Offset(opp.x - bw / 2f - 1f, opp.y - 34f), Size(bw + 2f, 7f))
                    drawRect(DangerCrimson, Offset(opp.x - bw / 2f, opp.y - 33f), Size(bw * hpFrac, 5f))
                    drawContext.canvas.nativeCanvas.drawText(opp.nickname, opp.x, opp.y - 40f, enemyNamePaint)
                }

                // Local player
                if (engine.alive) {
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
                engine.particles.forEach { pt ->
                    drawRect(Color(pt.color).copy(alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)), Offset(pt.x, pt.y), Size(pt.size, pt.size))
                }

                // Floating damage numbers (reuses hoisted pvpFloatPaint)
                engine.floatingTexts.forEach { ft ->
                    pvpFloatPaint.color = ft.color.toInt()
                    pvpFloatPaint.alpha = (ft.life * 255f).toInt().coerceIn(0, 255)
                    drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, pvpFloatPaint)
                }
            }

            // Fast zero-allocation edge vignette
            val edgeCol = Color(0xFF050705).copy(alpha = 0.40f)
            val edgeT = size.height * 0.13f
            val edgeS = size.width * 0.11f
            drawRect(edgeCol, Offset.Zero, Size(size.width, edgeT))
            drawRect(edgeCol, Offset(0f, size.height - edgeT), Size(size.width, edgeT))
            drawRect(edgeCol.copy(alpha = 0.28f), Offset.Zero, Size(edgeS, size.height))
            drawRect(edgeCol.copy(alpha = 0.28f), Offset(size.width - edgeS, 0f), Size(edgeS, size.height))
        }

        // --- TOP SCOREBOARD & BACK ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onLeave,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(SlateSurface.copy(alpha = 0.9f))
                    .border(1.5.dp, SlateBorder, RoundedCornerShape(4.dp))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Выйти из ПвП", tint = Color.White)
            }

            Surface(
                color = SlateSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(2.dp, AmberGold, RoundedCornerShape(4.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ВЫ  ${engine.localScore} : ${engine.opponentScore}  ${engine.opponent.nickname.take(10)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberGold,
                        fontSize = 14.sp
                    )
                    val ownerFlags = buildString {
                        if (engine.autoAimEnabled) append(" • АИМ")
                        if (engine.wallbangEnabled) append(" • СТЕНЫ")
                        if (engine.noclipEnabled) append(" • НОКЛИП")
                        if (engine.superSpeedEnabled) append(" • ×2")
                        if (engine.rapidFireEnabled) append(" • ∞")
                        if (engine.oneShotEnabled) append(" • ВАНШОТ")
                        if (engine.godModeEnabled) append(" • ЩИТ")
                    }
                    Text(
                        text = (if (isBotMode) "ПвП с прицелом • Бот (до ${engine.targetScore})" else "Комната $roomCode • до ${engine.targetScore}") + ownerFlags,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ownerFlags.isNotEmpty()) ElectricCyan else SlateBorder,
                        fontSize = 10.sp
                    )
                }
            }

            Surface(
                color = SlateSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .width(98.dp)
                    .border(1.5.dp, SlateBorder, RoundedCornerShape(4.dp))
            ) {
                Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("HP ${engine.hp}", color = EmeraldHp, fontSize = 10.sp, style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(
                        progress = { (engine.hp.toFloat() / engine.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        color = EmeraldHp,
                        trackColor = VoidBg,
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )
                    LinearProgressIndicator(
                        progress = { if (engine.maxArmor > 0) (engine.armor.toFloat() / engine.maxArmor).coerceIn(0f, 1f) else 0f },
                        color = ElectricCyan,
                        trackColor = VoidBg,
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }
            }
        }

        // --- WAITING FOR FRIEND OVERLAY ---
        if (waitingForFriend) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SlateSurface)
                        .border(2.dp, AmberGold, RoundedCornerShape(4.dp))
                        .padding(24.dp)
                ) {
                    CircularProgressIndicator(color = AmberGold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("ЖДЁМ ДРУГА...", style = MaterialTheme.typography.titleLarge, color = AmberGold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Скажите другу код:", style = MaterialTheme.typography.bodyMedium, color = Color.LightGray)
                    Text(roomCode, style = MaterialTheme.typography.headlineLarge, color = Color.White, fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(onClick = onLeave) {
                        Text("ОТМЕНИТЬ", color = DangerCrimson)
                    }
                }
            }
        }

        // --- MATCH FINISHED OVERLAY ---
        if (engine.matchFinished) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SlateSurface)
                        .border(2.dp, if (engine.localWon) AmberGold else DangerCrimson, RoundedCornerShape(4.dp))
                        .padding(24.dp)
                ) {
                    Text(
                        if (engine.localWon) "ПОБЕДА!" else "ПОРАЖЕНИЕ",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (engine.localWon) AmberGold else DangerCrimson
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Счёт: ${engine.localScore} : ${engine.opponentScore}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRematch,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("ЕЩЁ РАЗ", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onLeave,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("В ЛОББИ", color = Color.White)
                        }
                    }
                }
            }
        }

        // --- BOTTOM TWIN-STICK PRECISION CROSSHAIR CONTROLS ---
        if (!waitingForFriend && !engine.matchFinished) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Left Move Stick
                PvpMoveStick(
                    onMove = { x, y -> moveX = x; moveY = y },
                    modifier = Modifier.size(124.dp)
                )

                // Right Crosshair Aim & Fire Cluster
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = VoidBg.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                    ) {
                        Text(
                            text = when {
                                engine.rapidFireEnabled -> "${weapon.name}  ∞"
                                engine.reloadTimer > 0f -> "Перезарядка..."
                                else -> "${weapon.name}  ${engine.ammoInMag}/${engine.maxAmmo}"
                            },
                            color = if (engine.rapidFireEnabled) ElectricCyan else if (engine.reloadTimer > 0f) AmberGold else Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SlateSurface.copy(alpha = 0.9f))
                                    .border(2.dp, EmeraldHp, CircleShape)
                                    .clickable { engine.useMedkit() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MedicalServices, contentDescription = "Хил", tint = EmeraldHp, modifier = Modifier.size(20.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SlateSurface.copy(alpha = 0.9f))
                                    .border(2.dp, ElectricCyan, CircleShape)
                                    .clickable { engine.startReload(profile) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Перезарядка", tint = ElectricCyan, modifier = Modifier.size(20.dp))
                            }
                        }

                        PvpCrosshairPad(
                            onAim = { ax, ay, active, shoot ->
                                aimX = ax
                                aimY = ay
                                aimActive = active
                                firing = shoot
                            },
                            modifier = Modifier.size(120.dp).testTag("pvp_crosshair_pad")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PvpMoveStick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier.pointerInput(Unit) {
            val maxR = size.width * 0.36f
            val center = Offset(size.width / 2f, size.height / 2f)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var cur = down.position - center
                val d0 = hypot(cur.x, cur.y)
                if (d0 > maxR) cur = Offset(cur.x / d0 * maxR, cur.y / d0 * maxR)
                knob = cur
                onMove(cur.x / maxR, cur.y / maxR)
                while (true) {
                    val ev = awaitPointerEvent()
                    val p = ev.changes.firstOrNull { it.id == down.id }
                    if (p == null || !p.pressed) break
                    var delta = p.position - center
                    val d = hypot(delta.x, delta.y)
                    if (d > maxR) delta = Offset(delta.x / d * maxR, delta.y / d * maxR)
                    knob = delta
                    onMove(delta.x / maxR, delta.y / maxR)
                }
                knob = Offset.Zero
                onMove(0f, 0f)
            }
        }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.width * 0.44f
            drawCircle(VoidBg.copy(alpha = 0.55f), r, c)
            drawCircle(SlateBorder, r, c, style = Stroke(3.dp.toPx()))
            drawCircle(ElectricCyan.copy(alpha = 0.85f), r * 0.42f, c + knob)
        }
    }
}

/**
 * Precision crosshair control pad exclusive to PvP mode:
 * Drag to move the laser sight + reticle accurately in 360° and fire along the crosshair.
 */
@Composable
private fun PvpCrosshairPad(
    onAim: (ax: Float, ay: Float, active: Boolean, firing: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.pointerInput(Unit) {
            val maxR = size.width * 0.36f
            val center = Offset(size.width / 2f, size.height / 2f)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                active = true
                var cur = down.position - center
                val d0 = hypot(cur.x, cur.y)
                if (d0 > maxR) cur = Offset(cur.x / d0 * maxR, cur.y / d0 * maxR)
                knob = cur
                onAim(cur.x / maxR, cur.y / maxR, true, true)
                while (true) {
                    val ev = awaitPointerEvent()
                    val p = ev.changes.firstOrNull { it.id == down.id }
                    if (p == null || !p.pressed) break
                    var delta = p.position - center
                    val d = hypot(delta.x, delta.y)
                    if (d > maxR) delta = Offset(delta.x / d * maxR, delta.y / d * maxR)
                    knob = delta
                    onAim(delta.x / maxR, delta.y / maxR, true, true)
                }
                active = false
                knob = Offset.Zero
                onAim(0f, 0f, false, false)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.width * 0.45f
            val col = if (active) DangerCrimson else AmberGold
            drawCircle(VoidBg.copy(alpha = 0.62f), r, c)
            drawCircle(col, r, c, style = Stroke(3.dp.toPx()))
            // Crosshair lines inside the aim pad
            drawLine(col.copy(alpha = 0.45f), Offset(c.x - r + 6f, c.y), Offset(c.x + r - 6f, c.y), 1.6f)
            drawLine(col.copy(alpha = 0.45f), Offset(c.x, c.y - r + 6f), Offset(c.x, c.y + r - 6f), 1.6f)
            drawCircle(col.copy(alpha = 0.92f), r * 0.42f, c + knob)
            drawCircle(Color.White, 4.dp.toPx(), c + knob)
        }
        Icon(Icons.Default.GpsFixed, contentDescription = "Прицел и огонь", tint = VoidBg, modifier = Modifier.size(26.dp))
    }
}
