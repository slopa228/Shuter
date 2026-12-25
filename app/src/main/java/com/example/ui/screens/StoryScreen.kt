package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.StoryCatalog
import com.example.data.model.StoryCheckpointDef
import com.example.data.model.StoryObjectiveType
import com.example.data.model.StoryProgress
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.TacticalCornerBrackets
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
fun StoryScreen(
    progress: StoryProgress,
    isOffline: Boolean,
    onBack: () -> Unit,
    onSaveCheckpoint: () -> Unit,
    onClaimCheckpoint: () -> Unit,
    onPlayChapterMap: (String) -> Unit,
    onResetStory: () -> Unit
) {
    BackHandler { onBack() }

    val activeChapter = StoryCatalog.activeChapter(progress)
    val activeCp = StoryCatalog.activeCheckpoint(progress)
    val isComplete = StoryCatalog.isCampaignComplete(progress)
    val totalCheckpoints = StoryCatalog.allCheckpoints.size
    val doneCount = progress.completedIds.size.coerceAtMost(totalCheckpoints)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        AtmosphericBackdrop(
            imageRes = R.drawable.img_menu_backdrop,
            contentDescription = "Сюжетная кампания PixelStrike",
            scrimColors = listOf(
                VoidBg.copy(alpha = 0.78f),
                VoidBg.copy(alpha = 0.62f),
                VoidBg.copy(alpha = 0.92f)
            ),
            emberCount = 20,
            amberAccentAlpha = 0.14f,
            cyanAccentAlpha = 0.10f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("story_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Назад",
                        tint = Color.White
                    )
                }
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "СЮЖЕТ",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AmberGold
                    )
                    Text(
                        text = "Пройдено: $doneCount / $totalCheckpoints точек сохранения",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                }
                IconButton(
                    onClick = onResetStory,
                    modifier = Modifier.testTag("story_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "Начать сюжет заново",
                        tint = TextSecondary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Saved checkpoint status banner
                item {
                    Surface(
                        color = SlateSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.2.dp, EmeraldHp.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkAdded,
                                contentDescription = "Точка сохранения",
                                tint = EmeraldHp,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isOffline) "Точка сохранения (телефон)" else "Точка сохранения (облако Firebase)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldHp
                                )
                                Text(
                                    text = progress.lastSavedLabel.ifBlank {
                                        activeCp?.title ?: "Кампания завершена"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isComplete) {
                                OutlinedButton(
                                    onClick = onSaveCheckpoint,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("story_save_checkpoint_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = "Сохранить",
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Active mission hero card
                item {
                    if (isComplete || activeChapter == null || activeCp == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(SlateRaised.copy(alpha = 0.94f), VoidBg.copy(alpha = 0.95f))
                                    )
                                )
                                .border(1.5.dp, AmberGold, RoundedCornerShape(12.dp))
                                .padding(20.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Пройдено",
                                    tint = EmeraldHp,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "КАМПАНИЯ ПРОЙДЕНА!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = AmberGold
                                )
                                Text(
                                    text = "Ты очистил все секторы и спас выживших. Можешь начать сюжет заново с первой точки сохранения.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Button(
                                    onClick = onResetStory,
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    Text("НАЧАТЬ ЗАНОВО", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    } else {
                        ActiveCheckpointCard(
                            chapterTitle = activeChapter.title,
                            cp = activeCp,
                            currentProgress = progress.currentProgress,
                            onClaim = onClaimCheckpoint,
                            onPlayMap = { onPlayChapterMap(activeCp.mapId) }
                        )
                    }
                }

                // Chapter timeline with dedicated story maps
                items(StoryCatalog.chapters, key = { it.index }) { chapter ->
                    val chapterMap = GameCatalog.mapById(chapter.mapId)
                    val chapterAccent = Color(chapterMap.accentColor)
                    val isUnlocked = progress.chapterIndex >= chapter.index || isComplete
                    val isCurrentChapter = progress.chapterIndex == chapter.index
                    Surface(
                        color = SlateSurface.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.3.dp,
                                if (isCurrentChapter) chapterAccent.copy(alpha = 0.88f)
                                else SlateBorder.copy(alpha = 0.55f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrentChapter) AmberGold else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = chapterAccent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.border(1.dp, chapterAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        text = "КАРТА СЮЖЕТА",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = chapterAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Dedicated map info banner
                            Surface(
                                color = VoidBg.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, chapterAccent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${chapterMap.name} • ${"★".repeat(chapterMap.difficulty)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = chapterAccent
                                        )
                                        Text(
                                            text = "Босс: ${chapterMap.bossName} (${chapterMap.bossMaxHp} HP) • Сундуков: ${chapterMap.chestSpawns.size}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isUnlocked) {
                                        OutlinedButton(
                                            onClick = { onPlayChapterMap(chapter.mapId) },
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("story_chapter_map_button_${chapter.index}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Играть на карте ${chapterMap.name}",
                                                tint = chapterAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "В БОЙ",
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                                color = chapterAccent
                                            )
                                        }
                                    }
                                }
                            }

                            chapter.checkpoints.forEachIndexed { cpIdx, cp ->
                                val isDone = cp.id in progress.completedIds
                                val isActive = progress.chapterIndex == chapter.index && progress.checkpointIndex == cpIdx
                                val rowAccent = when {
                                    isDone -> EmeraldHp
                                    isActive -> AmberGold
                                    else -> TextSecondary
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isActive) AmberGold.copy(alpha = 0.12f)
                                            else VoidBg.copy(alpha = 0.52f)
                                        )
                                        .border(
                                            1.dp,
                                            if (isActive) AmberGold.copy(alpha = 0.65f) else SlateBorder.copy(alpha = 0.35f),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(rowAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isDone -> Icons.Default.CheckCircle
                                                isActive -> Icons.Default.Flag
                                                else -> Icons.Default.Lock
                                            },
                                            contentDescription = null,
                                            tint = rowAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cp.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isDone || isActive) Color.White else TextSecondary,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                isDone -> "Точка сохранена ✓"
                                                isActive -> StoryCatalog.objectiveLabel(cp, progress.currentProgress)
                                                else -> "Заблокировано"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = if (isDone) EmeraldHp else TextSecondary
                                        )
                                    }
                                    Text(
                                        text = "+${cp.rewardCoins}🪙",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = if (isDone) TextSecondary else AmberGold
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(22.dp)) }
            }
        }
    }
}

@Composable
private fun ActiveCheckpointCard(
    chapterTitle: String,
    cp: StoryCheckpointDef,
    currentProgress: Int,
    onClaim: () -> Unit,
    onPlayMap: () -> Unit
) {
    val ready = cp.objectiveType == StoryObjectiveType.DIALOGUE || currentProgress >= cp.goalCount
    val ratio = if (cp.objectiveType == StoryObjectiveType.DIALOGUE) 1f
    else (currentProgress.toFloat() / cp.goalCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val mapName = GameCatalog.mapById(cp.mapId).name

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(SlateRaised.copy(alpha = 0.94f), VoidBg.copy(alpha = 0.95f))
                )
            )
            .border(1.5.dp, SlateBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
    ) {
        TacticalCornerBrackets(
            color = AmberGold.copy(alpha = 0.85f),
            cornerLengthPx = 22f,
            strokeWidthPx = 3f,
            modifier = Modifier.matchParentSize()
        )
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = EpicViolet.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.border(1.dp, EpicViolet.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                ) {
                    Text(
                        text = cp.speaker.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = EpicViolet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "+${cp.rewardCoins}🪙  +${cp.rewardXp} XP",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGold
                )
            }

            Text(
                text = "$chapterTitle • ${cp.title}",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Surface(
                color = VoidBg.copy(alpha = 0.78f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = "«${cp.dialogue}»",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(12.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = StoryCatalog.objectiveLabel(cp, currentProgress),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (ready) EmeraldHp else ElectricCyan
                )
                LinearProgressIndicator(
                    progress = { ratio },
                    color = if (ready) EmeraldHp else AmberGold,
                    trackColor = VoidBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            if (ready) {
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldHp, contentColor = VoidBg),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("story_claim_checkpoint_button")
                ) {
                    Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (cp.objectiveType == StoryObjectiveType.DIALOGUE) "СОХРАНИТЬ И ПРИНЯТЬ" else "ЗАБРАТЬ И СОХРАНИТЬ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black
                    )
                }
            } else {
                Button(
                    onClick = onPlayMap,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidBg),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("story_play_map_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "В БОЙ • $mapName",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
