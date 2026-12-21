package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminAuditLog
import com.example.data.model.PlayerProfile
import com.example.ui.AdminPlayerDetails
import com.example.ui.components.PixelCharacterPreview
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

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    isOwner: Boolean,
    godMode: Boolean,
    pvpAutoAim: Boolean,
    pvpWallbang: Boolean,
    currentUserId: String,
    players: List<PlayerProfile>,
    logs: List<AdminAuditLog>,
    isLoading: Boolean,
    inspected: AdminPlayerDetails?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onInspect: (PlayerProfile) -> Unit,
    onCloseInspector: () -> Unit,
    onAdjustCoins: (PlayerProfile, Long, String) -> Unit,
    onToggleBan: (PlayerProfile) -> Unit,
    onToggleAdminRole: (PlayerProfile, Boolean) -> Unit,
    onToggleGodMode: () -> Unit,
    onTogglePvpAutoAim: () -> Unit,
    onTogglePvpWallbang: () -> Unit,
    onWipeMap: () -> Unit,
    onGiveAdminWeapon: () -> Unit
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Box(
            modifier = Modifier.fillMaxSize().background(VoidBg).safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Default.Block, contentDescription = "Доступ запрещён", tint = DangerCrimson, modifier = Modifier.size(56.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("ДОСТУП ЗАПРЕЩЁН", style = MaterialTheme.typography.headlineLarge, color = DangerCrimson)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Права администратора проверяются на сервере Firestore.", color = TextSecondary)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onBack) { Text("Назад") }
            }
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) }

    val filteredPlayers = remember(players, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) players
        else players.filter {
            it.nickname.lowercase().contains(q) || it.userId.lowercase().contains(q)
        }
    }
    val totalCoins = remember(players) { players.sumOf { it.coins } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
            .safeDrawingPadding()
            .widthIn(max = 720.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White)
            }
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = EpicViolet)
            Spacer(modifier = Modifier.width(6.dp))
            Text("АДМИН-ПАНЕЛЬ", style = MaterialTheme.typography.headlineLarge, color = EpicViolet, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_refresh_button")) {
                Icon(Icons.Default.Refresh, contentDescription = "Обновить", tint = ElectricCyan)
            }
        }

        // Summary metrics
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminStatBox("ИГРОКИ", "${players.size}", ElectricCyan, Modifier.weight(1f))
            AdminStatBox("ВСЕГО МОНЕТ", "$totalCoins 🪙", AmberGold, Modifier.weight(1f))
            AdminStatBox("ОПЕРАЦИЙ", "${logs.size}", EpicViolet, Modifier.weight(1f))
        }

        // Admin Combat Cheats / Superpowers Card
        Surface(
            color = SlateRaised,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .border(1.5.dp, if (godMode) AmberGold else EpicViolet.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("БОЕВЫЕ ПРАВА АДМИНА", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onToggleGodMode,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (godMode) AmberGold else SlateSurface,
                            contentColor = if (godMode) VoidBg else Color.White
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_godmode_button")
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (godMode) "ЩИТ: ВКЛ" else "НЕУЯЗВИМ.", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    Button(
                        onClick = onWipeMap,
                        colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_wipe_map_button")
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("СТЕРЕТЬ КАРТУ", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
                Button(
                    onClick = onGiveAdminWeapon,
                    colors = ButtonDefaults.buttonColors(containerColor = EpicViolet, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_give_weapon_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ВЫДАТЬ «ЖНЕЦ КАРТЫ» (УБИВАЕТ ВСЕХ)", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                if (isOwner) {
                    Text(
                        "ТОЛЬКО ДЛЯ ВЛАДЕЛЬЦА (ПвП)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
                        fontSize = 11.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onTogglePvpAutoAim,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (pvpAutoAim) DangerCrimson else SlateSurface,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_pvp_aim_button")
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pvpAutoAim) "АИМ: ВКЛ" else "ПвП АИМ", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onTogglePvpWallbang,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (pvpWallbang) ElectricCyan else SlateSurface,
                                contentColor = if (pvpWallbang) VoidBg else Color.White
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_pvp_wallbang_button")
                        ) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pvpWallbang) "СТЕНЫ: ПРОБ." else "СКВОЗЬ СТЕНЫ", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        TabRow(selectedTabIndex = activeTab, containerColor = SlateSurface, contentColor = EpicViolet) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Игроки") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Журнал") })
        }

        if (activeTab == 0) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Поиск по никнейму или ID") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("admin_search_input")
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EpicViolet)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredPlayers, key = { it.userId }) { p ->
                        Surface(
                            color = SlateSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (p.banned) DangerCrimson else SlateBorder, RoundedCornerShape(10.dp))
                                .clickable { onInspect(p) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PixelCharacterPreview(
                                    skinHex = p.skinColor,
                                    hairStyle = p.hairStyle,
                                    hairHex = p.hairColor,
                                    outfitHex = p.outfitColor,
                                    weaponId = p.equippedWeaponId,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.nickname +
                                            (if (p.role == "admin") " [АДМИН]" else "") +
                                            (if (p.banned) " [БАН]" else ""),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (p.banned) DangerCrimson else if (p.role == "admin") EpicViolet else Color.White
                                    )
                                    Text("ID: ${p.userId.take(14)}...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text("Ур.${p.level} • Убийств: ${p.totalKills} • Боссы: ${p.bossKills}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                                }
                                Text("${p.coins} 🪙", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs, key = { it.docId }) { log ->
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.targetNickname, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(log.reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Text(
                                text = (if (log.deltaCoins >= 0) "+" else "") + "${log.deltaCoins} 🪙",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (log.deltaCoins >= 0) EmeraldHp else DangerCrimson
                            )
                        }
                    }
                }
            }
        }
    }

    // Account Inspector & Coin Management Dialog
    if (inspected != null) {
        val target = inspected.profile
        var coinAmountText by remember(target.userId) { mutableStateOf("100") }
        var reasonText by remember(target.userId) { mutableStateOf("Награда администратора") }

        AlertDialog(
            onDismissRequest = onCloseInspector,
            containerColor = SlateSurface,
            title = {
                Text("${target.nickname} (Ур.${target.level})", color = AmberGold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("UID: ${target.userId}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("Email: ${inspected.privateInfo?.email ?: "Скрыт"}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                    Text("Баланс: ${target.coins} 🪙", style = MaterialTheme.typography.titleMedium, color = AmberGold)
                    Text("Сундуки: ${target.chestsOpened} • Предметов: ${inspected.inventory.size}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Text("Улучшения: HP ${target.hpUpgrade} / Урон ${target.damageUpgrade} / Защ ${target.defenseUpgrade} / Скор ${target.speedUpgrade}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = coinAmountText,
                        onValueChange = { s -> coinAmountText = s.filter { it.isDigit() }.take(7) },
                        label = { Text("Сумма монет") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it.take(100) },
                        label = { Text("Причина") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val amt = coinAmountText.toLongOrNull() ?: 0L
                                if (amt > 0L) onAdjustCoins(target, amt, reasonText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("ВЫДАТЬ +", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                val amt = coinAmountText.toLongOrNull() ?: 0L
                                if (amt > 0L) onAdjustCoins(target, -amt, reasonText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("ЗАБРАТЬ -", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    val isOwnerAccount = inspected.privateInfo?.email == "ognenuidrakon@gmail.com"
                    val canRevoke = target.userId != currentUserId && !isOwnerAccount
                    if (inspected.isTargetAdmin) {
                        OutlinedButton(
                            onClick = { onToggleAdminRole(target, false) },
                            enabled = canRevoke,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_toggle_role_button")
                        ) {
                            Text(
                                if (canRevoke) "СНЯТЬ ПРАВА АДМИНА" else "ГЛАВНЫЙ АДМИНИСТРАТОР",
                                color = if (canRevoke) DangerCrimson else AmberGold
                            )
                        }
                    } else {
                        Button(
                            onClick = { onToggleAdminRole(target, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = EpicViolet, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_toggle_role_button")
                        ) {
                            Text("СДЕЛАТЬ АДМИНОМ", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    OutlinedButton(
                        onClick = { onToggleBan(target) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (target.banned) "РАЗБЛОКИРОВАТЬ" else "ЗАБЛОКИРОВАТЬ", color = if (target.banned) EmeraldHp else DangerCrimson)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCloseInspector) { Text("ЗАКРЫТЬ", color = ElectricCyan) }
            }
        )
    }
}

@Composable
private fun AdminStatBox(label: String, value: String, accent: Color, modifier: Modifier) {
    Surface(
        color = SlateRaised,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, color = accent, maxLines = 1)
        }
    }
}
