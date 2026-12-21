package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import com.example.ui.screens.MapsScreen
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

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedGameHost(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Боец"
            )
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    currentUserId: String,
    displayName: String
) {
    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    appContext = app.applicationContext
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
    val godMode by viewModel.godMode.collectAsStateWithLifecycle()
    val cameraZoom by viewModel.cameraZoom.collectAsStateWithLifecycle()
    val explorationMap by viewModel.explorationMap.collectAsStateWithLifecycle()
    val adminPlayers by viewModel.adminPlayers.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val adminLoading by viewModel.adminLoading.collectAsStateWithLifecycle()
    val inspected by viewModel.inspectedPlayer.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val profile = profileOrNull ?: PlayerProfile(userId = currentUserId, nickname = displayName.take(18))
    val medkitCount = remember(inventory) {
        inventory.firstOrNull { it.itemDefId == "medkit_s" }?.quantity?.toInt() ?: 0
    }

    Scaffold(
        containerColor = VoidBg,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SlateRaised,
                    contentColor = AmberGold
                )
            }
        }
    ) { _ ->
        if (isInitializing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBg),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AmberGold)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Загрузка мира PixelStrike...", style = MaterialTheme.typography.titleMedium, color = AmberGold)
                }
            }
        } else {
            when (screen) {
                AppScreen.CREATOR -> CharacterCreatorScreen(
                    profile = profile,
                    extras = extras,
                    canGoBack = true,
                    onBack = { viewModel.navigateTo(AppScreen.PLAY) },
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
                    medkitCount = medkitCount,
                    onZoomChange = { viewModel.setZoom(it) },
                    onSyncTick = { shooting, syncBoss -> viewModel.pushPresenceSnapshot(shooting, syncBoss) },
                    onUseMedkit = { viewModel.useQuickMedkit() },
                    onTriggerUlt = { viewModel.triggerHeroUlt() },
                    onSendChat = { viewModel.sendChatMessage(it) },
                    onSendPing = { label, col -> viewModel.sendQuickPing(label, col) },
                    onNavigate = { viewModel.navigateTo(it) }
                )
                AppScreen.MAPS -> MapsScreen(
                    selectedMapId = selectedMapId,
                    explorationMap = explorationMap,
                    coins = profile.coins,
                    onBack = { viewModel.navigateTo(AppScreen.PLAY) },
                    onSelectMap = { viewModel.switchMap(it) },
                    onResetCurrent = { viewModel.resetCurrentRoom() }
                )
                AppScreen.INVENTORY -> InventoryScreen(
                    profile = profile,
                    extras = extras,
                    items = inventory,
                    onBack = { viewModel.navigateTo(AppScreen.PLAY) },
                    onEquip = { item, eq -> viewModel.equipOrUnequip(item, eq) },
                    onUseConsumable = { item -> viewModel.useConsumable(item) },
                    onEquipDrone = { viewModel.equipDrone(it) },
                    onEquipCosmetic = { viewModel.equipCosmetic(it) }
                )
                AppScreen.SHOP -> ShopScreen(
                    profile = profile,
                    inventory = inventory,
                    onBack = { viewModel.navigateTo(AppScreen.PLAY) },
                    onBuyWeapon = { viewModel.buyWeapon(it) },
                    onBuyArmor = { viewModel.buyArmor(it) },
                    onBuyConsumable = { viewModel.buyConsumable(it) },
                    onBuyDrone = { viewModel.buyDrone(it) },
                    onBuyCosmetic = { viewModel.buyCosmetic(it) },
                    onUpgrade = { key, label -> viewModel.upgradeStat(key, label) }
                )
                AppScreen.EXTRAS -> QuestsAndSocialScreen(
                    profile = profile,
                    extras = extras,
                    currentUserId = currentUserId,
                    onlinePlayers = roomPlayers,
                    leaderboard = leaderboard,
                    incomingGifts = incomingGifts,
                    questProgress = { q -> viewModel.questProgress(q, profile) },
                    onBack = { viewModel.navigateTo(AppScreen.PLAY) },
                    onSelectClass = { viewModel.selectHeroClass(it) },
                    onClaimQuest = { viewModel.claimQuestReward(it) },
                    onRefreshLeaderboard = { viewModel.refreshLeaderboard() },
                    onSendGiftCoins = { uid, amt -> viewModel.sendGiftCoins(uid, amt) },
                    onSendGiftMedkit = { uid -> viewModel.sendGiftMedkit(uid) },
                    onClaimGift = { viewModel.claimGift(it) }
                )
                AppScreen.ADMIN -> AdminPanelScreen(
                    isAdmin = isAdmin,
                    godMode = godMode,
                    currentUserId = currentUserId,
                    players = adminPlayers,
                    logs = adminLogs,
                    isLoading = adminLoading,
                    inspected = inspected,
                    onBack = { viewModel.navigateTo(AppScreen.PLAY) },
                    onRefresh = { viewModel.refreshAdminData() },
                    onInspect = { viewModel.inspectPlayer(it) },
                    onCloseInspector = { viewModel.closeInspector() },
                    onAdjustCoins = { target, delta, reason -> viewModel.adminChangeCoins(target, delta, reason) },
                    onToggleBan = { viewModel.adminToggleBan(it) },
                    onToggleAdminRole = { target, makeAdmin -> viewModel.adminToggleAdminRole(target, makeAdmin) },
                    onToggleGodMode = { viewModel.toggleGodMode() },
                    onWipeMap = { viewModel.adminWipeMap() },
                    onGiveAdminWeapon = { viewModel.adminGiveMapWipeWeapon() }
                )
            }
        }
    }
}
