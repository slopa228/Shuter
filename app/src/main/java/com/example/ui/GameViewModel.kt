package com.example.ui

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalExtrasState
import com.example.data.local.OfflineGameStore
import com.example.data.local.PlayerExtrasStore
import com.example.data.model.AdminAuditLog
import com.example.data.model.CosmeticSlot
import com.example.data.model.ExtraCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.HeroClass
import com.example.data.model.InventoryItem
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PlayerGift
import com.example.data.model.PlayerPrivateInfo
import com.example.data.model.PlayerProfile
import com.example.data.model.QuestDef
import com.example.data.model.QuestMetric
import com.example.data.model.RoomBoss
import com.example.data.model.RoomChest
import com.example.data.model.RoomEvent
import com.example.data.model.RoomPlayer
import com.example.data.remote.GameRepository
import com.example.data.remote.NetworkDiagnostics
import com.example.game.GameCallbacks
import com.example.game.GameEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

enum class AppScreen {
    MENU,
    CREATOR,
    PLAY,
    MAPS,
    INVENTORY,
    SHOP,
    PVP,
    EXTRAS,
    ADMIN
}

data class AdminPlayerDetails(
    val profile: PlayerProfile,
    val privateInfo: PlayerPrivateInfo?,
    val inventory: List<InventoryItem>,
    val isTargetAdmin: Boolean = false
)

data class CoinActionStatus(
    val isSuccess: Boolean,
    val message: String
)

data class OwnerPowersState(
    val pvpAutoAim: Boolean = false,
    val wallbang: Boolean = false,
    val noclip: Boolean = false,
    val superSpeed: Boolean = false,
    val rapidFire: Boolean = false,
    val pvpOneShot: Boolean = false,
    val pvpGodMode: Boolean = false
)

class GameViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    private val userDisplayName: String,
    appContext: Context,
    val isOffline: Boolean = false
) : ViewModel() {

    private val appCtx: Context = appContext.applicationContext
    private val offlineStore: OfflineGameStore? = if (isOffline) OfflineGameStore(appCtx) else null
    private val extrasStore = PlayerExtrasStore(appCtx, currentUserId)
    val extrasState: StateFlow<LocalExtrasState> = extrasStore.state

    private val _currentScreen = MutableStateFlow(AppScreen.MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private var returnScreen: AppScreen = AppScreen.MENU

    private val _selectedMapId = MutableStateFlow("ruins")
    val selectedMapId: StateFlow<String> = _selectedMapId.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isOwner = MutableStateFlow(false)
    val isOwner: StateFlow<Boolean> = _isOwner.asStateFlow()

    private val _godMode = MutableStateFlow(false)
    val godMode: StateFlow<Boolean> = _godMode.asStateFlow()

    private val _ownerPowers = MutableStateFlow(OwnerPowersState())
    val ownerPowers: StateFlow<OwnerPowersState> = _ownerPowers.asStateFlow()

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _adminPlayers = MutableStateFlow<List<PlayerProfile>>(emptyList())
    val adminPlayers: StateFlow<List<PlayerProfile>> = _adminPlayers.asStateFlow()

    private val _adminLogs = MutableStateFlow<List<AdminAuditLog>>(emptyList())
    val adminLogs: StateFlow<List<AdminAuditLog>> = _adminLogs.asStateFlow()

    private val _adminLoading = MutableStateFlow(false)
    val adminLoading: StateFlow<Boolean> = _adminLoading.asStateFlow()

    private val _inspectedPlayer = MutableStateFlow<AdminPlayerDetails?>(null)
    val inspectedPlayer: StateFlow<AdminPlayerDetails?> = _inspectedPlayer.asStateFlow()

    private val _coinActionBusy = MutableStateFlow(false)
    val coinActionBusy: StateFlow<Boolean> = _coinActionBusy.asStateFlow()

    private val _coinActionStatus = MutableStateFlow<CoinActionStatus?>(null)
    val coinActionStatus: StateFlow<CoinActionStatus?> = _coinActionStatus.asStateFlow()

    private val _cameraZoom = MutableStateFlow(0.95f)
    val cameraZoom: StateFlow<Float> = _cameraZoom.asStateFlow()

    private val _explorationMap = MutableStateFlow<Map<String, Int>>(emptyMap())
    val explorationMap: StateFlow<Map<String, Int>> = _explorationMap.asStateFlow()

    private val mapRestartIntervalSec = 300
    private val _mapResetSecondsLeft = MutableStateFlow(mapRestartIntervalSec)
    val mapResetSecondsLeft: StateFlow<Int> = _mapResetSecondsLeft.asStateFlow()

    // --- PVP DUEL STATE ---
    private val _activePvpRoomCode = MutableStateFlow<String?>(null)
    val activePvpRoomCode: StateFlow<String?> = _activePvpRoomCode.asStateFlow()

    private val _pvpInBotMode = MutableStateFlow(false)
    val pvpInBotMode: StateFlow<Boolean> = _pvpInBotMode.asStateFlow()

    private val _pvpRoomState = MutableStateFlow<com.example.data.model.PvpRoom?>(null)
    val pvpRoomState: StateFlow<com.example.data.model.PvpRoom?> = _pvpRoomState.asStateFlow()

    private val _waitingPvpRooms = MutableStateFlow<List<com.example.data.model.PvpRoom>>(emptyList())
    val waitingPvpRooms: StateFlow<List<com.example.data.model.PvpRoom>> = _waitingPvpRooms.asStateFlow()

    private val processedPvpHitIds = HashSet<String>()
    private var pvpRoomJob: Job? = null
    private var pvpPlayersJob: Job? = null
    private var pvpHitsJob: Job? = null
    private var pvpLobbyJob: Job? = null
    private var pvpSyncJob: Job? = null
    private var pvpShotThrottleMs = 0L

    val pvpEngine: com.example.game.PvpEngine = com.example.game.PvpEngine(
        onLocalShot = { x, y, angle ->
            val code = _activePvpRoomCode.value ?: return@PvpEngine
            if (_pvpInBotMode.value || isOffline) return@PvpEngine
            val now = SystemClock.elapsedRealtime()
            if (now - pvpShotThrottleMs < 140L) return@PvpEngine
            pvpShotThrottleMs = now
            viewModelScope.launch {
                repository.postPvpHitEvent(code, "", "SHOT", 0, x, y, angle)
            }
        },
        onLocalHitOpponent = { dmg, targetUid, killed ->
            val code = _activePvpRoomCode.value ?: return@PvpEngine
            if (_pvpInBotMode.value || isOffline) return@PvpEngine
            viewModelScope.launch {
                repository.postPvpHitEvent(
                    code, targetUid,
                    if (killed) "KILL" else "HIT",
                    dmg, pvpEngine.playerX, pvpEngine.playerY, pvpEngine.aimAngle
                )
            }
        },
        onLocalDied = {
            val code = _activePvpRoomCode.value ?: return@PvpEngine
            val room = _pvpRoomState.value ?: return@PvpEngine
            if (_pvpInBotMode.value || isOffline) return@PvpEngine
            val isHost = room.hostUid == currentUserId
            val nextHostScore = if (isHost) room.hostScore else room.hostScore + 1L
            val nextGuestScore = if (isHost) room.guestScore + 1L else room.guestScore
            val finished = nextHostScore >= room.targetScore || nextGuestScore >= room.targetScore
            viewModelScope.launch {
                repository.updatePvpScore(code, nextHostScore, nextGuestScore, if (finished) "FINISHED" else "ACTIVE")
            }
        },
        onMatchEnded = { won ->
            if (won) {
                val reward = if (_pvpInBotMode.value) 50 else 200
                if (offlineStore != null) {
                    offlineStore.grantGameplayReward(reward, 45)
                } else {
                    val p = profileState.value
                    if (p != null) viewModelScope.launch { repository.grantGameplayReward(p, reward, 45) }
                }
                showMessage("ПОБЕДА В ПвП! +${reward}🪙")
            } else {
                showMessage("Поражение — попробуй реванш!")
            }
        }
    )

    val profileState: StateFlow<PlayerProfile?> = if (offlineStore != null) {
        offlineStore.profile
    } else {
        repository.observePlayerProfile(currentUserId)
            .catch { error ->
                unwrapAndLog(error, "Не удалось загрузить профиль")
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    val inventoryState: StateFlow<List<InventoryItem>> = if (offlineStore != null) {
        offlineStore.inventory
    } else {
        repository.observeInventory(currentUserId)
            .catch { error ->
                unwrapAndLog(error, "Не удалось загрузить инвентарь")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var isInForeground = true
    private val remoteHeartbeatMap = ConcurrentHashMap<String, Pair<String, Long>>()

    private val heartbeatTickFlow = flow {
        while (true) {
            emit(Unit)
            delay(2_000L)
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val roomPlayersState: StateFlow<List<RoomPlayer>> = if (isOffline) {
        MutableStateFlow<List<RoomPlayer>>(emptyList()).asStateFlow()
    } else {
        combine(
            _selectedMapId.flatMapLatest { mapId -> repository.observeRoomPlayers(mapId) },
            heartbeatTickFlow
        ) { players, _ ->
            filterActivePlayers(players)
        }
            .catch { error ->
                unwrapAndLog(error, "Ошибка синхронизации игроков")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val roomChestsState: StateFlow<List<RoomChest>> = if (isOffline) {
        MutableStateFlow<List<RoomChest>>(emptyList()).asStateFlow()
    } else {
        _selectedMapId
            .flatMapLatest { mapId -> repository.observeRoomChests(mapId) }
            .catch { error ->
                unwrapAndLog(error, "Ошибка синхронизации сундуков")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val roomBossState: StateFlow<RoomBoss?> = if (isOffline) {
        MutableStateFlow<RoomBoss?>(null).asStateFlow()
    } else {
        _selectedMapId
            .flatMapLatest { mapId -> repository.observeRoomBoss(mapId) }
            .catch { error ->
                unwrapAndLog(error, "Ошибка синхронизации босса")
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val roomEventsState: StateFlow<List<RoomEvent>> = if (isOffline) {
        MutableStateFlow<List<RoomEvent>>(emptyList()).asStateFlow()
    } else {
        _selectedMapId
            .flatMapLatest { mapId -> repository.observeRoomEvents(mapId) }
            .catch { error ->
                unwrapAndLog(error, "Ошибка ленты событий")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val leaderboardState: StateFlow<List<LeaderboardEntry>> = if (isOffline) {
        flowOf(emptyList<LeaderboardEntry>())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        repository.observeLeaderboard()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val incomingGiftsState: StateFlow<List<PlayerGift>> = if (isOffline) {
        flowOf(emptyList<PlayerGift>())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        repository.observeIncomingGifts(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val gameEngine: GameEngine = GameEngine(
        GameCallbacks(
            onEnemyKilled = { coins, xp, _, _ ->
                extrasStore.recordKill(1)
                if (offlineStore != null) {
                    offlineStore.grantGameplayReward(coins, xp, killsDelta = 1)
                    updateExplorationProgress()
                    return@GameCallbacks
                }
                val p = profileState.value ?: return@GameCallbacks
                viewModelScope.launch {
                    repository.grantGameplayReward(p, coins, xp, killsDelta = 1)
                    updateExplorationProgress()
                }
            },
            onBossKilled = { bossName, coins, xp, x, y ->
                extrasStore.recordBossKill()
                if (offlineStore != null) {
                    offlineStore.grantGameplayReward(coins, xp, bossKillsDelta = 1)
                    showMessage("БОСС ПОВЕРЖЕН! +$coins монет")
                    return@GameCallbacks
                }
                val p = profileState.value ?: return@GameCallbacks
                viewModelScope.launch {
                    repository.grantGameplayReward(p, coins, xp, bossKillsDelta = 1)
                    repository.syncBossState(_selectedMapId.value, x, y, 0, 3, "IDLE", false)
                    repository.syncLeaderboard(p.copy(bossKills = p.bossKills + 1), extrasState.value.bestWave)
                    repository.postRoomEvent(
                        _selectedMapId.value, p.nickname, "BOSS_KILL", x, y, 0f,
                        p.equippedWeaponId, "${p.nickname} поверг босса «$bossName»! +${coins}🪙"
                    )
                    showMessage("БОСС ПОВЕРЖЕН! +$coins монет")
                }
            },
            onChestOpened = { loot ->
                extrasStore.recordChest()
                if (offlineStore != null) {
                    offlineStore.grantGameplayReward(loot.coins, loot.xp, chestsDelta = 1)
                    if (loot.itemDefId != null && loot.itemName != null && loot.itemCategory != null && loot.itemRarity != null) {
                        offlineStore.addInventoryItem(
                            itemDefId = loot.itemDefId,
                            name = loot.itemName,
                            category = loot.itemCategory,
                            rarity = loot.itemRarity,
                            damage = loot.itemDamage,
                            defense = loot.itemDefense,
                            bonusHp = loot.itemBonusHp
                        )
                    }
                    showMessage("Сундук: ${loot.summary}")
                    return@GameCallbacks
                }
                val p = profileState.value ?: return@GameCallbacks
                viewModelScope.launch {
                    repository.openRoomChest(_selectedMapId.value, loot.chestId)
                    repository.grantGameplayReward(p, loot.coins, loot.xp, chestsDelta = 1)
                    if (loot.itemDefId != null && loot.itemName != null && loot.itemCategory != null && loot.itemRarity != null) {
                        repository.addInventoryItem(
                            itemDefId = loot.itemDefId,
                            name = loot.itemName,
                            category = loot.itemCategory,
                            rarity = loot.itemRarity,
                            damage = loot.itemDamage,
                            defense = loot.itemDefense,
                            bonusHp = loot.itemBonusHp
                        )
                    }
                    repository.postRoomEvent(
                        _selectedMapId.value, p.nickname, "CHEST",
                        gameEngine.playerX, gameEngine.playerY, 0f, p.equippedWeaponId,
                        "${p.nickname} открыл сундук: ${loot.summary}"
                    )
                    showMessage("Сундук: ${loot.summary}")
                }
            },
            onPlayerShot = { x, y, angle, weaponId ->
                if (offlineStore != null) return@GameCallbacks
                val p = profileState.value ?: return@GameCallbacks
                viewModelScope.launch {
                    repository.postRoomEvent(_selectedMapId.value, p.nickname, "SHOT", x, y, angle, weaponId, "")
                }
            },
            onMapWiped = { coins, xp, kills, bossKilled, bossName, bx, by ->
                if (offlineStore != null) {
                    offlineStore.grantGameplayReward(
                        coinDelta = coins,
                        xpDelta = xp,
                        killsDelta = kills,
                        bossKillsDelta = if (bossKilled) 1 else 0
                    )
                    showMessage("КАРТА ЗАЧИЩЕНА: $kills целей • +${coins}🪙")
                    return@GameCallbacks
                }
                val p = profileState.value ?: return@GameCallbacks
                viewModelScope.launch {
                    repository.grantGameplayReward(
                        p,
                        coinDelta = coins,
                        xpDelta = xp,
                        killsDelta = kills,
                        bossKillsDelta = if (bossKilled) 1 else 0
                    )
                    if (bossKilled) {
                        repository.syncBossState(_selectedMapId.value, bx, by, 0, 3, "IDLE", false)
                        repository.postRoomEvent(
                            _selectedMapId.value, p.nickname, "BOSS_KILL", bx, by, 0f,
                            p.equippedWeaponId, "${p.nickname} стёр карту и босса «$bossName»! +${coins}🪙"
                        )
                    }
                    showMessage("КАРТА ЗАЧИЩЕНА: $kills целей • +${coins}🪙")
                }
            },
            onWaveCleared = { wave, coins, xp ->
                extrasStore.recordWaveCleared(wave)
                if (offlineStore != null) {
                    offlineStore.grantGameplayReward(coins, xp)
                    showMessage("ВОЛНА $wave ПРОЙДЕНА! +${coins}🪙")
                    return@GameCallbacks
                }
                val p = profileState.value ?: return@GameCallbacks
                viewModelScope.launch {
                    repository.grantGameplayReward(p, coins, xp)
                    repository.syncLeaderboard(p, maxOf(extrasState.value.bestWave, wave))
                    showMessage("ВОЛНА $wave ПРОЙДЕНА! +${coins}🪙")
                }
            },
            onBreakableCoins = { coins, xp ->
                if (offlineStore != null) {
                    offlineStore.grantGameplayReward(coins, xp)
                    showMessage("СЕКРЕТНЫЙ ТАЙНИК! +${coins}🪙")
                    return@GameCallbacks
                }
                val p = profileState.value ?: return@GameCallbacks
                viewModelScope.launch {
                    repository.grantGameplayReward(p, coins, xp)
                    showMessage("СЕКРЕТНЫЙ ТАЙНИК! +${coins}🪙")
                }
            }
        )
    )

    private var presenceJob: Job? = null
    private var bossSyncJob: Job? = null

    init {
        viewModelScope.launch {
            extrasStore.state.collect { ex ->
                gameEngine.heroClass = HeroClass.byId(ex.heroClassId)
                gameEngine.equippedDroneId = ex.equippedDroneId
                gameEngine.equippedWingsId = ex.equippedWingsId
                gameEngine.equippedAuraId = ex.equippedAuraId
                gameEngine.equippedTrailId = ex.equippedTrailId
            }
        }
        viewModelScope.launch {
            if (offlineStore != null) {
                val p = offlineStore.profile.value
                gameEngine.loadMap(GameCatalog.mapById(_selectedMapId.value), p)
                _currentScreen.value = if (!offlineStore.hasSavedProfile()) AppScreen.CREATOR else AppScreen.MENU
                _isInitializing.value = false
                showMessage("Офлайн-режим: прогресс сохраняется на телефоне")
                return@launch
            }
            val defaultNick = userDisplayName.ifBlank { "Боец" }.take(18)
            _isOwner.value = repository.isOwnerAccount()
            repository.ensureNetworkEnabled()
            val initRes = withTimeoutOrNull(10_000L) {
                repository.ensurePlayerExists(defaultNick)
            }
            val isNewAccount = initRes?.getOrNull() == true
            if (initRes == null) {
                // Only warn if there is a real connectivity problem, not a brief cold-start delay
                if (profileState.value == null) {
                    val diag = NetworkDiagnostics.explainFirestoreFailure(appCtx, "таймаут запуска")
                    showMessage(diag)
                }
            } else if (initRes.isFailure) {
                val err = initRes.exceptionOrNull()
                val fsCode = (err as? FirebaseFirestoreException)?.code
                if (fsCode == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    val diag = NetworkDiagnostics.explainFirestoreFailure(appCtx, err.localizedMessage)
                    showMessage(diag)
                } else {
                    showMessage("Ошибка создания профиля: ${err?.localizedMessage}")
                }
            }
            val initialProfile = profileState.value ?: PlayerProfile(userId = currentUserId, nickname = defaultNick)
            gameEngine.loadMap(GameCatalog.mapById(_selectedMapId.value), initialProfile)
            _currentScreen.value = if (isNewAccount) AppScreen.CREATOR else AppScreen.MENU
            _isInitializing.value = false

            // Background non-blocking sync so launch is fast and never triggers false "bad network" toasts
            viewModelScope.launch {
                _isAdmin.value = _isOwner.value || (withTimeoutOrNull(5_000L) { repository.checkAdminAccess() } ?: false)
                withTimeoutOrNull(6_000L) { repository.updatePrivateLoginInfo() }
                withTimeoutOrNull(6_000L) { repository.ensureRoomInitialized(_selectedMapId.value) }
                withTimeoutOrNull(5_000L) { repository.syncLeaderboard(initialProfile, extrasState.value.bestWave) }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                if (_isInitializing.value) continue
                if (!isInForeground) continue
                if (_currentScreen.value == AppScreen.PVP || _currentScreen.value == AppScreen.MENU) continue
                val next = _mapResetSecondsLeft.value - 1
                if (next == 30) {
                    _mapResetSecondsLeft.value = next
                    showMessage("Перезапуск карты через 30 сек...")
                } else if (next <= 0) {
                    _mapResetSecondsLeft.value = mapRestartIntervalSec
                    resetCurrentRoom(auto = true)
                } else {
                    _mapResetSecondsLeft.value = next
                }
            }
        }
    }

    private fun unwrapAndLog(error: Throwable, fallbackMsg: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        showMessage(fsError?.localizedMessage ?: fallbackMsg)
    }

    fun showMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    fun clearMessage() {
        _feedbackMessage.value = null
    }

    fun navigateTo(screen: AppScreen) {
        val current = _currentScreen.value
        if ((current == AppScreen.MENU || current == AppScreen.PLAY) && screen != current) {
            returnScreen = current
        }
        _currentScreen.value = screen
        if (screen == AppScreen.ADMIN && _isAdmin.value) {
            refreshAdminData()
        }
        if (screen == AppScreen.PVP) {
            startPvpLobbyObserver()
        } else {
            pvpLobbyJob?.cancel()
        }
    }

    fun navigateBackFromHub() {
        navigateTo(returnScreen)
    }

    // --- PVP DUEL ACTIONS ---
    private fun startPvpLobbyObserver() {
        if (isOffline) return
        pvpLobbyJob?.cancel()
        pvpLobbyJob = viewModelScope.launch {
            repository.observeWaitingPvpRooms().collect { rooms ->
                _waitingPvpRooms.value = rooms.filter { it.hostUid != currentUserId }
            }
        }
    }

    fun startBotPvpDuel() {
        val p = profileState.value ?: PlayerProfile(userId = currentUserId, nickname = userDisplayName)
        leavePvpMatch(silent = true)
        _pvpInBotMode.value = true
        _activePvpRoomCode.value = "BOT"
        pvpEngine.startMatch(p, host = true, botMode = true, goal = 5)
    }

    fun createFriendPvpRoom() {
        if (isOffline) {
            showMessage("Для ПвП с другом войдите через Google")
            return
        }
        val p = profileState.value ?: return
        viewModelScope.launch {
            val res = repository.createPvpRoom(p)
            if (res.isSuccess) {
                val code = res.getOrThrow()
                attachToPvpRoom(code, isHost = true, p)
                showMessage("Комната создана! Код: $code")
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка создания комнаты")
            }
        }
    }

    fun joinFriendPvpRoom(code: String) {
        if (isOffline) {
            showMessage("Для ПвП с другом войдите через Google")
            return
        }
        val p = profileState.value ?: return
        viewModelScope.launch {
            val res = repository.joinPvpRoom(code, p)
            if (res.isSuccess) {
                val room = res.getOrThrow()
                attachToPvpRoom(room.roomCode, isHost = room.hostUid == currentUserId, p)
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Не удалось войти в комнату")
            }
        }
    }

    private fun attachToPvpRoom(code: String, isHost: Boolean, profile: PlayerProfile) {
        _pvpInBotMode.value = false
        _activePvpRoomCode.value = code
        processedPvpHitIds.clear()
        pvpEngine.startMatch(profile, host = isHost, botMode = false, goal = 5)

        pvpRoomJob?.cancel()
        pvpRoomJob = viewModelScope.launch {
            repository.observePvpRoom(code).collect { room ->
                if (room == null) return@collect
                _pvpRoomState.value = room
                pvpEngine.targetScore = room.targetScore.toInt().coerceAtLeast(1)
                if (isHost) {
                    pvpEngine.localScore = room.hostScore.toInt()
                    pvpEngine.opponentScore = room.guestScore.toInt()
                } else {
                    pvpEngine.localScore = room.guestScore.toInt()
                    pvpEngine.opponentScore = room.hostScore.toInt()
                }
                if (room.status == "FINISHED" && !pvpEngine.matchFinished) {
                    pvpEngine.matchFinished = true
                    val won = pvpEngine.localScore >= pvpEngine.targetScore
                    pvpEngine.localWon = won
                    if (won) {
                        repository.grantGameplayReward(profile, 200, 45)
                        showMessage("ПОБЕДА В ПвП! +200🪙")
                    }
                }
            }
        }

        pvpPlayersJob?.cancel()
        pvpPlayersJob = viewModelScope.launch {
            repository.observePvpPlayers(code).collect { players ->
                val enemy = players.firstOrNull { it.userId != currentUserId }
                if (enemy != null) {
                    pvpEngine.applyRemoteOpponent(enemy)
                }
            }
        }

        pvpHitsJob?.cancel()
        pvpHitsJob = viewModelScope.launch {
            val joinWallMs = System.currentTimeMillis() - 1500L
            repository.observePvpHits(code).collect { hits ->
                val curProfile = profileState.value ?: profile
                for (h in hits) {
                    if (h.docId in processedPvpHitIds) continue
                    processedPvpHitIds.add(h.docId)
                    if (h.senderUid == currentUserId) continue
                    val createdMs = h.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    if (createdMs < joinWallMs) continue
                    when (h.eventType) {
                        "SHOT" -> pvpEngine.spawnRemoteShotVisual(h.shotX.toFloat(), h.shotY.toFloat(), h.shotAngle.toFloat(), pvpEngine.opponent.weaponId)
                        "HIT", "KILL" -> if (h.targetUid == currentUserId) {
                            pvpEngine.applyIncomingDamage(
                                rawDamage = h.damage.toInt(),
                                profile = curProfile,
                                allowLethal = h.eventType == "KILL" && h.damage >= 999L
                            )
                        }
                    }
                }
            }
        }
    }

    fun syncPvpTick(shooting: Boolean) {
        val code = _activePvpRoomCode.value ?: return
        if (_pvpInBotMode.value || isOffline || !isInForeground || _currentScreen.value != AppScreen.PVP) return
        val p = profileState.value ?: return
        if (pvpSyncJob?.isActive == true) return
        pvpSyncJob = viewModelScope.launch {
            repository.syncPvpPlayer(
                roomCode = code,
                profile = p,
                x = pvpEngine.playerX,
                y = pvpEngine.playerY,
                aimAngle = pvpEngine.aimAngle,
                hp = pvpEngine.hp,
                maxHp = pvpEngine.maxHp,
                armor = pvpEngine.armor,
                maxArmor = pvpEngine.maxArmor,
                shooting = shooting,
                alive = pvpEngine.alive
            )
        }
    }

    fun rematchPvp() {
        val p = profileState.value ?: PlayerProfile(userId = currentUserId, nickname = userDisplayName)
        if (_pvpInBotMode.value) {
            pvpEngine.startMatch(p, host = true, botMode = true, goal = 5)
            return
        }
        val code = _activePvpRoomCode.value ?: return
        pvpEngine.startMatch(p, host = pvpEngine.isHost, botMode = false, goal = 5)
        viewModelScope.launch {
            repository.updatePvpScore(code, 0L, 0L, "ACTIVE")
        }
    }

    fun leavePvpMatch(silent: Boolean = false) {
        val code = _activePvpRoomCode.value
        val wasBot = _pvpInBotMode.value
        val wasHost = pvpEngine.isHost
        pvpRoomJob?.cancel()
        pvpPlayersJob?.cancel()
        pvpHitsJob?.cancel()
        pvpSyncJob?.cancel()
        _activePvpRoomCode.value = null
        _pvpRoomState.value = null
        _pvpInBotMode.value = false
        if (!wasBot && code != null && !isOffline) {
            cleanupScope.launch {
                repository.leavePvpRoom(code, deleteIfHost = wasHost)
            }
        }
        if (!silent) {
            startPvpLobbyObserver()
        }
    }

    fun setZoom(zoom: Float) {
        _cameraZoom.value = zoom.coerceIn(0.22f, 1.45f)
    }

    fun updateExplorationProgress() {
        val pct = gameEngine.explorationPercent()
        _explorationMap.value = _explorationMap.value.toMutableMap().apply {
            put(_selectedMapId.value, pct)
        }
    }

    private var mapSwitchJob: Job? = null

    fun switchMap(mapId: String) {
        val oldMap = _selectedMapId.value
        val mapDef = GameCatalog.mapById(mapId)
        val profile = profileState.value ?: PlayerProfile(userId = currentUserId)
        presenceJob?.cancel()
        mapSwitchJob?.cancel()
        _mapResetSecondsLeft.value = mapRestartIntervalSec
        _selectedMapId.value = mapId
        gameEngine.loadMap(mapDef, profile)
        updateExplorationProgress()
        _currentScreen.value = AppScreen.PLAY
        showMessage("Карта: ${mapDef.name}")
        if (offlineStore != null) {
            return
        }
        mapSwitchJob = viewModelScope.launch {
            if (oldMap != mapId) {
                withTimeoutOrNull(2_000L) { repository.removePlayerPresence(oldMap) }
            }
            withTimeoutOrNull(3_000L) { repository.ensureRoomInitialized(mapId) }
            withTimeoutOrNull(2_500L) {
                repository.postRoomEvent(
                    mapId,
                    profile.nickname,
                    "JOIN",
                    mapDef.playerSpawnX,
                    mapDef.playerSpawnY,
                    0f,
                    profile.equippedWeaponId,
                    "${profile.nickname} вошёл на карту"
                )
            }
        }
    }

    fun resetCurrentRoom(auto: Boolean = false) {
        val mapId = _selectedMapId.value
        val p = offlineStore?.profile?.value ?: profileState.value ?: PlayerProfile(userId = currentUserId)
        _mapResetSecondsLeft.value = mapRestartIntervalSec
        val msg = if (auto) {
            "Карта перезапущена (таймер 5 мин): сундуки и босс обновлены!"
        } else {
            "Карта обновлена: сундуки и босс снова активны!"
        }
        gameEngine.loadMap(GameCatalog.mapById(mapId), p)
        updateExplorationProgress()
        showMessage(msg)
        if (offlineStore != null) {
            return
        }
        viewModelScope.launch {
            withTimeoutOrNull(3_500L) { repository.resetRoomChestsAndBoss(mapId) }
        }
    }

    fun saveAppearanceAndPlay(
        nickname: String,
        skinColor: String,
        hairStyle: Int,
        hairColor: String,
        outfitColor: String
    ) {
        if (offlineStore != null) {
            offlineStore.saveAppearance(nickname, skinColor, hairStyle, hairColor, outfitColor)
            showMessage("Персонаж сохранён!")
            _currentScreen.value = returnScreen
            return
        }
        viewModelScope.launch {
            val res = repository.saveAppearance(nickname, skinColor, hairStyle, hairColor, outfitColor)
            if (res.isSuccess) {
                showMessage("Персонаж сохранён!")
                _currentScreen.value = returnScreen
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка сохранения")
            }
        }
    }

    fun equipOrUnequip(item: InventoryItem, equip: Boolean) {
        if (offlineStore != null) {
            offlineStore.equipItem(item, equip)
            showMessage(if (equip) "Экипировано: ${item.name}" else "Снято: ${item.name}")
            return
        }
        viewModelScope.launch {
            val res = repository.equipItem(inventoryState.value, item, equip)
            if (res.isSuccess) {
                showMessage(if (equip) "Экипировано: ${item.name}" else "Снято: ${item.name}")
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка экипировки")
            }
        }
    }

    fun useConsumable(item: InventoryItem) {
        if (item.category != "CONSUMABLE") return
        if (offlineStore != null) {
            val res = offlineStore.consumeItem(item)
            if (res.isSuccess) {
                val def = GameCatalog.consumableById(item.itemDefId)
                val addHp = def?.healHp ?: item.bonusHp.toInt()
                val addArmor = def?.healArmor ?: item.defense.toInt()
                gameEngine.healPlayer(addHp, addArmor)
                showMessage("Использовано: ${item.name}")
            }
            return
        }
        viewModelScope.launch {
            val res = repository.consumeItem(item)
            if (res.isSuccess) {
                val def = GameCatalog.consumableById(item.itemDefId)
                val addHp = def?.healHp ?: item.bonusHp.toInt()
                val addArmor = def?.healArmor ?: item.defense.toInt()
                gameEngine.healPlayer(addHp, addArmor)
                showMessage("Использовано: ${item.name}")
            }
        }
    }

    fun useQuickMedkit() {
        val med = inventoryState.value.firstOrNull { it.itemDefId == "medkit_s" && it.quantity > 0 }
        if (med != null) {
            useConsumable(med)
        } else {
            showMessage("Нет аптечек — купите в магазине!")
        }
    }

    fun buyWeapon(weaponId: String) {
        val p = profileState.value ?: return
        val w = GameCatalog.weaponById(weaponId)
        if (offlineStore != null) {
            val res = offlineStore.buyShopItem(w.id, w.name, "WEAPON", w.rarity.name, w.damage, 0, 0, w.price)
            if (res.isSuccess) showMessage("Куплено: ${w.name}")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
            return
        }
        viewModelScope.launch {
            val res = repository.buyShopItem(p, w.id, w.name, "WEAPON", w.rarity.name, w.damage, 0, 0, w.price)
            if (res.isSuccess) showMessage("Куплено: ${w.name}")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
        }
    }

    fun buyArmor(armorId: String) {
        val p = profileState.value ?: return
        val a = GameCatalog.armorById(armorId) ?: return
        if (offlineStore != null) {
            val res = offlineStore.buyShopItem(a.id, a.name, "ARMOR", a.rarity.name, 0, a.defense, a.bonusHp, a.price)
            if (res.isSuccess) showMessage("Куплено: ${a.name}")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
            return
        }
        viewModelScope.launch {
            val res = repository.buyShopItem(p, a.id, a.name, "ARMOR", a.rarity.name, 0, a.defense, a.bonusHp, a.price)
            if (res.isSuccess) showMessage("Куплено: ${a.name}")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
        }
    }

    fun buyConsumable(consumableId: String) {
        val p = profileState.value ?: return
        val c = GameCatalog.consumableById(consumableId) ?: return
        if (offlineStore != null) {
            val res = offlineStore.buyShopItem(c.id, c.name, "CONSUMABLE", c.rarity.name, 0, c.healArmor, c.healHp, c.price)
            if (res.isSuccess) showMessage("Куплено: ${c.name}")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
            return
        }
        viewModelScope.launch {
            val res = repository.buyShopItem(p, c.id, c.name, "CONSUMABLE", c.rarity.name, 0, c.healArmor, c.healHp, c.price)
            if (res.isSuccess) showMessage("Куплено: ${c.name}")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
        }
    }

    fun upgradeStat(statKey: String, labelRu: String) {
        val p = profileState.value ?: return
        if (offlineStore != null) {
            val tier = when (statKey) {
                "hpUpgrade" -> p.hpUpgrade.toInt()
                "damageUpgrade" -> p.damageUpgrade.toInt()
                "defenseUpgrade" -> p.defenseUpgrade.toInt()
                "speedUpgrade" -> p.speedUpgrade.toInt()
                else -> 0
            }
            val res = offlineStore.buyUpgrade(statKey, GameCatalog.upgradeCost(tier))
            if (res.isSuccess) showMessage("Улучшено: $labelRu +1!")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Не хватает монет")
            return
        }
        viewModelScope.launch {
            val res = repository.buyUpgrade(p, statKey)
            if (res.isSuccess) showMessage("Улучшено: $labelRu +1!")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Не хватает монет")
        }
    }

    fun pushPresenceSnapshot(shooting: Boolean, syncBoss: Boolean) {
        if (isOffline || !isInForeground || _currentScreen.value != AppScreen.PLAY) return
        val p = profileState.value ?: return
        val mapId = _selectedMapId.value
        gameEngine.allyOnlineCount = roomPlayersState.value.count { it.userId != currentUserId }
        if (presenceJob?.isActive != true) {
            presenceJob = viewModelScope.launch {
                repository.syncPlayerPresence(
                    mapId = mapId,
                    profile = p,
                    x = gameEngine.playerX,
                    y = gameEngine.playerY,
                    aimAngle = gameEngine.aimAngle,
                    hp = gameEngine.hp,
                    maxHp = gameEngine.maxHp,
                    armor = gameEngine.armor,
                    maxArmor = gameEngine.maxArmor,
                    shooting = shooting,
                    alive = gameEngine.alive,
                    sessionKills = gameEngine.sessionKills
                )
                updateExplorationProgress()
            }
        }
        if (syncBoss && bossSyncJob?.isActive != true && !gameEngine.isSurvivalMode()) {
            val bx = gameEngine.boss.x
            val by = gameEngine.boss.y
            val bhp = gameEngine.boss.hp
            val bphase = gameEngine.boss.phase
            val bability = gameEngine.boss.ability
            val balive = gameEngine.boss.alive
            bossSyncJob = viewModelScope.launch {
                repository.syncBossState(
                    mapId = mapId,
                    x = bx,
                    y = by,
                    hp = bhp,
                    phase = bphase,
                    ability = bability,
                    alive = balive
                )
            }
        }
    }

    // --- NEW FEATURES: ULT, DRONES, COSMETICS, QUESTS, CHAT, PINGS, GIFTS ---
    fun triggerHeroUlt() {
        val p = profileState.value ?: return
        gameEngine.triggerUlt(p)
    }

    fun selectHeroClass(heroClass: HeroClass) {
        extrasStore.setHeroClass(heroClass.id)
        gameEngine.ultCooldown = 0f
        showMessage("Класс: ${heroClass.title} (${heroClass.ultName})")
    }

    fun buyDrone(droneId: String) {
        val p = profileState.value ?: return
        val d = ExtraCatalog.droneById(droneId) ?: return
        if (offlineStore != null) {
            val res = offlineStore.buyShopItem(d.id, d.name, "DRONE", d.rarity.name, d.damage, d.coinBonusPct, 0, d.price)
            if (res.isSuccess) {
                extrasStore.setDrone(d.id)
                showMessage("Куплен и активирован: ${d.name}")
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки дрона")
            }
            return
        }
        viewModelScope.launch {
            val res = repository.buyShopItem(p, d.id, d.name, "DRONE", d.rarity.name, d.damage, d.coinBonusPct, 0, d.price)
            if (res.isSuccess) {
                extrasStore.setDrone(d.id)
                showMessage("Куплен и активирован: ${d.name}")
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки дрона")
            }
        }
    }

    fun equipDrone(droneId: String) {
        extrasStore.setDrone(droneId)
        val name = ExtraCatalog.droneById(droneId)?.name ?: "Снят"
        showMessage("Дрон: $name")
    }

    fun buyCosmetic(cosmeticId: String) {
        val p = profileState.value ?: return
        val c = ExtraCatalog.cosmeticById(cosmeticId) ?: return
        if (offlineStore != null) {
            val res = offlineStore.buyShopItem(c.id, c.name, "COSMETIC", c.rarity.name, 0, 0, 0, c.price)
            if (res.isSuccess) {
                equipCosmetic(c.id)
                showMessage("Куплено: ${c.name}")
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
            }
            return
        }
        viewModelScope.launch {
            val res = repository.buyShopItem(p, c.id, c.name, "COSMETIC", c.rarity.name, 0, 0, 0, c.price)
            if (res.isSuccess) {
                equipCosmetic(c.id)
                showMessage("Куплено: ${c.name}")
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка покупки")
            }
        }
    }

    fun equipCosmetic(cosmeticId: String) {
        val c = ExtraCatalog.cosmeticById(cosmeticId) ?: return
        when (c.slot) {
            CosmeticSlot.WINGS -> extrasStore.setWings(if (extrasState.value.equippedWingsId == c.id) "" else c.id)
            CosmeticSlot.AURA -> extrasStore.setAura(if (extrasState.value.equippedAuraId == c.id) "" else c.id)
            CosmeticSlot.TRAIL -> extrasStore.setTrail(if (extrasState.value.equippedTrailId == c.id) "" else c.id)
        }
        showMessage("Стиль обновлён: ${c.name}")
    }

    fun questProgress(quest: QuestDef, profile: PlayerProfile): Int {
        val ex = extrasState.value
        return when (quest.metric) {
            QuestMetric.DAILY_KILLS -> ex.dailyKills
            QuestMetric.DAILY_CHESTS -> ex.dailyChests
            QuestMetric.DAILY_BOSSES -> ex.dailyBosses
            QuestMetric.DAILY_WAVES -> ex.dailyWaves
            QuestMetric.TOTAL_KILLS -> profile.totalKills.toInt()
            QuestMetric.TOTAL_BOSSES -> profile.bossKills.toInt()
            QuestMetric.TOTAL_CHESTS -> profile.chestsOpened.toInt()
        }
    }

    fun claimQuestReward(quest: QuestDef) {
        val p = profileState.value ?: return
        val ex = extrasState.value
        if (quest.id in ex.claimedQuestIds) return
        if (questProgress(quest, p) < quest.target) return
        extrasStore.markQuestClaimed(quest.id)
        if (offlineStore != null) {
            offlineStore.grantGameplayReward(quest.rewardCoins, quest.rewardXp)
            showMessage("Награда получена: +${quest.rewardCoins}🪙 +${quest.rewardXp} XP!")
            return
        }
        viewModelScope.launch {
            repository.grantGameplayReward(p, quest.rewardCoins, quest.rewardXp)
            showMessage("Награда получена: +${quest.rewardCoins}🪙 +${quest.rewardXp} XP!")
        }
    }

    fun sendChatMessage(text: String) {
        if (isOffline) {
            showMessage("Чат доступен только онлайн")
            return
        }
        val clean = text.trim().take(120)
        if (clean.isEmpty()) return
        val p = profileState.value ?: return
        viewModelScope.launch {
            repository.postRoomEvent(
                _selectedMapId.value, p.nickname, "CHAT",
                gameEngine.playerX, gameEngine.playerY, 0f,
                p.equippedWeaponId, "${p.nickname}: $clean"
            )
        }
    }

    fun sendQuickPing(label: String, color: Long) {
        val p = profileState.value ?: return
        gameEngine.addOrRefreshWorldPing("local_${System.currentTimeMillis()}", gameEngine.playerX, gameEngine.playerY, label, color)
        if (isOffline) {
            showMessage("Метка на карте: $label")
            return
        }
        viewModelScope.launch {
            repository.postRoomEvent(
                _selectedMapId.value, p.nickname, "PING",
                gameEngine.playerX, gameEngine.playerY, 0f,
                p.equippedWeaponId, "${p.nickname}: $label"
            )
            showMessage("Метка отправлена: $label")
        }
    }

    fun sendGiftCoins(recipientUid: String, amount: Int) {
        if (isOffline) {
            showMessage("Подарки доступны только онлайн")
            return
        }
        val p = profileState.value ?: return
        viewModelScope.launch {
            val res = repository.sendGiftCoins(p, recipientUid, amount)
            if (res.isSuccess) showMessage("Подарок отправлен: $amount🪙!")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка отправки")
        }
    }

    fun sendGiftMedkit(recipientUid: String) {
        if (isOffline) {
            showMessage("Подарки доступны только онлайн")
            return
        }
        val p = profileState.value ?: return
        val med = inventoryState.value.firstOrNull { it.itemDefId == "medkit_s" && it.quantity > 0L }
        viewModelScope.launch {
            val res = repository.sendGiftMedkit(p, recipientUid, med)
            if (res.isSuccess) showMessage("Аптечка отправлена другу!")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Нет аптечек")
        }
    }

    fun claimGift(gift: PlayerGift) {
        if (isOffline) return
        val p = profileState.value ?: return
        viewModelScope.launch {
            val res = repository.claimGift(p, gift)
            if (res.isSuccess) {
                showMessage(
                    if (gift.giftType == "COINS") "Получен подарок: +${gift.amount}🪙 от ${gift.senderNick}!"
                    else "Получена аптечка от ${gift.senderNick}!"
                )
            }
        }
    }

    fun refreshLeaderboard() {
        if (isOffline) {
            showMessage("Таблица лидеров доступна только онлайн")
            return
        }
        val p = profileState.value ?: return
        viewModelScope.launch {
            repository.syncLeaderboard(p, extrasState.value.bestWave)
            showMessage("Таблица лидеров обновлена")
        }
    }

    // --- ADMIN ACTIONS ---
    fun refreshAdminData() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _adminLoading.value = true
            val pRes = repository.adminFetchAllPlayers()
            val lRes = repository.adminFetchAuditLogs()
            if (pRes.isSuccess) _adminPlayers.value = pRes.getOrDefault(emptyList())
            else showMessage("Доступ отклонён сервером: ${pRes.exceptionOrNull()?.localizedMessage}")
            if (lRes.isSuccess) _adminLogs.value = lRes.getOrDefault(emptyList())
            _adminLoading.value = false
        }
    }

    fun inspectPlayer(player: PlayerProfile) {
        _coinActionBusy.value = false
        _coinActionStatus.value = null
        viewModelScope.launch {
            val priv = repository.adminFetchPrivateInfo(player.userId)
            val inv = repository.adminFetchPlayerInventory(player.userId)
            val isAdm = repository.adminIsUserAdmin(player.userId) ||
                priv?.email == GameRepository.BOOTSTRAP_ADMIN_EMAIL
            _inspectedPlayer.value = AdminPlayerDetails(player, priv, inv, isAdm)
        }
    }

    fun closeInspector() {
        _coinActionBusy.value = false
        _coinActionStatus.value = null
        _inspectedPlayer.value = null
    }

    fun adminChangeCoins(target: PlayerProfile, delta: Long, reason: String) {
        if (_coinActionBusy.value) return
        viewModelScope.launch {
            _coinActionBusy.value = true
            _coinActionStatus.value = null
            try {
                val res = withTimeoutOrNull(20_000L) {
                    repository.adminAdjustCoins(target, delta, reason)
                }
                if (res == null) {
                    val timeoutMsg = NetworkDiagnostics.explainFirestoreFailure(appCtx, "таймаут 20с")
                    _coinActionStatus.value = CoinActionStatus(false, timeoutMsg)
                    showMessage(timeoutMsg)
                } else if (res.isSuccess) {
                    val updatedCoins = res.getOrDefault(target.coins)
                    val targetId = target.userId.ifBlank { target.docId }
                    val actualDelta = updatedCoins - target.coins
                    val sign = if (actualDelta >= 0L) "+" else ""
                    val msg = if (actualDelta == 0L) {
                        "Баланс без изменений: $updatedCoins 🪙"
                    } else {
                        "✓ $sign$actualDelta 🪙 • Баланс: $updatedCoins 🪙"
                    }
                    _coinActionStatus.value = CoinActionStatus(true, msg)
                    showMessage("Баланс ${target.nickname}: $updatedCoins 🪙")
                    _inspectedPlayer.value = _inspectedPlayer.value?.let {
                        if (it.profile.userId == target.userId) it.copy(profile = it.profile.copy(coins = updatedCoins))
                        else it
                    }
                    _adminPlayers.value = _adminPlayers.value.map {
                        if (it.userId == targetId || it.docId == targetId) it.copy(coins = updatedCoins) else it
                    }.sortedByDescending { it.coins }
                    refreshAdminData()
                } else {
                    val rawMsg = res.exceptionOrNull()?.localizedMessage ?: "Не удалось изменить баланс"
                    val errMsg = if (rawMsg.startsWith("UNAVAILABLE:")) {
                        NetworkDiagnostics.explainFirestoreFailure(appCtx, rawMsg.removePrefix("UNAVAILABLE:"))
                    } else {
                        rawMsg
                    }
                    _coinActionStatus.value = CoinActionStatus(false, errMsg)
                    showMessage(errMsg)
                }
            } finally {
                _coinActionBusy.value = false
            }
        }
    }

    fun adminToggleBan(target: PlayerProfile) {
        viewModelScope.launch {
            val newBanned = !target.banned
            val res = repository.adminSetBanned(target, newBanned)
            if (res.isSuccess) {
                showMessage(if (newBanned) "${target.nickname} заблокирован" else "${target.nickname} разблокирован")
                _inspectedPlayer.value = _inspectedPlayer.value?.let {
                    it.copy(profile = it.profile.copy(banned = newBanned))
                }
                refreshAdminData()
            } else {
                showMessage("Ошибка изменения статуса")
            }
        }
    }

    fun adminToggleAdminRole(target: PlayerProfile, makeAdmin: Boolean) {
        viewModelScope.launch {
            if (!makeAdmin && target.userId == currentUserId) {
                showMessage("Нельзя снять права админа с самого себя")
                return@launch
            }
            val res = repository.adminSetAdminRole(target, makeAdmin)
            if (res.isSuccess) {
                showMessage(
                    if (makeAdmin) "${target.nickname} теперь администратор!"
                    else "Права админа сняты с ${target.nickname}"
                )
                _inspectedPlayer.value = _inspectedPlayer.value?.let {
                    it.copy(
                        profile = it.profile.copy(role = if (makeAdmin) "admin" else "player"),
                        isTargetAdmin = makeAdmin
                    )
                }
                refreshAdminData()
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка выдачи прав админа")
            }
        }
    }

    fun toggleGodMode() {
        if (!_isAdmin.value) return
        val next = !_godMode.value
        _godMode.value = next
        gameEngine.godMode = next
        if (next) {
            gameEngine.hp = gameEngine.maxHp
            gameEngine.armor = gameEngine.maxArmor
            gameEngine.alive = true
        }
        showMessage(if (next) "Неуязвимость ВКЛЮЧЕНА" else "Неуязвимость ВЫКЛЮЧЕНА")
    }

    private fun syncOwnerEngines(s: OwnerPowersState) {
        pvpEngine.autoAimEnabled = s.pvpAutoAim
        pvpEngine.wallbangEnabled = s.wallbang
        pvpEngine.noclipEnabled = s.noclip
        pvpEngine.superSpeedEnabled = s.superSpeed
        pvpEngine.rapidFireEnabled = s.rapidFire
        pvpEngine.oneShotEnabled = s.pvpOneShot
        pvpEngine.godModeEnabled = s.pvpGodMode
        gameEngine.ownerWallbang = s.wallbang
        gameEngine.ownerNoclip = s.noclip
        gameEngine.ownerSuperSpeed = s.superSpeed
        gameEngine.ownerRapidFire = s.rapidFire
    }

    fun togglePvpAutoAim() {
        if (!_isOwner.value) return
        val next = _ownerPowers.value.copy(pvpAutoAim = !_ownerPowers.value.pvpAutoAim)
        _ownerPowers.value = next
        syncOwnerEngines(next)
        showMessage(if (next.pvpAutoAim) "ПвП Аим: ВКЛ" else "ПвП Аим: ВЫКЛ")
    }

    fun togglePvpWallbang() {
        if (!_isOwner.value) return
        val next = _ownerPowers.value.copy(wallbang = !_ownerPowers.value.wallbang)
        _ownerPowers.value = next
        syncOwnerEngines(next)
        showMessage(if (next.wallbang) "Огонь сквозь стены: ВКЛ" else "Огонь сквозь стены: ВЫКЛ")
    }

    fun toggleOwnerNoclip() {
        if (!_isOwner.value) return
        val next = _ownerPowers.value.copy(noclip = !_ownerPowers.value.noclip)
        _ownerPowers.value = next
        syncOwnerEngines(next)
        showMessage(if (next.noclip) "Ноклип (сквозь стены): ВКЛ" else "Ноклип: ВЫКЛ")
    }

    fun toggleOwnerSuperSpeed() {
        if (!_isOwner.value) return
        val next = _ownerPowers.value.copy(superSpeed = !_ownerPowers.value.superSpeed)
        _ownerPowers.value = next
        syncOwnerEngines(next)
        showMessage(if (next.superSpeed) "Супер-скорость ×2.2: ВКЛ" else "Супер-скорость: ВЫКЛ")
    }

    fun toggleOwnerRapidFire() {
        if (!_isOwner.value) return
        val next = _ownerPowers.value.copy(rapidFire = !_ownerPowers.value.rapidFire)
        _ownerPowers.value = next
        syncOwnerEngines(next)
        showMessage(if (next.rapidFire) "Скорострел + ∞ патроны: ВКЛ" else "Скорострел: ВЫКЛ")
    }

    fun togglePvpOneShot() {
        if (!_isOwner.value) return
        val next = _ownerPowers.value.copy(pvpOneShot = !_ownerPowers.value.pvpOneShot)
        _ownerPowers.value = next
        syncOwnerEngines(next)
        showMessage(if (next.pvpOneShot) "Ваншот в ПвП: ВКЛ" else "Ваншот в ПвП: ВЫКЛ")
    }

    fun togglePvpGodMode() {
        if (!_isOwner.value) return
        val next = _ownerPowers.value.copy(pvpGodMode = !_ownerPowers.value.pvpGodMode)
        _ownerPowers.value = next
        syncOwnerEngines(next)
        showMessage(if (next.pvpGodMode) "Бессмертие в ПвП: ВКЛ" else "Бессмертие в ПвП: ВЫКЛ")
    }

    fun ownerTeleportToTarget() {
        if (!_isOwner.value) return
        if (_activePvpRoomCode.value != null) {
            if (pvpEngine.teleportToOpponent()) {
                _currentScreen.value = AppScreen.PVP
                showMessage("Телепорт к сопернику!")
            } else {
                showMessage("Соперник сейчас не на арене")
            }
        } else {
            if (gameEngine.teleportToBoss()) {
                _currentScreen.value = AppScreen.PLAY
                showMessage("Телепорт к боссу!")
            } else {
                showMessage("Босс сейчас не жив")
            }
        }
    }

    fun ownerFullHeal() {
        if (!_isOwner.value) return
        gameEngine.fullHealOwner()
        pvpEngine.fullHealOwner()
        showMessage("100% HP, броня и патроны!")
    }

    fun ownerSpawnGoldenBoss() {
        if (!_isOwner.value) return
        gameEngine.spawnGoldenBossNow()
        showMessage("Золотой босс призван на карту!")
    }

    fun ownerInstantPvpWin() {
        if (!_isOwner.value) return
        val code = _activePvpRoomCode.value
        if (code == null) {
            showMessage("Сначала зайдите в дуэль ПвП")
            return
        }
        pvpEngine.winMatchInstant()
        if (!_pvpInBotMode.value && !isOffline) {
            val room = _pvpRoomState.value ?: return
            val isHost = room.hostUid == currentUserId
            val target = room.targetScore
            val hScore = if (isHost) target else room.hostScore
            val gScore = if (isHost) room.guestScore else target
            viewModelScope.launch {
                repository.updatePvpScore(code, hScore, gScore, "FINISHED")
            }
        }
    }

    fun adminWipeMap() {
        if (!_isAdmin.value) return
        val count = gameEngine.wipeAllOnMap()
        if (count == 0) {
            showMessage("На карте сейчас нет живых врагов")
        }
    }

    fun adminGiveMapWipeWeapon() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.grantAdminWeapon(inventoryState.value)
            if (res.isSuccess) {
                showMessage("Выдано и экипировано: Жнец Карты [АДМИН]")
            } else {
                showMessage(res.exceptionOrNull()?.localizedMessage ?: "Ошибка выдачи оружия")
            }
        }
    }

    private fun filterActivePlayers(players: List<RoomPlayer>): List<RoomPlayer> {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val seenKeys = HashSet<String>(players.size)
        val result = ArrayList<RoomPlayer>(players.size)

        for (rp in players) {
            if (rp.userId == currentUserId) {
                result.add(rp)
                continue
            }
            val key = "${rp.mapId}:${rp.userId}"
            seenKeys.add(key)
            val ts = rp.updatedAt
            val tsKey = if (ts != null) "${ts.seconds}:${ts.nanoseconds}" else "null"
            val prev = remoteHeartbeatMap[key]

            val isFresh = when {
                prev == null -> {
                    val tooOldOnFirstSight = ts != null && (nowWall - ts.toDate().time) > PLAYER_INITIAL_MAX_AGE_MS
                    if (tooOldOnFirstSight) {
                        remoteHeartbeatMap[key] = tsKey to (nowElapsed - PLAYER_STALE_TIMEOUT_MS - 1L)
                        false
                    } else {
                        remoteHeartbeatMap[key] = tsKey to nowElapsed
                        true
                    }
                }
                prev.first != tsKey -> {
                    remoteHeartbeatMap[key] = tsKey to nowElapsed
                    true
                }
                else -> (nowElapsed - prev.second) < PLAYER_STALE_TIMEOUT_MS
            }
            if (isFresh) result.add(rp)
        }
        remoteHeartbeatMap.keys.retainAll(seenKeys)
        return result
    }

    fun onAppForeground() {
        isInForeground = true
        if (!isOffline) {
            viewModelScope.launch {
                repository.ensureNetworkEnabled()
            }
        }
    }

    fun leaveCurrentPresence() {
        isInForeground = false
        presenceJob?.cancel()
        bossSyncJob?.cancel()
        if (isOffline) return
        val mapId = _selectedMapId.value
        cleanupScope.launch {
            repository.removePlayerPresence(mapId)
        }
    }

    override fun onCleared() {
        leavePvpMatch(silent = true)
        leaveCurrentPresence()
        super.onCleared()
    }

    companion object {
        private const val PLAYER_STALE_TIMEOUT_MS = 6_000L
        private const val PLAYER_INITIAL_MAX_AGE_MS = 25_000L
    }
}
