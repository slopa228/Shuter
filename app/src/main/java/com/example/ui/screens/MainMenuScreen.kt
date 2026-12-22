package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LocalExtrasState
import com.example.data.model.ExtraCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.PlayerProfile
import com.example.ui.AppScreen
import com.example.ui.components.PixelArmorIcon
import com.example.ui.components.PixelCharacterPreview
import com.example.ui.components.PixelWeaponIcon
import com.example.ui.components.WorldTextures
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateRaised
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBg
import kotlin.math.ceil

@Composable
fun MainMenuScreen(
    profile: PlayerProfile,
    extras: LocalExtrasState,
    selectedMapId: String,
    onlineCount: Int,
    giftCount: Int,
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        // Textured retro battlefield backdrop with atmospheric vignette
        MenuBackdropCanvas(modifier = Modifier.fillMaxSize())

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 680.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // --- TOP BAR: Brand & Wallet / Account status ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "PIXELSTRIKE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AmberGold,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = if (isOffline) "Офлайн-режим" else "В сети • Онлайн: $onlineCount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isOffline) TextSecondary else ElectricCyan
                        )
                    }
                    Surface(
                        color = SlateSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(1.5.dp, AmberGold.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Ур.${profile.level}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                            Text(
                                text = "${ExtraCatalog.formatCoins(profile.coins)} 🪙",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // --- MAIN CONTENT (Adaptive Portrait / Landscape) ---
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroShowcaseCard(
                            profile = profile,
                            extras = extras,
                            mapName = activeMap.name,
                            weaponId = weapon.id,
                            weaponName = weapon.name,
                            armorHex = armor?.colorHex,
                            armorName = armor?.name ?: "Без брони",
                            compact = false,
                            modifier = Modifier.weight(0.95f)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1.15f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PrimaryActionButtons(
                                mapName = activeMap.name,
                                onPlay = onPlay,
                                onPvp = { onNavigate(AppScreen.PVP) }
                            )
                            MenuTileGrid(
                                giftCount = giftCount,
                                isAdmin = isAdmin,
                                onNavigate = onNavigate
                            )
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
                        HeroShowcaseCard(
                            profile = profile,
                            extras = extras,
                            mapName = activeMap.name,
                            weaponId = weapon.id,
                            weaponName = weapon.name,
                            armorHex = armor?.colorHex,
                            armorName = armor?.name ?: "Без брони",
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PrimaryActionButtons(
                            mapName = activeMap.name,
                            onPlay = onPlay,
                            onPvp = { onNavigate(AppScreen.PVP) }
                        )
                        MenuTileGrid(
                            giftCount = giftCount,
                            isAdmin = isAdmin,
                            onNavigate = onNavigate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // --- BOTTOM ACCOUNT BAR ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = profile.nickname.ifBlank { "Боец" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isOffline) {
                        OutlinedButton(
                            onClick = onExitOffline,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("menu_sign_in_button")
                        ) {
                            Text("ВОЙТИ В GOOGLE", color = ElectricCyan, style = MaterialTheme.typography.labelLarge)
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
                            Text("ВЫЙТИ", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuBackdropCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tex = WorldTextures.grassGround
        val tile = 128
        val cols = ceil(size.width / tile).toInt() + 1
        val rows = ceil(size.height / tile).toInt() + 1
        for (ry in 0 until rows) {
            for (rx in 0 until cols) {
                drawImage(
                    image = tex,
                    dstOffset = IntOffset(rx * tile, ry * tile),
                    dstSize = IntSize(tile, tile),
                    filterQuality = FilterQuality.None
                )
            }
        }
        // Dark atmospheric overlay + subtle tactical vignette
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    VoidBg.copy(alpha = 0.80f),
                    VoidBg.copy(alpha = 0.58f),
                    VoidBg.copy(alpha = 0.90f)
                )
            )
        )
        // Subtle horizon accent stripe
        drawRect(
            color = AmberGold.copy(alpha = 0.14f),
            topLeft = Offset(0f, size.height * 0.24f),
            size = Size(size.width, 2f)
        )
    }
}

@Composable
private fun HeroShowcaseCard(
    profile: PlayerProfile,
    extras: LocalExtrasState,
    mapName: String,
    weaponId: String,
    weaponName: String,
    armorHex: String?,
    armorName: String,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.border(1.5.dp, SlateBorder, RoundedCornerShape(8.dp))
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = SlateRaised,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                ) {
                    Text(
                        text = mapName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Live pixel hero preview on textured podium
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 148.dp else 184.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(AmberGold.copy(alpha = 0.18f), VoidBg.copy(alpha = 0.95f))
                        )
                    )
                    .border(1.dp, SlateBorder.copy(alpha = 0.6f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                PixelCharacterPreview(
                    skinHex = profile.skinColor,
                    hairStyle = profile.hairStyle,
                    hairHex = profile.hairColor,
                    outfitHex = profile.outfitColor,
                    weaponId = weaponId,
                    armorHex = armorHex,
                    wingsId = extras.equippedWingsId,
                    auraId = extras.equippedAuraId,
                    modifier = Modifier.size(if (compact) 128.dp else 160.dp)
                )
            }

            // Loadout strip with weapon & armor pixel-art textures
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = VoidBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, SlateBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PixelWeaponIcon(
                            weaponId = weaponId,
                            modifier = Modifier.size(width = 44.dp, height = 24.dp)
                        )
                        Text(
                            text = weaponName,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = VoidBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, SlateBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PixelArmorIcon(
                            colorHex = armorHex ?: "#6B7280",
                            modifier = Modifier.size(width = 28.dp, height = 26.dp)
                        )
                        Text(
                            text = armorName,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryActionButtons(
    mapName: String,
    onPlay: () -> Unit,
    onPvp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onPlay,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .border(2.dp, Color(0xFFFDE68A), RoundedCornerShape(6.dp))
                .testTag("menu_play_button")
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Играть",
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ИГРАТЬ • $mapName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        OutlinedButton(
            onClick = onPvp,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = DangerCrimson.copy(alpha = 0.20f),
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .border(1.5.dp, DangerCrimson, RoundedCornerShape(6.dp))
                .testTag("menu_pvp_button")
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
                color = Color.White
            )
        }
    }
}

@Composable
private fun MenuTileGrid(
    giftCount: Int,
    isAdmin: Boolean,
    onNavigate: (AppScreen) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(
                icon = Icons.Default.Map,
                label = "Карты",
                accent = ElectricCyan,
                testTag = "menu_maps_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.MAPS) }
            )
            MenuTile(
                icon = Icons.Default.Storefront,
                label = "Магазин",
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
                accent = AmberGold,
                testTag = "menu_inventory_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.INVENTORY) }
            )
            MenuTile(
                icon = Icons.Default.Face,
                label = "Герой",
                accent = Color.White,
                testTag = "menu_hero_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.CREATOR) }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(
                icon = Icons.Default.EmojiEvents,
                label = if (giftCount > 0) "Классы • +$giftCount" else "Классы и Топ",
                accent = AmberGold,
                testTag = "menu_extras_tile",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.EXTRAS) }
            )
            if (isAdmin) {
                MenuTile(
                    icon = Icons.Default.AdminPanelSettings,
                    label = "Админ",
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
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = SlateSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
            .height(54.dp)
            .border(1.2.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
