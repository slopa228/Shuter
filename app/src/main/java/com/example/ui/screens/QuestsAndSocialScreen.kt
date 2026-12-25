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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Refresh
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
import com.example.data.model.HeroClass
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PlayerGift
import com.example.data.model.PlayerProfile
import com.example.data.model.QuestDef
import com.example.data.model.RoomPlayer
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
fun QuestsAndSocialScreen(
    profile: PlayerProfile,
    extras: LocalExtrasState,
    currentUserId: String,
    onlinePlayers: List<RoomPlayer>,
    leaderboard: List<LeaderboardEntry>,
    incomingGifts: List<PlayerGift>,
    questProgress: (QuestDef) -> Int,
    onBack: () -> Unit,
    onSelectClass: (HeroClass) -> Unit,
    onClaimQuest: (QuestDef) -> Unit,
    onRefreshLeaderboard: () -> Unit,
    onSendGiftCoins: (recipientUid: String, amount: Int) -> Unit,
    onSendGiftMedkit: (recipientUid: String) -> Unit,
    onClaimGift: (PlayerGift) -> Unit,
    medkitCount: Int = 0,
    giftBusy: Boolean = false,
    claimingQuestIds: Set<String> = emptySet(),
    claimingGiftIds: Set<String> = emptySet()
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) }
    val others = remember(onlinePlayers, currentUserId) {
        onlinePlayers.filter { it.userId != currentUserId }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("extras_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White)
                }
                Text("ГЕРОЙ И ОНЛАЙН", style = MaterialTheme.typography.headlineLarge, color = AmberGold, modifier = Modifier.weight(1f))
                Surface(
                    color = SlateRaised,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        "${ExtraCatalog.formatCoins(profile.coins)} 🪙",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            TabRow(selectedTabIndex = tab, containerColor = SlateSurface, contentColor = AmberGold) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Классы") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Задания") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Топ") })
                Tab(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    text = {
                        Text(if (incomingGifts.isNotEmpty()) "Подарки (${incomingGifts.size})" else "Подарки")
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        item {
                            Text(
                                "Выберите класс — активная ульта сработает по кнопке «УЛЬТА» в бою!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        items(HeroClass.entries) { hc ->
                            val selected = extras.heroClassId == hc.id
                            val col = Color(hc.color)
                            Surface(
                                color = SlateSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(if (selected) 2.dp else 1.dp, if (selected) col else SlateBorder, RoundedCornerShape(12.dp))
                                    .clickable { onSelectClass(hc) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(col.copy(alpha = 0.22f))
                                            .border(1.5.dp, col, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.FlashOn, contentDescription = hc.title, tint = col)
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("${hc.title}  •  Ульта: ${hc.ultName} (${hc.cooldownSec}с)", style = MaterialTheme.typography.titleMedium, color = col)
                                        Text(hc.ultDesc, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    }
                                    if (selected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Выбрано", tint = EmeraldHp)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item { Text("ЕЖЕДНЕВНЫЕ ЗАДАНИЯ", style = MaterialTheme.typography.labelLarge, color = AmberGold) }
                        items(ExtraCatalog.quests.filter { it.isDaily }) { q ->
                            QuestCard(
                                q = q,
                                progress = questProgress(q),
                                claimed = q.id in extras.claimedQuestIds,
                                claiming = q.id in claimingQuestIds,
                                onClaim = { onClaimQuest(q) }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("ДОСТИЖЕНИЯ", style = MaterialTheme.typography.labelLarge, color = EpicViolet)
                        }
                        items(ExtraCatalog.quests.filter { !it.isDaily }) { q ->
                            QuestCard(
                                q = q,
                                progress = questProgress(q),
                                claimed = q.id in extras.claimedQuestIds,
                                claiming = q.id in claimingQuestIds,
                                onClaim = { onClaimQuest(q) }
                            )
                        }
                    }

                    2 -> {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("ТАБЛИЦА ЛИДЕРОВ", style = MaterialTheme.typography.labelLarge, color = AmberGold, modifier = Modifier.weight(1f))
                                Text("Рекорд волн: ${extras.bestWave}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                                IconButton(onClick = onRefreshLeaderboard) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Обновить", tint = ElectricCyan)
                                }
                            }
                        }
                        if (leaderboard.isEmpty()) {
                            item {
                                Text("Пока пусто — нажмите обновить после боя!", color = TextSecondary)
                            }
                        } else {
                            itemsIndexed(leaderboard, key = { _, e -> e.userId }) { idx, entry ->
                                val isMe = entry.userId == currentUserId
                                Surface(
                                    color = if (isMe) SlateRaised else SlateSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, if (isMe) AmberGold else SlateBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "#${idx + 1}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (idx < 3) AmberGold else TextSecondary,
                                            modifier = Modifier.width(34.dp)
                                        )
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (idx == 0) AmberGold else ElectricCyan, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.nickname + if (isMe) " (Вы)" else "", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                            Text("Ур.${entry.level}  •  Боссов: ${entry.bossKills}  •  Волна: ${entry.bestWave}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        }
                                        Text("${entry.totalKills}⚔", style = MaterialTheme.typography.labelLarge, color = DangerCrimson)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (incomingGifts.isNotEmpty()) {
                            item { Text("ВХОДЯЩИЕ ПОДАРКИ", style = MaterialTheme.typography.labelLarge, color = EmeraldHp) }
                            items(incomingGifts, key = { it.docId }) { g ->
                                Surface(
                                    color = SlateSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.5.dp, EmeraldHp, RoundedCornerShape(10.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val isClaiming = g.docId in claimingGiftIds
                                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AmberGold)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("От: ${g.senderNick}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                            Text(
                                                if (g.giftType == "COINS") "${EconomyMath.formatCoinCount(g.amount)} 🪙 монет" else "Аптечка ×${g.amount}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = AmberGold
                                            )
                                        }
                                        Button(
                                            onClick = { onClaimGift(g) },
                                            enabled = !isClaiming,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                                            modifier = Modifier.height(48.dp).testTag("gift_claim_${g.docId}")
                                        ) {
                                            Text(if (isClaiming) "ВЫДАЧА..." else "ЗАБРАТЬ", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }

                        item { Text("ОТПРАВИТЬ ДРУЗЬЯМ В КОМНАТЕ", style = MaterialTheme.typography.labelLarge, color = ElectricCyan) }
                        if (others.isEmpty()) {
                            item {
                                Surface(
                                    color = SlateSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Text(
                                        "Сейчас на этой карте нет других игроков. Как только друг зайдёт в комнату — здесь можно отправить ему монеты или аптечку!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(others, key = { it.userId }) { ally ->
                                Surface(
                                    color = SlateSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("${ally.nickname}  (Ур.${ally.level})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { onSendGiftCoins(ally.userId, 50) },
                                                enabled = !giftBusy && profile.coins >= 50,
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("50🪙", color = if (!giftBusy && profile.coins >= 50) AmberGold else TextSecondary) }
                                            OutlinedButton(
                                                onClick = { onSendGiftCoins(ally.userId, 200) },
                                                enabled = !giftBusy && profile.coins >= 200,
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("200🪙", color = if (!giftBusy && profile.coins >= 200) AmberGold else TextSecondary) }
                                            Button(
                                                onClick = { onSendGiftMedkit(ally.userId) },
                                                enabled = !giftBusy && medkitCount > 0,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("+Аптечка ($medkitCount)", style = MaterialTheme.typography.labelLarge) }
                                        }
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
private fun QuestCard(q: QuestDef, progress: Int, claimed: Boolean, claiming: Boolean, onClaim: () -> Unit) {
    val clamped = progress.coerceAtMost(q.target)
    val done = clamped >= q.target
    val border = when {
        claimed -> EmeraldHp.copy(alpha = 0.4f)
        done -> AmberGold
        else -> SlateBorder
    }
    Surface(
        color = SlateSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().border(1.5.dp, border, RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(q.title, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                Text("$clamped/${q.target}", style = MaterialTheme.typography.labelLarge, color = if (done) EmeraldHp else ElectricCyan)
            }
            LinearProgressIndicator(
                progress = { (clamped.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = if (done) EmeraldHp else AmberGold,
                trackColor = VoidBg,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Награда: +${EconomyMath.formatCoinCount(q.rewardCoins.toLong())}🪙  +${EconomyMath.formatCoinCount(q.rewardXp.toLong())} XP",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberGold,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onClaim,
                    enabled = done && !claimed && !claiming,
                    colors = ButtonDefaults.buttonColors(containerColor = if (claimed) SlateRaised else AmberGold, contentColor = VoidBg),
                    modifier = Modifier.height(48.dp).testTag("quest_claim_${q.id}")
                ) {
                    Text(
                        when {
                            claimed -> "ПОЛУЧЕНО"
                            claiming -> "ВЫДАЧА..."
                            else -> "ЗАБРАТЬ"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
