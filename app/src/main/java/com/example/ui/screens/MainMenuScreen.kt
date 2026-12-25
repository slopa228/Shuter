package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.LocalExtrasState
import com.example.data.model.ExtraCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.PlayerProfile
import com.example.ui.AppScreen
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.PixelArmorIcon
import com.example.ui.components.PixelCharacterPreview
import com.example.ui.components.PixelWeaponIcon
import com.example.ui.components.TacticalCornerBrackets
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DangerDark
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateRaised
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBg

@Composable
fun MainMenuScreen(
    profile: PlayerProfile,
    extras: LocalExtrasState,
    selectedMapId: String,
    onlineCount: Int,
    giftCount: Int,
    storySubtitle: String = "Кампания",
    isAdmin: Boolean,
    isOffline: Boolean,
    onPlay: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onExitOffline: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeMap = GameCatalog.mapById(selectedMapId)
    val weapon = GameCatalog.weaponById(profile.equippedWeaponId)
    val armor = GameCatalog.armorById(profile.equippedArmorId)

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val infinite = rememberInfiniteTransition(label = "menu_fx")
    val pulse by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val shimmer by infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "play_shimmer"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        // Fortified pixel-art outpost camp backdrop with live drift & sparks
        AtmosphericBackdrop(
            imageRes = R.drawable.img_menu_backdrop,
            contentDescription = "Штаб отряда PixelStrike",
            scrimColors = listOf(
                VoidBg.copy(alpha = 0.72f),
                VoidBg.copy(alpha = 0.42f),
                VoidBg.copy(alpha = 0.62f),
                VoidBg.copy(alpha = 0.90f)
            ),
            emberCount = 26,
            amberAccentAlpha = 0.14f,
            cyanAccentAlpha = 0.10f,
            modifier = Modifier.fillMaxSize()
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 680.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1020.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // --- TOP TACTICAL BAR ---
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(240)) + slideInVertically(
                        initialOffsetY = { -it / 2 },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                    )
                ) {
                    TopLobbyHeader(
                        profile = profile,
                        onlineCount = onlineCount,
                        isOffline = isOffline,
                        pulse = pulse
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // --- MAIN ADAPTIVE LOBBY ---
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(280, delayMillis = 60)) + slideInVertically(
                                initialOffsetY = { it / 6 },
                                animationSpec = spring(dampingRatio = 0.8f)
                            ),
                            modifier = Modifier.weight(0.95f)
                        ) {
                            HeroSpotlightStage(
                                profile = profile,
                                extras = extras,
                                mapName = activeMap.name,
                                weaponId = weapon.id,
                                weaponName = weapon.name,
                                armorHex = armor?.colorHex,
                                armorName = armor?.name ?: "Без брони",
                                pulse = pulse,
                                compact = false,
                                onEditHero = { onNavigate(AppScreen.CREATOR) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(300, delayMillis = 120)) + slideInVertically(
                                initialOffsetY = { it / 5 },
                                animationSpec = spring(dampingRatio = 0.8f)
                            ),
                            modifier = Modifier.weight(1.15f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PrimaryPlayActions(
                                    mapName = activeMap.name,
                                    shimmer = shimmer,
                                    pulse = pulse,
                                    onPlay = onPlay,
                                    onPvp = { onNavigate(AppScreen.PVP) }
                                )
                                MenuTileGrid(
                                    giftCount = giftCount,
                                    storySubtitle = storySubtitle,
                                    isAdmin = isAdmin,
                                    pulse = pulse,
                                    onNavigate = onNavigate
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(260, delayMillis = 50)) + slideInVertically(
                                initialOffsetY = { it / 6 },
                                animationSpec = spring(dampingRatio = 0.82f)
                            )
                        ) {
                            HeroSpotlightStage(
                                profile = profile,
                                extras = extras,
                                mapName = activeMap.name,
                                weaponId = weapon.id,
                                weaponName = weapon.name,
                                armorHex = armor?.colorHex,
                                armorName = armor?.name ?: "Без брони",
                                pulse = pulse,
                                compact = true,
                                onEditHero = { onNavigate(AppScreen.CREATOR) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(280, delayMillis = 110)) + slideInVertically(
                                initialOffsetY = { it / 5 },
                                animationSpec = spring(dampingRatio = 0.82f)
                            )
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrimaryPlayActions(
                                    mapName = activeMap.name,
                                    shimmer = shimmer,
                                    pulse = pulse,
                                    onPlay = onPlay,
                                    onPvp = { onNavigate(AppScreen.PVP) }
                                )
                                MenuTileGrid(
                                    giftCount = giftCount,
                                    storySubtitle = storySubtitle,
                                    isAdmin = isAdmin,
                                    pulse = pulse,
                                    onNavigate = onNavigate
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // --- BOTTOM ACCOUNT BAR ---
                Surface(
                    color = VoidBg.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SlateBorder.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.nickname.ifBlank { "Боец" },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Убийств: ${profile.totalKills}  •  Боссов: ${profile.bossKills}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isOffline) {
                            OutlinedButton(
                                onClick = onExitOffline,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("menu_sign_in_button")
                            ) {
                                Text(
                                    "ВОЙТИ В GOOGLE",
                                    color = ElectricCyan,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("menu_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Выйти",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "ВЫЙТИ",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopLobbyHeader(
    profile: PlayerProfile,
    onlineCount: Int,
    isOffline: Boolean,
    pulse: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box {
                Text(
                    text = "PIXELSTRIKE",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 23.sp),
                    color = VoidBg.copy(alpha = 0.9f),
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.offset(x = 2.dp, y = 2.dp)
                )
                Text(
                    text = "PIXELSTRIKE",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 23.sp),
                    color = AmberGold,
                    letterSpacing = 1.6.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isOffline) TextSecondary else EmeraldHp.copy(alpha = pulse)
                        )
                )
                Text(
                    text = if (isOffline) "Офлайн-режим" else "В сети • Онлайн: $onlineCount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isOffline) TextSecondary else ElectricCyan,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Surface(
            color = SlateSurface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(
                    listOf(ElectricCyan.copy(alpha = 0.7f), AmberGold.copy(alpha = 0.9f))
                ),
                shape = RoundedCornerShape(8.dp)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = ElectricCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "Ур.${profile.level}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "${ExtraCatalog.formatCoins(profile.coins)} 🪙",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGold
                )
            }
        }
    }
}

@Composable
private fun HeroSpotlightStage(
    profile: PlayerProfile,
    extras: LocalExtrasState,
    mapName: String,
    weaponId: String,
    weaponName: String,
    armorHex: String?,
    armorName: String,
    pulse: Float,
    compact: Boolean,
    onEditHero: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SlateRaised.copy(alpha = 0.88f),
                        VoidBg.copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.5.dp, SlateBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        TacticalCornerBrackets(
            color = AmberGold.copy(alpha = 0.75f),
            cornerLengthPx = 22f,
            strokeWidthPx = 3f,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Name + active map chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = profile.nickname.ifBlank { "Боец" },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = ElectricCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.68f), RoundedCornerShape(4.dp))
                ) {
                    Text(
                        text = mapName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Dramatic spotlight podium with overhead beam & glowing floor ring
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 158.dp else 204.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VoidBg.copy(alpha = 0.72f))
                    .border(1.dp, AmberGold.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditHero),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    // Overhead warm spotlight cone
                    val cone = Path().apply {
                        moveTo(cx - size.width * 0.14f, 0f)
                        lineTo(cx + size.width * 0.14f, 0f)
                        lineTo(cx + size.width * 0.42f, size.height)
                        lineTo(cx - size.width * 0.42f, size.height)
                        close()
                    }
                    drawPath(
                        path = cone,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                AmberGold.copy(alpha = 0.20f * pulse),
                                AmberGold.copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    )
                    // Subtle tactical backdrop cross-grid
                    val step = 36f
                    var x = step
                    while (x < size.width) {
                        drawLine(
                            color = ElectricCyan.copy(alpha = 0.05f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    // Glowing holographic floor ring
                    val ringY = size.height * 0.80f
                    val ringW = size.width * 0.46f
                    val ringH = 26f
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(AmberGold.copy(alpha = 0.34f * pulse), Color.Transparent),
                            center = Offset(cx, ringY),
                            radius = ringW * 0.65f
                        ),
                        topLeft = Offset(cx - ringW * 0.65f, ringY - ringH * 1.4f),
                        size = Size(ringW * 1.3f, ringH * 2.8f)
                    )
                    drawOval(
                        color = AmberGold.copy(alpha = 0.72f * pulse),
                        topLeft = Offset(cx - ringW / 2f, ringY - ringH / 2f),
                        size = Size(ringW, ringH),
                        style = Stroke(width = 2.4f)
                    )
                    drawOval(
                        color = ElectricCyan.copy(alpha = 0.42f),
                        topLeft = Offset(cx - ringW * 0.36f, ringY - ringH * 0.34f),
                        size = Size(ringW * 0.72f, ringH * 0.68f),
                        style = Stroke(width = 1.5f)
                    )
                }

                PixelCharacterPreview(
                    skinHex = profile.skinColor,
                    hairStyle = profile.hairStyle,
                    hairHex = profile.hairColor,
                    outfitHex = profile.outfitColor,
                    weaponId = weaponId,
                    armorHex = armorHex,
                    wingsId = extras.equippedWingsId,
                    auraId = extras.equippedAuraId,
                    modifier = Modifier
                        .size(if (compact) 134.dp else 172.dp)
                        .offset(y = (-6).dp)
                )
            }

            // Loadout slots with accent edge & pixel-art icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoadoutSlotPill(
                    label = "ОРУЖИЕ",
                    name = weaponName,
                    accent = AmberGold,
                    modifier = Modifier.weight(1f)
                ) {
                    PixelWeaponIcon(
                        weaponId = weaponId,
                        modifier = Modifier.size(width = 44.dp, height = 24.dp)
                    )
                }
                LoadoutSlotPill(
                    label = "БРОНЯ",
                    name = armorName,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f)
                ) {
                    PixelArmorIcon(
                        colorHex = armorHex ?: "#6B7280",
                        modifier = Modifier.size(width = 28.dp, height = 26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadoutSlotPill(
    label: String,
    name: String,
    accent: Color,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Surface(
        color = VoidBg.copy(alpha = 0.86f),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(6.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            iconContent()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                    color = accent.copy(alpha = 0.8f),
                    maxLines = 1
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrimaryPlayActions(
    mapName: String,
    shimmer: Float,
    pulse: Float,
    onPlay: () -> Unit,
    onPvp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        // Signature beveled glowing Play CTA with animated shimmer sweep
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFF6C453), AmberGold, Color(0xFFB7791F))
                    )
                )
                .border(
                    width = 2.dp,
                    color = Color(0xFFFEF08A).copy(alpha = 0.72f + pulse * 0.28f),
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable(onClick = onPlay)
                .testTag("menu_play_button")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Top specular bevel
                drawRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, 5f)
                )
                // Moving diagonal light sweep
                val sx = size.width * shimmer
                val band = Path().apply {
                    moveTo(sx - 44f, 0f)
                    lineTo(sx + 18f, 0f)
                    lineTo(sx - 18f, size.height)
                    lineTo(sx - 80f, size.height)
                    close()
                }
                drawPath(path = band, color = Color.White.copy(alpha = 0.22f))
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(VoidBg.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Играть",
                            tint = VoidBg,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "В БОЙ!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                            color = VoidBg,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                        Text(
                            text = "Карта: $mapName",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGoldDark,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = VoidBg,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Dramatic Crimson PvP Duel Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(DangerDark.copy(alpha = 0.94f), DangerCrimson.copy(alpha = 0.42f))
                    )
                )
                .border(1.5.dp, DangerCrimson.copy(alpha = 0.88f), RoundedCornerShape(8.dp))
                .clickable(onClick = onPvp)
                .testTag("menu_pvp_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GpsFixed,
                    contentDescription = "ПвП дуэль",
                    tint = DangerCrimson,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ПвП ДУЭЛЬ С ДРУГОМ",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
private fun MenuTileGrid(
    giftCount: Int,
    storySubtitle: String,
    isAdmin: Boolean,
    pulse: Float,
    onNavigate: (AppScreen) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Prominent full-width Story Mode campaign banner tile
        MenuTile(
            icon = Icons.Default.Flag,
            label = "Сюжет",
            subtitle = storySubtitle,
            accent = AmberGold,
            testTag = "menu_story_tile",
            modifier = Modifier.fillMaxWidth(),
            onClick = { onNavigate(AppScreen.STORY) }
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(
                icon = Icons.Default.Map,
                label = "Карты",
                subtitle = "Смена арены",
                accent = ElectricCyan,
                testTag = "menu_maps_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.MAPS) }
            )
            MenuTile(
                icon = Icons.Default.Storefront,
                label = "Магазин",
                subtitle = "Оружие и броня",
                accent = EmeraldHp,
                testTag = "menu_shop_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.SHOP) }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(
                icon = Icons.Default.Backpack,
                label = "Сумка",
                subtitle = "Экипировка",
                accent = AmberGold,
                testTag = "menu_inventory_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.INVENTORY) }
            )
            MenuTile(
                icon = Icons.Default.Face,
                label = "Герой",
                subtitle = "Внешность",
                accent = Color.White,
                testTag = "menu_hero_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.CREATOR) }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(
                icon = Icons.Default.EmojiEvents,
                label = "Классы и Топ",
                subtitle = if (giftCount > 0) "Подарков: $giftCount" else "Рейтинг и кланы",
                accent = AmberGold,
                badgeCount = giftCount,
                pulse = pulse,
                testTag = "menu_extras_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.EXTRAS) }
            )
            if (isAdmin) {
                MenuTile(
                    icon = Icons.Default.AdminPanelSettings,
                    label = "Админ",
                    subtitle = "Панель сервера",
                    accent = EpicViolet,
                    testTag = "menu_admin_tile",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppScreen.ADMIN) }
                )
            }
        }
    }
}

@Composable
private fun MenuTile(
    icon: ImageVector,
    label: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    pulse: Float = 1f,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        SlateRaised.copy(alpha = 0.90f),
                        SlateSurface.copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        // Left neon accent stripe
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .fillMaxSize()
                .background(accent.copy(alpha = 0.9f))
                .align(Alignment.CenterStart)
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeCount > 0) {
                Surface(
                    color = DangerCrimson.copy(alpha = pulse),
                    shape = CircleShape
                ) {
                    Text(
                        text = "+$badgeCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
