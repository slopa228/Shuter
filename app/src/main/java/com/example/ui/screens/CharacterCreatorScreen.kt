package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.PlayerProfile
import com.example.ui.components.PixelCharacterPreview
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateRaised
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBg

import androidx.compose.foundation.layout.BoxWithConstraints
import com.example.data.local.LocalExtrasState

@Composable
fun CharacterCreatorScreen(
    profile: PlayerProfile,
    extras: LocalExtrasState = LocalExtrasState(),
    canGoBack: Boolean,
    onBack: () -> Unit,
    onSave: (nickname: String, skin: String, hairStyle: Int, hairColor: String, outfit: String) -> Unit
) {
    if (canGoBack) {
        BackHandler { onBack() }
    }

    var nickname by remember(profile.nickname) { mutableStateOf(profile.nickname) }
    var skin by remember(profile.skinColor) { mutableStateOf(profile.skinColor) }
    var hairStyle by remember(profile.hairStyle) { mutableIntStateOf(profile.hairStyle) }
    var hairColor by remember(profile.hairColor) { mutableStateOf(profile.hairColor) }
    var outfit by remember(profile.outfitColor) { mutableStateOf(profile.outfitColor) }

    val armorHex = remember(profile.equippedArmorId) { GameCatalog.armorById(profile.equippedArmorId)?.colorHex }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
            .safeDrawingPadding()
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp

        val headerBlock: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (canGoBack) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("creator_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("ПЕРСОНАЖ", style = MaterialTheme.typography.headlineLarge, color = AmberGold)
                    Text("Внешность, крылья и аура", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        val previewCard: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = mod.border(2.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            ) {
                if (isLandscape) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidBg)
                                .border(1.dp, SlateBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            PixelCharacterPreview(
                                skinHex = skin,
                                hairStyle = hairStyle,
                                hairHex = hairColor,
                                outfitHex = outfit,
                                weaponId = profile.equippedWeaponId,
                                armorHex = armorHex,
                                wingsId = extras.equippedWingsId,
                                auraId = extras.equippedAuraId,
                                modifier = Modifier.size(128.dp)
                            )
                        }
                        Text(nickname.ifBlank { "Боец" }, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text("Ур. ${profile.level}  •  ${profile.coins} 🪙", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        Text("HP: ${profile.maxHp}  •  Щит: ${profile.maxArmor}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                val clean = nickname.trim().let { if (it.length < 2) "Боец" else it }
                                onSave(clean, skin, hairStyle, hairColor, outfit)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_character_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("СОХРАНИТЬ", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VoidBg)
                                .border(1.dp, SlateBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            PixelCharacterPreview(
                                skinHex = skin,
                                hairStyle = hairStyle,
                                hairHex = hairColor,
                                outfitHex = outfit,
                                weaponId = profile.equippedWeaponId,
                                armorHex = armorHex,
                                wingsId = extras.equippedWingsId,
                                auraId = extras.equippedAuraId,
                                modifier = Modifier.size(116.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(nickname.ifBlank { "Боец" }, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text("Ур. ${profile.level}  •  ${profile.coins} 🪙", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            Text("HP: ${profile.maxHp}   Броня: ${profile.maxArmor}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                            Text("Защита: ${profile.defenseRating}   Убийств: ${profile.totalKills}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }

        val controlsColumn: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { if (it.length <= 20) nickname = it },
                    label = { Text("Никнейм (2–20 символов)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = SlateBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("nickname_input")
                )
                ColorPickerSection("Цвет кожи", GameCatalog.skinPalette, skin) { skin = it }
                Column {
                    Text("Причёска", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        itemsIndexed(GameCatalog.hairStyleNames) { idx, label ->
                            val selected = idx == hairStyle
                            Surface(
                                color = if (selected) ElectricCyan else SlateRaised,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.5.dp, if (selected) Color.White else SlateBorder, RoundedCornerShape(8.dp))
                                    .clickable { hairStyle = idx }
                                    .testTag("hair_style_$idx")
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) VoidBg else Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
                ColorPickerSection("Цвет волос", GameCatalog.hairPalette, hairColor) { hairColor = it }
                ColorPickerSection("Цвет одежды", GameCatalog.outfitPalette, outfit) { outfit = it }

                if (!isLandscape) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val clean = nickname.trim().let { if (it.length < 2) "Боец" else it }
                            onSave(clean, skin, hairStyle, hairColor, outfit)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                        modifier = Modifier.fillMaxWidth().height(56.dp).testTag("save_character_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (canGoBack) "СОХРАНИТЬ И В БОЙ" else "СОЗДАТЬ И НАЧАТЬ ИГРУ", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (isLandscape) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
                headerBlock()
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    previewCard(Modifier.width(260.dp))
                    controlsColumn(Modifier.weight(1f))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                headerBlock()
                Spacer(modifier = Modifier.height(14.dp))
                previewCard(Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(14.dp))
                controlsColumn(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ColorPickerSection(
    title: String,
    palette: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(palette) { hex ->
            val selected = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(parseHexColor(hex))
                    .border(
                        width = if (selected) 3.dp else 1.5.dp,
                        color = if (selected) Color.White else SlateBorder,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Выбран цвет",
                        tint = if (hex == "#E2E8F0" || hex == "#FDE2C8" || hex == "#EAB308") VoidBg else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
