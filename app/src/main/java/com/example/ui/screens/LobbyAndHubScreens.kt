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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalExtrasState
import com.example.data.model.EconomyMath
import com.example.data.model.ExtraCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.InventoryItem
import com.example.data.model.ItemRarity
import com.example.data.model.PlayerProfile
import com.example.ui.components.PixelArmorIcon
import com.example.ui.components.PixelConsumableIcon
import com.example.ui.components.PixelWeaponIcon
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
private fun HubTopBar(title: String, coins: Long, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("hub_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White)
        }
        Text(title, style = MaterialTheme.typography.headlineLarge, color = AmberGold, modifier = Modifier.weight(1f))
        Surface(
            color = SlateRaised,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
        ) {
            Text("${EconomyMath.formatCoinCount(coins)} 🪙", style = MaterialTheme.typography.labelLarge, color = AmberGold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailing()
        }
    }
}

@Composable
fun MapsScreen(
    selectedMapId: String,
    explorationMap: Map<String, Int>,
    coins: Long,
    onBack: () -> Unit,
    onSelectMap: (String) -> Unit,
    onResetCurrent: () -> Unit
) {
    BackHandler { onBack() }
    Box(
        modifier = Modifier.fillMaxSize().background(VoidBg).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
        ) {
            HubTopBar("КАРТЫ", coins, onBack) {
                IconButton(onClick = onResetCurrent) {
                    Icon(Icons.Default.Refresh, contentDescription = "Сбросить сундуки и босса", tint = ElectricCyan)
                }
            }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(GameCatalog.maps) { map ->
                val isCurrent = map.id == selectedMapId
                val pct = explorationMap[map.id] ?: 0
                val accent = Color(map.accentColor)
                Surface(
                    color = SlateSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) accent else SlateBorder, RoundedCornerShape(12.dp))
                        .clickable { onSelectMap(map.id) }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(map.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                Text(map.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Surface(
                                color = accent.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Сложн. ${"★".repeat(map.difficulty)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "Сложн. ${map.difficulty}  •  Монеты ×${if (map.coinMultiplier % 1f == 0f) map.coinMultiplier.toInt() else map.coinMultiplier}  •  Сундуков: ${map.chestSpawns.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberGold
                        )
                        Text("Исследовано: $pct%   •   Босс: ${map.bossName} (${map.bossMaxHp} HP)", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            color = accent,
                            trackColor = VoidBg,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Button(
                            onClick = { onSelectMap(map.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isCurrent) EmeraldHp else AmberGold, contentColor = VoidBg),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("map_play_${map.id}")
                        ) {
                            Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isCurrent) "ВЕРНУТЬСЯ В БОЙ" else "ПЕРЕЙТИ НА КАРТУ", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
        }
    }
}

@Composable
fun InventoryScreen(
    profile: PlayerProfile,
    extras: LocalExtrasState,
    items: List<InventoryItem>,
    onBack: () -> Unit,
    onEquip: (InventoryItem, Boolean) -> Unit,
    onUseConsumable: (InventoryItem) -> Unit,
    onEquipDrone: (String) -> Unit,
    onEquipCosmetic: (String) -> Unit
) {
    BackHandler { onBack() }
    val equippedWeapon = GameCatalog.weaponById(profile.equippedWeaponId)
    val equippedArmor = GameCatalog.armorById(profile.equippedArmorId)

    Box(
        modifier = Modifier.fillMaxSize().background(VoidBg).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
        ) {
            HubTopBar("ИНВЕНТАРЬ", profile.coins, onBack)

        // Equipped Loadout Summary
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LoadoutCard(
                "ОРУЖИЕ",
                equippedWeapon.name,
                when {
                    equippedWeapon.mapWipe -> "Вся карта • ${equippedWeapon.fireCooldownSec}с"
                    equippedWeapon.oneShot -> "Ваншот • ${equippedWeapon.fireCooldownSec}с"
                    else -> "Урон ${equippedWeapon.damage}×${equippedWeapon.pellets} • ${equippedWeapon.fireCooldownSec}с"
                },
                equippedWeapon.rarity.color,
                Modifier.weight(1f)
            )
            LoadoutCard("БРОНЯ", equippedArmor?.name ?: "Снята", "Защита ${profile.defenseRating}  +${profile.maxArmor} щит", equippedArmor?.rarity?.color ?: SlateBorder, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Инвентарь пуст — открывайте сундуки на карте!", color = TextSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.docId.ifBlank { "${it.itemDefId}_${it.category}" } }) { item ->
                    val rarity = enumValues<ItemRarity>().firstOrNull { it.name == item.rarity } ?: ItemRarity.COMMON
                    Surface(
                        color = SlateSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, if (item.equipped) EmeraldHp else rarity.color.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                when (item.category) {
                                    "WEAPON" -> Surface(
                                        color = VoidBg,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                                    ) {
                                        PixelWeaponIcon(
                                            weaponId = item.itemDefId,
                                            modifier = Modifier.size(width = 64.dp, height = 36.dp).padding(4.dp)
                                        )
                                    }
                                    "ARMOR" -> Surface(
                                        color = VoidBg,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                                    ) {
                                        PixelArmorIcon(
                                            colorHex = GameCatalog.armorById(item.itemDefId)?.colorHex ?: "#6B7280",
                                            modifier = Modifier.size(width = 48.dp, height = 42.dp).padding(4.dp)
                                        )
                                    }
                                    "CONSUMABLE" -> Surface(
                                        color = VoidBg,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                                    ) {
                                        PixelConsumableIcon(
                                            consumableId = item.itemDefId,
                                            modifier = Modifier.size(width = 48.dp, height = 40.dp).padding(4.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name + if (item.quantity > 1) " ×${item.quantity}" else "", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${rarity.labelRu}  •  ${categoryLabel(item.category)}", style = MaterialTheme.typography.bodyMedium, color = rarity.color)
                                }
                                if (item.equipped) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Экипировано", tint = EmeraldHp, modifier = Modifier.size(22.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                when (item.itemDefId) {
                                    "admin_reaper" -> Text("Урон: ВСЁ НА КАРТЕ", style = MaterialTheme.typography.bodyMedium, color = EpicViolet)
                                    "omega_annihilator" -> Text("Урон: ∞ (Ваншот)", style = MaterialTheme.typography.bodyMedium, color = DangerCrimson)
                                    else -> if (item.damage > 0) Text("Урон: ${item.damage}", style = MaterialTheme.typography.bodyMedium, color = AmberGold)
                                }
                                if (item.defense > 0) Text("Защита: ${item.defense}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                                if (item.bonusHp > 0) Text("+HP: ${item.bonusHp}", style = MaterialTheme.typography.bodyMedium, color = EmeraldHp)
                            }
                            when (item.category) {
                                "CONSUMABLE" -> Button(
                                    onClick = { onUseConsumable(item) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("ИСПОЛЬЗОВАТЬ", style = MaterialTheme.typography.labelLarge)
                                }
                                "DRONE" -> {
                                    val isEq = extras.equippedDroneId == item.itemDefId
                                    Button(
                                        onClick = { onEquipDrone(if (isEq) "" else item.itemDefId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isEq) SlateRaised else ElectricCyan, contentColor = if (isEq) DangerCrimson else VoidBg),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text(if (isEq) "СНЯТЬ ДРОНА" else "АКТИВИРОВАТЬ ДРОНА", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                "COSMETIC" -> {
                                    val isEq = item.itemDefId == extras.equippedWingsId || item.itemDefId == extras.equippedAuraId || item.itemDefId == extras.equippedTrailId
                                    Button(
                                        onClick = { onEquipCosmetic(item.itemDefId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isEq) SlateRaised else EpicViolet, contentColor = if (isEq) DangerCrimson else Color.White),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text(if (isEq) "СНЯТЬ СТИЛЬ" else "НАДЕТЬ СТИЛЬ", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                else -> if (item.equipped) {
                                    OutlinedButton(
                                        onClick = { onEquip(item, false) },
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("СНЯТЬ", style = MaterialTheme.typography.labelLarge, color = DangerCrimson)
                                    }
                                } else {
                                    Button(
                                        onClick = { onEquip(item, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidBg),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("ЭКИПИРОВАТЬ", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
        }
    }
}

@Composable
private fun LoadoutCard(slot: String, name: String, stat: String, borderCol: Color, modifier: Modifier) {
    Surface(
        color = SlateRaised,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.5.dp, borderCol, RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(slot, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(name, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
            Text(stat, style = MaterialTheme.typography.bodyMedium, color = borderCol, maxLines = 1)
        }
    }
}

@Composable
fun ShopScreen(
    profile: PlayerProfile,
    inventory: List<InventoryItem>,
    onBack: () -> Unit,
    onBuyWeapon: (String) -> Unit,
    onBuyArmor: (String) -> Unit,
    onBuyConsumable: (String) -> Unit,
    onBuyDrone: (String) -> Unit,
    onBuyCosmetic: (String) -> Unit,
    onUpgrade: (statKey: String, label: String) -> Unit,
    shopBusy: Boolean = false,
    shopError: String? = null,
    onDismissShopError: () -> Unit = {}
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) }
    val ownedIds = remember(inventory) { inventory.map { it.itemDefId }.toSet() }

    Box(
        modifier = Modifier.fillMaxSize().background(VoidBg).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
        ) {
            HubTopBar("МАГАЗИН", profile.coins, onBack)

            TabRow(selectedTabIndex = tab, containerColor = SlateSurface, contentColor = AmberGold) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Оружие", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Дроны", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Стиль", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge) })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Апы", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge) })
            }

            if (shopBusy) {
                LinearProgressIndicator(
                    color = AmberGold,
                    trackColor = SlateSurface,
                    modifier = Modifier.fillMaxWidth().height(3.dp)
                )
            }

            if (!shopError.isNullOrBlank()) {
                Surface(
                    color = DangerCrimson.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .border(1.dp, DangerCrimson.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .testTag("shop_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = shopError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissShopError) {
                            Icon(Icons.Default.Close, contentDescription = "Закрыть ошибку", tint = Color.White)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            when (tab) {
                0 -> {
                    item { Text("ОРУЖИЕ", style = MaterialTheme.typography.labelLarge, color = AmberGold) }
                    items(GameCatalog.weapons.filter { it.price > 0 && !it.adminOnly }) { w ->
                        val owned = w.id in ownedIds
                        ShopItemCard(
                            title = w.name,
                            subtitle = w.description,
                            statText = if (w.oneShot) {
                                "ВАНШОТ  •  Выстрел ${w.fireCooldownSec}с  •  Маг ${w.magSize}"
                            } else {
                                "Урон ${w.damage}×${w.pellets}  •  Выстрел ${w.fireCooldownSec}с  •  Маг ${w.magSize}"
                            },
                            price = w.price,
                            userCoins = profile.coins,
                            rarityColor = if (w.oneShot) DangerCrimson else w.rarity.color,
                            canAfford = profile.coins >= w.price,
                            alreadyOwned = owned,
                            busy = shopBusy,
                            weaponId = w.id,
                            buyTestTag = "shop_buy_${w.id}",
                            onBuy = { onBuyWeapon(w.id) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("БРОНЯ И ЗАЩИТА", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    }
                    items(GameCatalog.armors.filter { it.price > 0 }) { a ->
                        val owned = a.id in ownedIds
                        ShopItemCard(
                            title = a.name,
                            subtitle = a.description,
                            statText = "Защита ${a.defense}  •  +${a.bonusHp} HP  •  +${a.shieldPoints} щит",
                            price = a.price,
                            userCoins = profile.coins,
                            rarityColor = a.rarity.color,
                            canAfford = profile.coins >= a.price,
                            alreadyOwned = owned,
                            busy = shopBusy,
                            armorColorHex = a.colorHex,
                            buyTestTag = "shop_buy_${a.id}",
                            onBuy = { onBuyArmor(a.id) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("РАСХОДНИКИ", style = MaterialTheme.typography.labelLarge, color = EmeraldHp)
                    }
                    items(GameCatalog.consumables) { c ->
                        ShopItemCard(
                            title = c.name,
                            subtitle = c.description,
                            statText = buildString {
                                if (c.healHp > 0) append("+${c.healHp} HP ")
                                if (c.healArmor > 0) append("+${c.healArmor} Щит")
                            },
                            price = c.price,
                            userCoins = profile.coins,
                            rarityColor = c.rarity.color,
                            canAfford = profile.coins >= c.price,
                            alreadyOwned = false,
                            busy = shopBusy,
                            consumableId = c.id,
                            buyTestTag = "shop_buy_${c.id}",
                            onBuy = { onBuyConsumable(c.id) }
                        )
                    }
                }
                1 -> {
                    item { Text("ДРОНЫ-ПОМОЩНИКИ", style = MaterialTheme.typography.labelLarge, color = ElectricCyan) }
                    items(ExtraCatalog.drones) { d ->
                        val owned = d.id in ownedIds
                        ShopItemCard(
                            title = d.name,
                            subtitle = d.description,
                            statText = "Урон ${d.damage}  •  +${d.coinBonusPct}% монет  •  Выстрел ${d.fireCooldownSec}с",
                            price = d.price,
                            userCoins = profile.coins,
                            rarityColor = d.rarity.color,
                            canAfford = profile.coins >= d.price,
                            alreadyOwned = owned,
                            busy = shopBusy,
                            buyTestTag = "shop_buy_${d.id}",
                            onBuy = { onBuyDrone(d.id) }
                        )
                    }
                }
                2 -> {
                    item { Text("КРЫЛЬЯ, АУРЫ И СЛЕДЫ", style = MaterialTheme.typography.labelLarge, color = EpicViolet) }
                    items(ExtraCatalog.cosmetics) { c ->
                        val owned = c.id in ownedIds
                        ShopItemCard(
                            title = c.name,
                            subtitle = c.description,
                            statText = "${c.slot.labelRu}  •  ${c.rarity.labelRu}",
                            price = c.price,
                            userCoins = profile.coins,
                            rarityColor = c.rarity.color,
                            canAfford = profile.coins >= c.price,
                            alreadyOwned = owned,
                            busy = shopBusy,
                            buyTestTag = "shop_buy_${c.id}",
                            onBuy = { onBuyCosmetic(c.id) }
                        )
                    }
                }
                else -> {
                    val upgrades = listOf(
                        Triple("hpUpgrade", "Здоровье (+25 HP / ур.)", profile.hpUpgrade.toInt()),
                        Triple("damageUpgrade", "Урон оружия (+12% / ур.)", profile.damageUpgrade.toInt()),
                        Triple("defenseUpgrade", "Защита и щит (+6 / ур.)", profile.defenseUpgrade.toInt()),
                        Triple("speedUpgrade", "Скорость бега (+8% / ур.)", profile.speedUpgrade.toInt())
                    )
                    items(upgrades) { (key, label, tier) ->
                        val cost = GameCatalog.upgradeCost(tier)
                        val maxed = tier >= 10
                        Surface(
                            color = SlateSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = EpicViolet)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                                    Text("$tier/10", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                                }
                                LinearProgressIndicator(
                                    progress = { tier / 10f },
                                    color = EpicViolet,
                                    trackColor = VoidBg,
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                                )
                                Button(
                                    onClick = { onUpgrade(key, label) },
                                    enabled = !maxed && profile.coins >= cost && !shopBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("shop_upgrade_$key")
                                ) {
                                    val missing = (cost.toLong() - profile.coins).coerceAtLeast(0L)
                                    Text(
                                        when {
                                            maxed -> "МАКСИМУМ"
                                            shopBusy -> "ПОКУПКА..."
                                            profile.coins < cost -> "НЕ ХВАТАЕТ ${EconomyMath.formatCoinCount(missing)} 🪙"
                                            else -> "УЛУЧШИТЬ ЗА ${EconomyMath.formatCoinCount(cost.toLong())} 🪙"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
        }
    }
}

@Composable
private fun ShopItemCard(
    title: String,
    subtitle: String,
    statText: String,
    price: Int,
    userCoins: Long,
    rarityColor: Color,
    canAfford: Boolean,
    alreadyOwned: Boolean,
    busy: Boolean = false,
    weaponId: String? = null,
    armorColorHex: String? = null,
    consumableId: String? = null,
    buyTestTag: String? = null,
    onBuy: () -> Unit
) {
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.fillMaxWidth().border(1.5.dp, rarityColor.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    weaponId != null -> Surface(
                        color = VoidBg,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                    ) {
                        PixelWeaponIcon(
                            weaponId = weaponId,
                            modifier = Modifier.size(width = 72.dp, height = 40.dp).padding(4.dp)
                        )
                    }
                    armorColorHex != null -> Surface(
                        color = VoidBg,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                    ) {
                        PixelArmorIcon(
                            colorHex = armorColorHex,
                            modifier = Modifier.size(width = 52.dp, height = 46.dp).padding(4.dp)
                        )
                    }
                    consumableId != null -> Surface(
                        color = VoidBg,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                    ) {
                        PixelConsumableIcon(
                            consumableId = consumableId,
                            modifier = Modifier.size(width = 52.dp, height = 44.dp).padding(4.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            Text(statText, style = MaterialTheme.typography.labelLarge, color = rarityColor)
            Button(
                onClick = onBuy,
                enabled = !alreadyOwned && canAfford && !busy,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (alreadyOwned) SlateRaised else AmberGold, contentColor = VoidBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .then(if (buyTestTag != null) Modifier.testTag(buyTestTag) else Modifier)
            ) {
                val formattedPrice = EconomyMath.formatCoinCount(price.toLong())
                val missing = (price.toLong() - userCoins).coerceAtLeast(0L)
                Text(
                    when {
                        alreadyOwned -> "УЖЕ В ИНВЕНТАРЕ"
                        busy -> "ПОКУПКА..."
                        !canAfford -> "НЕ ХВАТАЕТ ${EconomyMath.formatCoinCount(missing)} 🪙"
                        else -> "КУПИТЬ ЗА $formattedPrice 🪙"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun categoryLabel(cat: String): String = when (cat) {
    "WEAPON" -> "Оружие"
    "ARMOR" -> "Броня"
    "CONSUMABLE" -> "Расходник"
    "DRONE" -> "Дрон"
    "COSMETIC" -> "Стиль"
    else -> cat
}
