package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.PlayerProfile
import com.example.data.remote.GameRepository
import com.example.data.remote.authStateFlow
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CharacterCreatorScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MapsScreen
import com.example.ui.screens.PvpScreen
import com.example.ui.screens.QuestsAndSocialScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.PixelStrikeTheme
import com.example.ui.theme.SlateRaised
import com.example.ui.theme.VoidBg
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelStrikeTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var offlineMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(user) {
        if (user != null) offlineMode = false
    }

    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedGameHost(
                    currentUserId = user.uid,
                    displayName = user.displayName ?: "Боец",
                    isOffline = false,
                    onExitOffline = {}
                )
            }
        }
        offlineMode -> {
            key("offline_local") {
                AuthenticatedGameHost(
                    currentUserId = "offline_local",
                    displayName = "Боец",
                    isOffline = true,
                    onExitOffline = { offlineMode = false }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { offlineMode = false },
                onPlayOffline = { offlineMode = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    currentUserId: String,
    displayName: String,
    isOffline: Boolean,
    onExitOffline: () -> Unit
) {
    val viewModel: GameViewModel = viewModel(
        key = "${currentUserId}_${isOffline}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    appContext = app.applicationContext,
                    isOffline = isOffline
                )
            }
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(viewModel, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onAppForeground()
                Lifecycle.Event.ON_STOP -> viewModel.leaveCurrentPresence()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isInitializing by viewModel.isInitializing.collectAsStateWithLifecycle()
    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val profileOrNull by viewModel.profileState.collectAsStateWithLifecycle()
    val extras by viewModel.extrasState.collectAsStateWithLifecycle()
    val inventory by viewModel.inventoryState.collectAsStateWithLifecycle()
    val selectedMapId by viewModel.selectedMapId.collectAsStateWithLifecycle()
    val roomPlayers by viewModel.roomPlayersState.collectAsStateWithLifecycle()
    val roomChests by viewModel.roomChestsState.collectAsStateWithLifecycle()
    val roomBoss by viewModel.roomBossState.collectAsStateWithLifecycle()
    val roomEvents by viewModel.roomEventsState.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val incomingGifts by viewModel.incomingGiftsState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isOwner by viewModel.isOwner.collectAsStateWithLifecycle()
    val godMode by viewModel.godMode.collectAsStateWithLifecycle()
    val ownerPowers by viewModel.ownerPowers.collectAsStateWithLifecycle()
    val cameraZoom by viewModel.cameraZoom.collectAsStateWithLifecycle()
    val explorationMap by viewModel.explorationMap.collectAsStateWithLifecycle()
    val mapResetSecondsLeft by viewModel.mapResetSecondsLeft.collectAsStateWithLifecycle()
    val adminPlayers by viewModel.adminPlayers.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val adminLogsLoading by viewModel.adminLogsLoading.collectAsStateWithLifecycle()
    val adminLogsError by viewModel.adminLogsError.collectAsStateWithLifecycle()
    val adminLoading by viewModel.adminLoading.collectAsStateWithLifecycle()
    val adminError by viewModel.adminError.collectAsStateWithLifecycle()
    val inspected by viewModel.inspectedPlayer.collectAsStateWithLifecycle()
    val coinActionBusy by viewModel.coinActionBusy.collectAsStateWithLifecycle()
    val coinActionStatus by viewModel.coinActionStatus.collectAsStateWithLifecycle()
    val shopBusy by viewModel.shopBusy.collectAsStateWithLifecycle()
    val shopError by viewModel.shopError.collectAsStateWithLifecycle()
    val giftBusy by viewModel.giftBusy.collectAsStateWithLifecycle()
    val claimingQuestIds by viewModel.claimingQuestIdsFlow.collectAsStateWithLifecycle()
    val claimingGiftIds by viewModel.claimingGiftIdsFlow.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val pvpRoomCode by viewModel.activePvpRoomCode.collectAsStateWithLifecycle()
    val pvpRoom by viewModel.pvpRoomState.collectAsStateWithLifecycle()
    val pvpBotMode by viewModel.pvpInBotMode.collectAsStateWithLifecycle()
    val waitingPvpRooms by viewModel.waitingPvpRooms.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        if (!feedback.isNullOrBlank()) {
            delay(2_100L)
            viewModel.clearMessage()
        }
    }

    val profile = profileOrNull ?: PlayerProfile(userId = currentUserId, nickname = displayName.take(18))
    val medkitCount = remember(inventory) {
        inventory.filter { it.itemDefId == "medkit_s" }.sumOf { it.quantity.toInt().coerceAtLeast(0) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        if (isInitializing) {
            LoadingScreen()
        } else {
            when (screen) {
                AppScreen.MENU -> MainMenuScreen(
                    profile = profile,
                    extras = extras,
                    selectedMapId = selectedMapId,
                    onlineCount = if (isOffline) 0 else (roomPlayers.count { it.userId != currentUserId } + 1),
                    giftCount = incomingGifts.size,
                    isAdmin = isAdmin,
                    isOffline = isOffline,
                    onPlay = { viewModel.navigateTo(AppScreen.PLAY) },
                    onNavigate = { viewModel.navigateTo(it) },
                    onExitOffline = onExitOffline,
                    onSignOut = {
                        viewModel.leaveCurrentPresence()
                        Firebase.auth.signOut()
                    }
                )
                AppScreen.CREATOR -> CharacterCreatorScreen(
                    profile = profile,
                    extras = extras,
                    canGoBack = true,
                    onBack = { viewModel.navigateBackFromHub() },
                    onSave = { nick, skin, hairStyle, hairColor, outfit ->
                        viewModel.saveAppearanceAndPlay(nick, skin, hairStyle, hairColor, outfit)
                    }
                )
                AppScreen.PLAY -> GameScreen(
                    engine = viewModel.gameEngine,
                    profile = profile,
                    extras = extras,
                    currentUserId = currentUserId,
                    remotePlayers = roomPlayers,
                    remoteChests = roomChests,
                    remoteBoss = roomBoss,
                    recentEvents = roomEvents,
                    giftCount = incomingGifts.size,
                    cameraZoom = cameraZoom,
                    isAdmin = isAdmin,
                    isOffline = isOffline,
                    medkitCount = medkitCount,
                    mapResetSecondsLeft = mapResetSecondsLeft,
                    onZoomChange = { viewModel.setZoom(it) },
                    onSyncTick = { shooting, syncBoss -> viewModel.pushPresenceSnapshot(shooting, syncBoss) },
                    onUseMedkit = { viewModel.useQuickMedkit() },
                    onTriggerUlt = { viewModel.triggerHeroUlt() },
                    onSendChat = { viewModel.sendChatMessage(it) },
                    onSendPing = { label, col -> viewModel.sendQuickPing(label, col) },
                    onExitOffline = onExitOffline,
                    onNavigate = { viewModel.navigateTo(it) }
                )
                AppScreen.MAPS -> MapsScreen(
                    selectedMapId = selectedMapId,
                    explorationMap = explorationMap,
                    coins = profile.coins,
                    onBack = { viewModel.navigateBackFromHub() },
                    onSelectMap = { viewModel.switchMap(it) },
                    onResetCurrent = { viewModel.resetCurrentRoom() }
                )
                AppScreen.INVENTORY -> InventoryScreen(
                    profile = profile,
                    extras = extras,
                    items = inventory,
                    onBack = { viewModel.navigateBackFromHub() },
                    onEquip = { item, eq -> viewModel.equipOrUnequip(item, eq) },
                    onUseConsumable = { item -> viewModel.useConsumable(item) },
                    onEquipDrone = { viewModel.equipDrone(it) },
                    onEquipCosmetic = { viewModel.equipCosmetic(it) }
                )
                AppScreen.SHOP -> ShopScreen(
                    profile = profile,
                    inventory = inventory,
                    onBack = { viewModel.navigateBackFromHub() },
                    onBuyWeapon = { viewModel.buyWeapon(it) },
                    onBuyArmor = { viewModel.buyArmor(it) },
                    onBuyConsumable = { viewModel.buyConsumable(it) },
                    onBuyDrone = { viewModel.buyDrone(it) },
                    onBuyCosmetic = { viewModel.buyCosmetic(it) },
                    onUpgrade = { key, label -> viewModel.upgradeStat(key, label) },
                    shopBusy = shopBusy,
                    shopError = shopError,
                    onDismissShopError = { viewModel.clearShopError() }
                )
                AppScreen.PVP -> PvpScreen(
                    engine = viewModel.pvpEngine,
                    profile = profile,
                    activeRoomCode = pvpRoomCode,
                    activeRoom = pvpRoom,
                    isBotMode = pvpBotMode,
                    isOffline = isOffline,
                    waitingRooms = waitingPvpRooms,
                    onBackToGame = { viewModel.navigateBackFromHub() },
                    onCreateRoom = { viewModel.createFriendPvpRoom() },
                    onJoinRoom = { viewModel.joinFriendPvpRoom(it) },
                    onStartBot = { viewModel.startBotPvpDuel() },
                    onSyncTick = { viewModel.syncPvpTick(it) },
                    onRematch = { viewModel.rematchPvp() },
                    onLeaveMatch = { viewModel.leavePvpMatch() }
                )
                AppScreen.EXTRAS -> QuestsAndSocialScreen(
                    profile = profile,
                    extras = extras,
                    currentUserId = currentUserId,
                    onlinePlayers = roomPlayers,
                    leaderboard = leaderboard,
                    incomingGifts = incomingGifts,
                    questProgress = { q -> viewModel.questProgress(q, profile) },
                    onBack = { viewModel.navigateBackFromHub() },
                    onSelectClass = { viewModel.selectHeroClass(it) },
                    onClaimQuest = { viewModel.claimQuestReward(it) },
                    onRefreshLeaderboard = { viewModel.refreshLeaderboard() },
                    onSendGiftCoins = { uid, amt -> viewModel.sendGiftCoins(uid, amt) },
                    onSendGiftMedkit = { uid -> viewModel.sendGiftMedkit(uid) },
                    onClaimGift = { viewModel.claimGift(it) },
                    medkitCount = medkitCount,
                    giftBusy = giftBusy,
                    claimingQuestIds = claimingQuestIds,
                    claimingGiftIds = claimingGiftIds
                )
                AppScreen.ADMIN -> AdminPanelScreen(
                    isAdmin = isAdmin,
                    isOwner = isOwner,
                    godMode = godMode,
                    ownerPowers = ownerPowers,
                    currentUserId = currentUserId,
                    players = adminPlayers,
                    logs = adminLogs,
                    logsLoading = adminLogsLoading,
                    logsError = adminLogsError,
                    isLoading = adminLoading,
                    errorMessage = adminError,
                    inspected = inspected,
                    coinActionBusy = coinActionBusy,
                    coinActionStatus = coinActionStatus,
                    onBack = { viewModel.navigateBackFromHub() },
                    onRefresh = { viewModel.refreshAdminData() },
                    onRefreshLogs = { viewModel.refreshAdminLogs() },
                    onInspect = { viewModel.inspectPlayer(it) },
                    onCloseInspector = { viewModel.closeInspector() },
                    onAdjustCoins = { target, delta, reason -> viewModel.adminChangeCoins(target, delta, reason) },
                    onSetExactCoins = { target, exact, reason -> viewModel.adminSetExactCoins(target, exact, reason) },
                    onToggleBan = { viewModel.adminToggleBan(it) },
                    onToggleAdminRole = { target, makeAdmin -> viewModel.adminToggleAdminRole(target, makeAdmin) },
                    onToggleGodMode = { viewModel.toggleGodMode() },
                    onTogglePvpAutoAim = { viewModel.togglePvpAutoAim() },
                    onTogglePvpWallbang = { viewModel.togglePvpWallbang() },
                    onToggleNoclip = { viewModel.toggleOwnerNoclip() },
                    onToggleSuperSpeed = { viewModel.toggleOwnerSuperSpeed() },
                    onToggleRapidFire = { viewModel.toggleOwnerRapidFire() },
                    onTogglePvpOneShot = { viewModel.togglePvpOneShot() },
                    onTogglePvpGodMode = { viewModel.togglePvpGodMode() },
                    onOwnerTeleport = { viewModel.ownerTeleportToTarget() },
                    onOwnerFullHeal = { viewModel.ownerFullHeal() },
                    onOwnerGoldenBoss = { viewModel.ownerSpawnGoldenBoss() },
                    onOwnerInstantPvpWin = { viewModel.ownerInstantPvpWin() },
                    onWipeMap = { viewModel.adminWipeMap() },
                    onGiveAdminWeapon = { viewModel.adminGiveMapWipeWeapon() }
                )
            }
        }

        // Compact non-blocking top-center reward/status toast pill so it NEVER covers bottom Hub menu, Shop, Admin, or joysticks
        AnimatedVisibility(
            visible = !feedback.isNullOrBlank(),
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 60.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                color = SlateRaised.copy(alpha = 0.92f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
            ) {
                Text(
                    text = feedback.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGold,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
