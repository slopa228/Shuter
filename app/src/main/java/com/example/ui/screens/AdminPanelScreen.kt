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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.example.data.model.EconomyMath
import com.example.data.model.PlayerProfile
import com.example.ui.AdminPlayerDetails
import com.example.ui.CoinActionStatus
import com.example.ui.OwnerPowersState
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
    ownerPowers: OwnerPowersState,
    currentUserId: String,
    players: List<PlayerProfile>,
    logs: List<AdminAuditLog>,
    logsLoading: Boolean = false,
    logsError: String? = null,
    isLoading: Boolean,
    errorMessage: String? = null,
    inspected: AdminPlayerDetails?,
    coinActionBusy: Boolean = false,
    coinActionStatus: CoinActionStatus? = null,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshLogs: () -> Unit = onRefresh,
    onInspect: (PlayerProfile) -> Unit,
    onCloseInspector: () -> Unit,
    onAdjustCoins: (PlayerProfile, Long, String) -> Unit,
    onSetExactCoins: (PlayerProfile, Long, String) -> Unit = { _, _, _ -> },
    onToggleBan: (PlayerProfile) -> Unit,
    onToggleAdminRole: (PlayerProfile, Boolean) -> Unit,
    onToggleGodMode: () -> Unit,
    onTogglePvpAutoAim: () -> Unit,
    onTogglePvpWallbang: () -> Unit,
    onToggleNoclip: () -> Unit,
    onToggleSuperSpeed: () -> Unit,
    onToggleRapidFire: () -> Unit,
    onTogglePvpOneShot: () -> Unit,
    onTogglePvpGodMode: () -> Unit,
    onOwnerTeleport: () -> Unit,
    onOwnerFullHeal: () -> Unit,
    onOwnerGoldenBoss: () -> Unit,
    onOwnerInstantPvpWin: () -> Unit,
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
                                containerColor = if (ownerPowers.pvpAutoAim) DangerCrimson else SlateSurface,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_pvp_aim_button")
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (ownerPowers.pvpAutoAim) "АИМ: ВКЛ" else "ПвП АИМ", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onTogglePvpWallbang,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ownerPowers.wallbang) ElectricCyan else SlateSurface,
                                contentColor = if (ownerPowers.wallbang) VoidBg else Color.White
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_pvp_wallbang_button")
                        ) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (ownerPowers.wallbang) "СТЕНЫ: ПРОБ." else "СКВОЗЬ СТЕНЫ", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        TabRow(selectedTabIndex = activeTab, containerColor = SlateSurface, contentColor = EpicViolet) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Игроки") })
            Tab(
                selected = activeTab == 1,
                onClick = {
                    activeTab = 1
                    onRefreshLogs()
                },
                text = { Text(if (logs.isNotEmpty()) "Журнал (${logs.size})" else "Журнал") }
            )
            if (isOwner) {
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Владелец", color = AmberGold) })
            }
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

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = DangerCrimson.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .border(1.dp, DangerCrimson.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = DangerCrimson)
                        OutlinedButton(
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("ПОВТОРИТЬ ЗАГРУЗКУ", color = ElectricCyan)
                        }
                    }
                }
            }

            if (isLoading && filteredPlayers.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EpicViolet)
                }
            } else if (filteredPlayers.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (searchQuery.isBlank()) "Список игроков пуст." else "Игроки не найдены.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onRefresh,
                        colors = ButtonDefaults.buttonColors(containerColor = EpicViolet, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("ОБНОВИТЬ СПИСОК", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        filteredPlayers,
                        key = { it.docId.ifBlank { "${it.userId}_${it.nickname}" } }
                    ) { p ->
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
        } else if (activeTab == 1) {
            val timeFormatter = remember {
                java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault())
            }
            Column(modifier = Modifier.fillMaxSize()) {
                if (!logsError.isNullOrBlank()) {
                    Surface(
                        color = DangerCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .border(1.dp, DangerCrimson.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .testTag("admin_logs_error_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(logsError, style = MaterialTheme.typography.bodyMedium, color = DangerCrimson)
                            OutlinedButton(
                                onClick = onRefreshLogs,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("ПОВТОРИТЬ ЗАГРУЗКУ", color = ElectricCyan)
                            }
                        }
                    }
                }
                if (logsLoading && logs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EpicViolet)
                    }
                } else if (logs.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Журнал пока пуст. Здесь появятся выдачи монет, баны, смены ролей и выдача оружия.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onRefreshLogs,
                            colors = ButtonDefaults.buttonColors(containerColor = EpicViolet, contentColor = Color.White),
                            modifier = Modifier.height(48.dp).testTag("admin_logs_refresh_button")
                        ) {
                            Text("ОБНОВИТЬ ЖУРНАЛ", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = logs.mapIndexed { idx, log -> idx to log },
                            key = { (idx, log) ->
                                log.docId.ifBlank { "log_${idx}_${log.targetUserId}_${log.deltaCoins}_${log.reason.hashCode()}" }
                            }
                        ) { (_, log) ->
                            val dateLabel = log.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: "только что"
                            val (badgeText, badgeColor) = when {
                                log.deltaCoins > 0L -> "+${formatCoins(log.deltaCoins)} 🪙" to EmeraldHp
                                log.deltaCoins < 0L -> "${formatCoins(log.deltaCoins)} 🪙" to DangerCrimson
                                log.reason.contains("Блокировка", ignoreCase = true) -> "БАН" to DangerCrimson
                                log.reason.contains("Разблокировка", ignoreCase = true) -> "РАЗБАН" to EmeraldHp
                                log.reason.contains("права", ignoreCase = true) -> "РОЛЬ" to EpicViolet
                                log.reason.contains("оружие", ignoreCase = true) -> "ОРУЖИЕ" to AmberGold
                                else -> "ДЕЙСТВИЕ" to ElectricCyan
                            }
                            Surface(
                                color = SlateSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = log.targetNickname.ifBlank { "Игрок" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = log.reason.ifBlank { "Операция администратора" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "$dateLabel • Админ: ${log.adminUid.take(8).ifBlank { "—" }}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ElectricCyan.copy(alpha = 0.8f),
                                            fontSize = 11.sp
                                        )
                                    }
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.border(1.dp, badgeColor.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = badgeColor,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                    }
                }
            }
        } else if (isOwner) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "ЭКСКЛЮЗИВ ВЛАДЕЛЬЦА (ПвП + ПвЕ)",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold
                    )
                }
                item {
                    OwnerToggleCard(
                        title = "Авто-аим в ПвП",
                        subtitle = "Прицел и лазер сами наводятся на соперника, без разброса",
                        active = ownerPowers.pvpAutoAim,
                        accent = DangerCrimson,
                        tag = "owner_toggle_aim",
                        onToggle = onTogglePvpAutoAim
                    )
                }
                item {
                    OwnerToggleCard(
                        title = "Огонь сквозь стены",
                        subtitle = "Ваши пули и лазер проходят сквозь стены в ПвП и ПвЕ",
                        active = ownerPowers.wallbang,
                        accent = ElectricCyan,
                        tag = "owner_toggle_wallbang",
                        onToggle = onTogglePvpWallbang
                    )
                }
                item {
                    OwnerToggleCard(
                        title = "Ноклип (ходьба сквозь стены)",
                        subtitle = "Свободно проходите сквозь любые здания и укрытия",
                        active = ownerPowers.noclip,
                        accent = EpicViolet,
                        tag = "owner_toggle_noclip",
                        onToggle = onToggleNoclip
                    )
                }
                item {
                    OwnerToggleCard(
                        title = "Супер-скорость ×2.2",
                        subtitle = "Молниеносный бег по всей карте и арене ПвП",
                        active = ownerPowers.superSpeed,
                        accent = AmberGold,
                        tag = "owner_toggle_speed",
                        onToggle = onToggleSuperSpeed
                    )
                }
                item {
                    OwnerToggleCard(
                        title = "Скорострел + ∞ патроны",
                        subtitle = "Без перезарядки и в 2.5 раза быстрее стрельба везде",
                        active = ownerPowers.rapidFire,
                        accent = EmeraldHp,
                        tag = "owner_toggle_rapid",
                        onToggle = onToggleRapidFire
                    )
                }
                item {
                    OwnerToggleCard(
                        title = "Ваншот в ПвП",
                        subtitle = "Один выстрел сносит соперника, красные трассеры",
                        active = ownerPowers.pvpOneShot,
                        accent = DangerCrimson,
                        tag = "owner_toggle_oneshot",
                        onToggle = onTogglePvpOneShot
                    )
                }
                item {
                    OwnerToggleCard(
                        title = "Бессмертие в ПвП",
                        subtitle = "Полный иммунитет к любому урону в дуэлях",
                        active = ownerPowers.pvpGodMode,
                        accent = AmberGold,
                        tag = "owner_toggle_pvpgod",
                        onToggle = onTogglePvpGodMode
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "МГНОВЕННЫЕ ДЕЙСТВИЯ",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOwnerTeleport,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBg),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("owner_teleport_button")
                        ) {
                            Text("ТЕЛЕПОРТ К ЦЕЛИ", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                        Button(
                            onClick = onOwnerFullHeal,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("owner_heal_button")
                        ) {
                            Text("ФУЛЛ HP + БРОНЯ", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOwnerGoldenBoss,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("owner_golden_boss_button")
                        ) {
                            Text("ЗОЛОТОЙ БОСС", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                        Button(
                            onClick = onOwnerInstantPvpWin,
                            colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("owner_instant_win_button")
                        ) {
                            Text("ПОБЕДА В ПвП", style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("UID: ${target.userId}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("Email: ${inspected.privateInfo?.email ?: "Скрыт"}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                    Text("Баланс: ${formatCoins(target.coins)} / ${formatCoins(EconomyMath.MAX_COINS)} 🪙", style = MaterialTheme.typography.titleMedium, color = AmberGold)
                    if (target.coins > EconomyMath.MAX_COINS) {
                        Surface(
                            color = DangerCrimson.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, DangerCrimson, RoundedCornerShape(6.dp))
                                .testTag("admin_over_cap_warning")
                        ) {
                            Text(
                                text = "⚠ Превышен лимит 1 000 000 000 🪙 — покупки заблокированы базой. Нажмите «ПОСТАВИТЬ» или «СБРОСИТЬ ДО 0».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    Text("Сундуки: ${target.chestsOpened} • Предметов: ${inspected.inventory.size}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Text("Улучшения: HP ${target.hpUpgrade} / Урон ${target.damageUpgrade} / Защ ${target.defenseUpgrade} / Скор ${target.speedUpgrade}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = coinAmountText,
                        onValueChange = { s -> coinAmountText = s.filter { it.isDigit() }.take(10) },
                        label = { Text("Сумма монет") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_coin_amount_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("1000" to "1К", "10000" to "10К", "1000000" to "1М", "10000000" to "10М").forEach { (valStr, label) ->
                            OutlinedButton(
                                onClick = { coinAmountText = valStr },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp)
                            ) {
                                Text(label, color = AmberGold, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it.take(100) },
                        label = { Text("Причина") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val parsedAmt = coinAmountText.toLongOrNull() ?: 0L
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (parsedAmt > 0L) onAdjustCoins(target, parsedAmt, reasonText)
                            },
                            enabled = parsedAmt > 0L && !coinActionBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_give_coins_button")
                        ) {
                            Text("ВЫДАТЬ +", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                if (parsedAmt > 0L) onAdjustCoins(target, -parsedAmt, reasonText)
                            },
                            enabled = parsedAmt > 0L && !coinActionBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_take_coins_button")
                        ) {
                            Text("ЗАБРАТЬ -", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val exact = parsedAmt.coerceIn(0L, 1_000_000_000L)
                                onSetExactCoins(target, exact, reasonText.ifBlank { "Установка баланса" })
                            },
                            enabled = !coinActionBusy,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_set_coins_button")
                        ) {
                            Text("ПОСТАВИТЬ", color = ElectricCyan, style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                onSetExactCoins(target, 0L, "Сброс баланса до 0")
                            },
                            enabled = !coinActionBusy,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_reset_coins_button")
                        ) {
                            Text("СБРОСИТЬ ДО 0", color = AmberGold, style = MaterialTheme.typography.labelLarge, maxLines = 1, fontSize = 11.sp)
                        }
                    }
                    if (coinActionBusy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ElectricCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Обновление баланса на сервере...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                    if (coinActionStatus != null) {
                        val accent = when {
                            coinActionStatus.isPending -> ElectricCyan
                            coinActionStatus.isSuccess -> EmeraldHp
                            else -> DangerCrimson
                        }
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                                .testTag("admin_coin_status_banner")
                        ) {
                            Text(
                                text = coinActionStatus.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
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

private fun formatCoins(value: Long): String = EconomyMath.formatCoinCount(value)

@Composable
private fun OwnerToggleCard(
    title: String,
    subtitle: String,
    active: Boolean,
    accent: Color,
    tag: String,
    onToggle: () -> Unit
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.16f) else SlateSurface,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, if (active) accent else SlateBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (active) accent else Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, fontSize = 11.sp)
            }
            Surface(
                color = if (active) accent else SlateRaised,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.border(1.dp, if (active) accent else SlateBorder, RoundedCornerShape(6.dp))
            ) {
                Text(
                    text = if (active) "ВКЛ" else "ВЫКЛ",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) VoidBg else TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
