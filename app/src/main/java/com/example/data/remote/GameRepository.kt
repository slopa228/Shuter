package com.example.data.remote

import com.example.data.model.AdminAuditLog
import com.example.data.model.GameCatalog
import com.example.data.model.InventoryItem
import com.example.data.model.LeaderboardEntry
import com.example.data.model.PlayerGift
import com.example.data.model.PlayerPrivateInfo
import com.example.data.model.PlayerProfile
import com.example.data.model.RoomBoss
import com.example.data.model.RoomChest
import com.example.data.model.RoomEvent
import com.example.data.model.RoomPlayer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class GameRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Требуется авторизация через Google.")

    private fun safeCatchLog(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private fun safeNickname(raw: String, fallback: String = "Боец"): String =
        raw.trim().take(20).let { if (it.length < 2) fallback else it }

    private fun parseCoinLong(raw: Any?): Long? = when (raw) {
        is Long -> raw
        is Int -> raw.toLong()
        is Double -> if (raw.isFinite()) raw.toLong() else null
        is Float -> if (raw.isFinite()) raw.toLong() else null
        is Number -> raw.toLong()
        is String -> raw.trim().replace(" ", "").toLongOrNull()
        else -> null
    }

    private suspend fun <T> withFirestoreRetry(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    try {
                        auth.currentUser?.getIdToken(true)?.await()
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                    }
                    block()
                }
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> {
                    ensureNetworkEnabled()
                    block()
                }
                else -> throw e
            }
        }
    }

    private fun explainPurchaseError(e: FirebaseFirestoreException): String = when (e.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "База отклонила покупку (PERMISSION_DENIED). Проверьте, что аккаунт не заблокирован, ник 2–20 символов и баланс от 0 до 1 000 000 000 🪙."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "Профиль игрока не найден в базе. Перезайдите в аккаунт."
        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "UNAVAILABLE:${e.localizedMessage ?: "нет связи с Firestore"}"
        else ->
            "Ошибка покупки (${e.code}): ${e.localizedMessage ?: "неизвестная ошибка"}"
    }

    // --- ADMIN VERIFICATION (mirrors firestore.rules isAdmin()) ---
    suspend fun checkAdminAccess(): Boolean {
        return try {
            val user = auth.currentUser ?: return false
            if (user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) return true
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun isOwnerAccount(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun ensureNetworkEnabled() {
        try {
            withTimeoutOrNull(2_000L) {
                db.enableNetwork().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun updatePrivateLoginInfo() {
        val uid = auth.currentUser?.uid ?: return
        try {
            val privRef = db.collection("players").document(uid).collection("private").document("account")
            val privSnap = privRef.get().await()
            val email = auth.currentUser?.email
            if (!privSnap.exists()) {
                val privMap = buildMap<String, Any> {
                    put("userId", uid)
                    if (!email.isNullOrBlank()) put("email", email.take(120))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("lastLoginAt", FieldValue.serverTimestamp())
                }
                privRef.set(privMap).await()
            } else {
                val updMap = buildMap<String, Any> {
                    if (!email.isNullOrBlank()) put("email", email.take(120))
                    put("lastLoginAt", FieldValue.serverTimestamp())
                }
                privRef.update(updMap).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    // --- PROFILE & INITIAL REGISTRATION ---
    suspend fun ensurePlayerExists(
        nickname: String,
        skinColor: String = "#F1C27D",
        hairStyle: Int = 0,
        hairColor: String = "#1F2937",
        outfitColor: String = "#00E5FF"
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val docPath = "players/$uid"
        return try {
            val docRef = db.collection("players").document(uid)
            val snap = try {
                docRef.get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    ensureNetworkEnabled()
                    docRef.get().await()
                } else {
                    throw e
                }
            }
            val isNew = !snap.exists()
            if (isNew) {
                val cleanNick = nickname.trim().take(20).let { if (it.length < 2) "Боец" else it }
                val payload = mapOf(
                    "userId" to uid,
                    "nickname" to cleanNick,
                    "skinColor" to skinColor,
                    "hairStyle" to hairStyle.coerceIn(0, 5),
                    "hairColor" to hairColor,
                    "outfitColor" to outfitColor,
                    "coins" to 250L,
                    "level" to 1L,
                    "xp" to 0L,
                    "hpUpgrade" to 0L,
                    "speedUpgrade" to 0L,
                    "damageUpgrade" to 0L,
                    "defenseUpgrade" to 0L,
                    "equippedWeaponId" to "rusty_pistol",
                    "equippedArmorId" to "cloth_vest",
                    "totalKills" to 0L,
                    "bossKills" to 0L,
                    "chestsOpened" to 0L,
                    "role" to "player",
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                // Starter weapon & armor in inventory
                addInventoryItem(
                    itemDefId = "rusty_pistol",
                    name = "Пистолет «Искра»",
                    category = "WEAPON",
                    rarity = "COMMON",
                    damage = 18,
                    defense = 0,
                    bonusHp = 0,
                    quantity = 1,
                    equipped = true
                )
                addInventoryItem(
                    itemDefId = "cloth_vest",
                    name = "Тканевый жилет",
                    category = "ARMOR",
                    rarity = "COMMON",
                    damage = 0,
                    defense = 8,
                    bonusHp = 15,
                    quantity = 1,
                    equipped = true
                )
                addInventoryItem(
                    itemDefId = "medkit_s",
                    name = "Аптечка",
                    category = "CONSUMABLE",
                    rarity = "COMMON",
                    damage = 0,
                    defense = 0,
                    bonusHp = 60,
                    quantity = 2,
                    equipped = false
                )
                // Create isolated PII doc synchronously only for brand-new accounts
                updatePrivateLoginInfo()
            }
            Result.success(isNew)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        val path = "players/$userId"
        emitAll(
            db.collection("players").document(userId)
                .snapshots()
                .map { snap -> if (snap.exists()) parsePlayerProfileSafe(snap) else null }
                .catch { error ->
                    safeCatchLog(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        val path = "players/$userId/inventory"
        emitAll(
            db.collection("players").document(userId).collection("inventory")
                .snapshots()
                .map { snap -> snap.toObjects(InventoryItem::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveAppearance(
        nickname: String,
        skinColor: String,
        hairStyle: Int,
        hairColor: String,
        outfitColor: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val cleanNick = nickname.trim().take(20)
        if (cleanNick.length < 2) return Result.failure(IllegalArgumentException("Никнейм от 2 до 20 символов"))
        val path = "players/$uid"
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "nickname" to cleanNick,
                    "skinColor" to skinColor,
                    "hairStyle" to hairStyle.coerceIn(0, 5),
                    "hairColor" to hairColor,
                    "outfitColor" to outfitColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addInventoryItem(
        itemDefId: String,
        name: String,
        category: String,
        rarity: String,
        damage: Int,
        defense: Int,
        bonusHp: Int,
        quantity: Int = 1,
        equipped: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val colPath = "players/$uid/inventory"
        return try {
            ensureNetworkEnabled()
            val colRef = db.collection("players").document(uid).collection("inventory")
            withFirestoreRetry {
                val existingQuery = colRef.whereEqualTo("itemDefId", itemDefId).get().await()
                if (!existingQuery.isEmpty) {
                    val doc = existingQuery.documents.first()
                    val curQty = (parseCoinLong(doc.get("quantity")) ?: 1L).coerceAtLeast(0L)
                    doc.reference.update(
                        mapOf(
                            "quantity" to (curQty + quantity).coerceAtMost(999L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val newDocId = "item_${itemDefId}_${UUID.randomUUID().toString().take(6)}"
                    val payload = mapOf(
                        "userId" to uid,
                        "itemDefId" to itemDefId,
                        "name" to name.take(60),
                        "category" to category,
                        "rarity" to rarity,
                        "damage" to damage.coerceIn(0, 500).toLong(),
                        "defense" to defense.coerceIn(0, 200).toLong(),
                        "bonusHp" to bonusHp.coerceIn(0, 500).toLong(),
                        "quantity" to quantity.coerceIn(1, 999).toLong(),
                        "equipped" to equipped,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    colRef.document(newDocId).set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(IllegalStateException(explainPurchaseError(e), e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun equipItem(
        currentInventory: List<InventoryItem>,
        item: InventoryItem,
        equip: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        if (item.docId.isBlank()) {
            return Result.failure(IllegalStateException("Некорректный ID предмета"))
        }
        return try {
            ensureNetworkEnabled()
            val playerRef = db.collection("players").document(uid)
            val invCol = playerRef.collection("inventory")

            val targetField: String
            val targetValue: String
            val fallbackStarterDoc = if (item.category == "WEAPON" && !equip) {
                currentInventory.firstOrNull { it.category == "WEAPON" && it.itemDefId == "rusty_pistol" && it.docId.isNotBlank() }
            } else {
                null
            }

            if (item.category == "WEAPON") {
                targetField = "equippedWeaponId"
                targetValue = if (equip) item.itemDefId else "rusty_pistol"
            } else if (item.category == "ARMOR") {
                targetField = "equippedArmorId"
                targetValue = if (equip) item.itemDefId else ""
            } else {
                return Result.success(Unit)
            }

            try {
                val batch = db.batch()
                currentInventory
                    .filter { it.category == item.category && it.docId.isNotBlank() && it.docId != item.docId && it.docId != fallbackStarterDoc?.docId && it.equipped }
                    .forEach {
                        batch.update(invCol.document(it.docId), mapOf("equipped" to false, "updatedAt" to FieldValue.serverTimestamp()))
                    }
                batch.update(invCol.document(item.docId), mapOf("equipped" to equip, "updatedAt" to FieldValue.serverTimestamp()))
                if (fallbackStarterDoc != null && fallbackStarterDoc.docId != item.docId) {
                    batch.update(invCol.document(fallbackStarterDoc.docId), mapOf("equipped" to true, "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.update(playerRef, mapOf(targetField to targetValue, "updatedAt" to FieldValue.serverTimestamp()))
                batch.commit().await()
            } catch (batchErr: FirebaseFirestoreException) {
                if (batchErr.code == FirebaseFirestoreException.Code.NOT_FOUND ||
                    batchErr.code == FirebaseFirestoreException.Code.INVALID_ARGUMENT
                ) {
                    // Fallback if a stale inventory item broke the batch: update profile & target item directly
                    playerRef.update(mapOf(targetField to targetValue, "updatedAt" to FieldValue.serverTimestamp())).await()
                    try {
                        invCol.document(item.docId)
                            .update(mapOf("equipped" to equip, "updatedAt" to FieldValue.serverTimestamp())).await()
                    } catch (_: Exception) {
                    }
                } else {
                    throw batchErr
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$uid/inventory")
            Result.failure(e)
        }
    }

    suspend fun consumeItem(item: InventoryItem): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        if (item.docId.isBlank()) {
            return Result.failure(IllegalStateException("Некорректный ID предмета"))
        }
        val docRef = db.collection("players").document(uid).collection("inventory").document(item.docId)
        return try {
            ensureNetworkEnabled()
            val action: suspend () -> Unit = {
                if (item.quantity <= 1L) {
                    docRef.delete().await()
                } else {
                    docRef.update(
                        mapOf("quantity" to (item.quantity - 1L).coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
            try {
                action()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    ensureNetworkEnabled()
                    action()
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun buyShopItem(
        currentProfile: PlayerProfile,
        itemDefId: String,
        name: String,
        category: String,
        rarity: String,
        damage: Int,
        defense: Int,
        bonusHp: Int,
        price: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован — войдите через Google."))
        if (price < 0) return Result.failure(IllegalArgumentException("Некорректная цена товара"))
        return try {
            ensureNetworkEnabled()
            val playerRef = db.collection("players").document(uid)
            val invCol = playerRef.collection("inventory")

            val existingSnap = withFirestoreRetry {
                try {
                    invCol.whereEqualTo("itemDefId", itemDefId).get(Source.SERVER).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                        invCol.whereEqualTo("itemDefId", itemDefId).get(Source.DEFAULT).await()
                    } else {
                        throw e
                    }
                }
            }
            val existingRef = existingSnap.documents.firstOrNull()?.reference
            if (category != "CONSUMABLE" && existingRef != null) {
                return Result.failure(IllegalStateException("Предмет уже есть в инвентаре"))
            }

            withFirestoreRetry {
                db.runTransaction { tx ->
                    val pSnap = tx.get(playerRef)
                    val invSnap = existingRef?.let { tx.get(it) }
                    if (!pSnap.exists()) {
                        throw IllegalStateException("Профиль игрока не найден в базе. Перезайдите в аккаунт.")
                    }
                    if (pSnap.getBoolean("banned") == true) {
                        throw IllegalStateException("Аккаунт заблокирован — покупки недоступны.")
                    }
                    val serverCoins = parseCoinLong(pSnap.get("coins"))
                        ?: throw IllegalStateException("Поле coins в базе имеет неверный формат (нужно целое число).")
                    if (serverCoins > MAX_COINS) {
                        throw IllegalStateException("На балансе больше 1 000 000 000 🪙 — уменьшите значение в базе или админ-панели.")
                    }
                    if (serverCoins < price.toLong()) {
                        throw IllegalStateException("Недостаточно монет (на сервере: $serverCoins 🪙, нужно: $price 🪙).")
                    }
                    if (category != "CONSUMABLE" && invSnap?.exists() == true) {
                        throw IllegalStateException("Предмет уже есть в инвентаре")
                    }
                    val nextCoins = (serverCoins - price.toLong()).coerceAtLeast(0L)

                    tx.update(
                        playerRef,
                        mapOf(
                            "coins" to nextCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (invSnap != null && invSnap.exists()) {
                        val curQty = (parseCoinLong(invSnap.get("quantity")) ?: 1L).coerceAtLeast(0L)
                        if (curQty >= 999L) {
                            throw IllegalStateException("Максимум 999 шт. этого предмета в инвентаре.")
                        }
                        tx.update(
                            invSnap.reference,
                            mapOf(
                                "quantity" to (curQty + 1L).coerceAtMost(999L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val newDocId = "item_${itemDefId}_${UUID.randomUUID().toString().take(6)}"
                        val payload = mapOf(
                            "userId" to uid,
                            "itemDefId" to itemDefId,
                            "name" to name.take(60),
                            "category" to category,
                            "rarity" to rarity,
                            "damage" to damage.coerceIn(0, 500).toLong(),
                            "defense" to defense.coerceIn(0, 200).toLong(),
                            "bonusHp" to bonusHp.coerceIn(0, 500).toLong(),
                            "quantity" to 1L,
                            "equipped" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        tx.set(invCol.document(newDocId), payload)
                    }
                    nextCoins
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
            Result.failure(IllegalStateException(explainPurchaseError(e), e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.UPDATE, "players/$uid")
                Result.failure(IllegalStateException(explainPurchaseError(causeFs), causeFs))
            } else {
                handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
                Result.failure(e)
            }
        }
    }

    suspend fun buyUpgrade(profile: PlayerProfile, stat: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован — войдите через Google."))
        if (stat !in setOf("hpUpgrade", "speedUpgrade", "damageUpgrade", "defenseUpgrade")) {
            return Result.failure(IllegalArgumentException("Неизвестный параметр"))
        }
        return try {
            ensureNetworkEnabled()
            val playerRef = db.collection("players").document(uid)
            withFirestoreRetry {
                db.runTransaction { tx ->
                    val pSnap = tx.get(playerRef)
                    if (!pSnap.exists()) {
                        throw IllegalStateException("Профиль игрока не найден в базе. Перезайдите в аккаунт.")
                    }
                    if (pSnap.getBoolean("banned") == true) {
                        throw IllegalStateException("Аккаунт заблокирован — улучшения недоступны.")
                    }
                    val serverCoins = parseCoinLong(pSnap.get("coins"))
                        ?: throw IllegalStateException("Поле coins в базе имеет неверный формат (нужно целое число).")
                    if (serverCoins > MAX_COINS) {
                        throw IllegalStateException("На балансе больше 1 000 000 000 🪙 — уменьшите значение в базе или админ-панели.")
                    }
                    val currentTier = (parseCoinLong(pSnap.get(stat)) ?: 0L).toInt().coerceIn(0, 10)
                    if (currentTier >= 10) {
                        throw IllegalStateException("Достигнут максимальный уровень (10/10).")
                    }
                    val cost = GameCatalog.upgradeCost(currentTier).toLong()
                    if (serverCoins < cost) {
                        throw IllegalStateException("Недостаточно монет (на сервере: $serverCoins 🪙, нужно: $cost 🪙).")
                    }
                    tx.update(
                        playerRef,
                        mapOf(
                            "coins" to (serverCoins - cost).coerceAtLeast(0L),
                            stat to (currentTier + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    currentTier + 1L
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
            Result.failure(IllegalStateException(explainPurchaseError(e), e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.UPDATE, "players/$uid")
                Result.failure(IllegalStateException(explainPurchaseError(causeFs), causeFs))
            } else {
                handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
                Result.failure(e)
            }
        }
    }

    suspend fun grantGameplayReward(
        profile: PlayerProfile,
        coinDelta: Int,
        xpDelta: Int,
        killsDelta: Int = 0,
        bossKillsDelta: Int = 0,
        chestsDelta: Int = 0
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val boundedCoins = coinDelta.coerceIn(0, 5000).toLong()
        val nextCoins = (profile.coins.coerceIn(0L, MAX_COINS) + boundedCoins).coerceIn(0L, MAX_COINS)
        val newXp = (profile.xp.coerceAtLeast(0L) + xpDelta.coerceAtLeast(0).toLong()).coerceIn(0L, 100_000_000L)
        val newLevel = (1L + newXp / 200L).coerceAtMost(999L)
        return try {
            db.collection("players").document(uid).update(
                mapOf(
                    "coins" to nextCoins,
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalKills" to (profile.totalKills + killsDelta),
                    "bossKills" to (profile.bossKills + bossKillsDelta),
                    "chestsOpened" to (profile.chestsOpened + chestsDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
            Result.failure(e)
        }
    }

    // --- REAL-TIME MULTIPLAYER ROOM SYNC ---
    suspend fun ensureRoomInitialized(mapId: String): Result<Unit> {
        val mapDef = GameCatalog.mapById(mapId)
        return try {
            val roomRef = db.collection("rooms").document(mapId)
            val chestsRef = roomRef.collection("chests")
            val existingChests = chestsRef.whereEqualTo("mapId", mapId).get().await()
            val existingIds = existingChests.documents.map { it.id }.toSet()
            val missingSpawns = mapDef.chestSpawns.filter { it.id !in existingIds }
            if (missingSpawns.isNotEmpty()) {
                val batch = db.batch()
                missingSpawns.forEach { spawn ->
                    batch.set(
                        chestsRef.document(spawn.id),
                        mapOf(
                            "mapId" to mapId,
                            "x" to spawn.x.toDouble(),
                            "y" to spawn.y.toDouble(),
                            "tier" to spawn.tier,
                            "opened" to false,
                            "openedBy" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            val bossRef = roomRef.collection("boss").document("main")
            val bossSnap = bossRef.get().await()
            if (!bossSnap.exists()) {
                bossRef.set(
                    mapOf(
                        "mapId" to mapId,
                        "bossType" to mapDef.bossType,
                        "name" to mapDef.bossName,
                        "x" to mapDef.bossSpawnX.toDouble(),
                        "y" to mapDef.bossSpawnY.toDouble(),
                        "hp" to mapDef.bossMaxHp.toLong(),
                        "maxHp" to mapDef.bossMaxHp.toLong(),
                        "phase" to 1L,
                        "ability" to "IDLE",
                        "alive" to true,
                        "lastAttackerUid" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rooms/$mapId")
            Result.failure(e)
        }
    }

    suspend fun resetRoomChestsAndBoss(mapId: String): Result<Boolean> {
        val mapDef = GameCatalog.mapById(mapId)
        return try {
            val roomRef = db.collection("rooms").document(mapId)
            val chestsRef = roomRef.collection("chests")
            val chestSnap = chestsRef.whereEqualTo("mapId", mapId).get(Source.SERVER).await()
            val bossRef = roomRef.collection("boss").document("main")
            val bossSnap = bossRef.get(Source.SERVER).await()

            val batch = db.batch()
            var hasChanges = false
            val existingChestIds = mutableSetOf<String>()
            chestSnap.documents.forEach { doc ->
                existingChestIds.add(doc.id)
                val opened = doc.getBoolean("opened") == true
                if (opened) {
                    batch.update(
                        chestsRef.document(doc.id),
                        mapOf(
                            "opened" to false,
                            "openedBy" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    hasChanges = true
                }
            }
            mapDef.chestSpawns.filter { it.id !in existingChestIds }.forEach { spawn ->
                batch.set(
                    chestsRef.document(spawn.id),
                    mapOf(
                        "mapId" to mapId,
                        "x" to spawn.x.toDouble(),
                        "y" to spawn.y.toDouble(),
                        "tier" to spawn.tier,
                        "opened" to false,
                        "openedBy" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                hasChanges = true
            }
            if (!bossSnap.exists()) {
                batch.set(
                    bossRef,
                    mapOf(
                        "mapId" to mapId,
                        "bossType" to mapDef.bossType,
                        "name" to mapDef.bossName,
                        "x" to mapDef.bossSpawnX.toDouble(),
                        "y" to mapDef.bossSpawnY.toDouble(),
                        "hp" to mapDef.bossMaxHp.toLong(),
                        "maxHp" to mapDef.bossMaxHp.toLong(),
                        "phase" to 1L,
                        "ability" to "IDLE",
                        "alive" to true,
                        "lastAttackerUid" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                hasChanges = true
            } else {
                val alive = bossSnap.getBoolean("alive") ?: true
                val hp = bossSnap.getLong("hp") ?: mapDef.bossMaxHp.toLong()
                if (!alive || hp < mapDef.bossMaxHp.toLong()) {
                    batch.update(
                        bossRef,
                        mapOf(
                            "x" to mapDef.bossSpawnX.toDouble(),
                            "y" to mapDef.bossSpawnY.toDouble(),
                            "hp" to mapDef.bossMaxHp.toLong(),
                            "phase" to 1L,
                            "ability" to "IDLE",
                            "alive" to true,
                            "lastAttackerUid" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    hasChanges = true
                }
            }
            if (hasChanges) {
                batch.commit().await()
            }
            Result.success(hasChanges)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$mapId")
            Result.failure(e)
        }
    }

    /**
     * Checks live players on the server for [mapId]. If nobody else (fresh within
     * [staleThresholdMs]) is currently inside the room, automatically refreshes
     * opened chests and respawns/heals the boss so the empty map stays fresh.
     */
    suspend fun resetRoomIfEmpty(
        mapId: String,
        staleThresholdMs: Long = 45_000L
    ): Result<Boolean> {
        val myUid = auth.currentUser?.uid
        return try {
            val playersSnap = db.collection("rooms").document(mapId).collection("players")
                .whereEqualTo("mapId", mapId)
                .get(Source.SERVER)
                .await()
            val nowMs = System.currentTimeMillis()
            val hasOtherActivePlayer = playersSnap.documents.any { doc ->
                val uid = doc.getString("userId") ?: doc.id
                if (myUid != null && uid == myUid) return@any false
                val tsMs = doc.getTimestamp("updatedAt", ServerTimestampBehavior.ESTIMATE)
                    ?.toDate()?.time
                tsMs == null || (nowMs - tsMs) < staleThresholdMs
            }
            if (hasOtherActivePlayer) {
                Result.success(false)
            } else {
                resetRoomChestsAndBoss(mapId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "rooms/$mapId/players")
            Result.failure(e)
        }
    }

    fun observeRoomPlayers(mapId: String): Flow<List<RoomPlayer>> = flow {
        val uid = requireUserId()
        val path = "rooms/$mapId/players"
        emitAll(
            db.collection("rooms").document(mapId).collection("players")
                .whereEqualTo("mapId", mapId)
                .snapshots()
                .map { snap -> snap.toObjects(RoomPlayer::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomChests(mapId: String): Flow<List<RoomChest>> = flow {
        val uid = requireUserId()
        val path = "rooms/$mapId/chests"
        emitAll(
            db.collection("rooms").document(mapId).collection("chests")
                .whereEqualTo("mapId", mapId)
                .snapshots()
                .map { snap -> snap.toObjects(RoomChest::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomBoss(mapId: String): Flow<RoomBoss?> = flow {
        val uid = requireUserId()
        val path = "rooms/$mapId/boss/main"
        emitAll(
            db.collection("rooms").document(mapId).collection("boss").document("main")
                .snapshots()
                .map { snap -> snap.toObject(RoomBoss::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    safeCatchLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomEvents(mapId: String): Flow<List<RoomEvent>> = flow {
        val uid = requireUserId()
        val path = "rooms/$mapId/events"
        emitAll(
            db.collection("rooms").document(mapId).collection("events")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(35)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun syncPlayerPresence(
        mapId: String,
        profile: PlayerProfile,
        x: Float,
        y: Float,
        aimAngle: Float,
        hp: Int,
        maxHp: Int,
        armor: Int,
        maxArmor: Int,
        shooting: Boolean,
        alive: Boolean,
        sessionKills: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val docRef = db.collection("rooms").document(mapId).collection("players").document(uid)
        val payload = mapOf(
            "userId" to uid,
            "mapId" to mapId,
            "nickname" to safeNickname(profile.nickname),
            "x" to x.toDouble().coerceIn(0.0, 4000.0),
            "y" to y.toDouble().coerceIn(0.0, 4000.0),
            "aimAngle" to aimAngle.toDouble().coerceIn(-10.0, 10.0),
            "hp" to hp.coerceIn(0, 2000).toLong(),
            "maxHp" to maxHp.coerceIn(1, 2000).toLong(),
            "armor" to armor.coerceIn(0, 1000).toLong(),
            "maxArmor" to maxArmor.coerceIn(0, 1000).toLong(),
            "weaponId" to profile.equippedWeaponId,
            "skinColor" to profile.skinColor,
            "hairStyle" to profile.hairStyle.toLong(),
            "hairColor" to profile.hairColor,
            "outfitColor" to profile.outfitColor,
            "shooting" to shooting,
            "alive" to alive,
            "level" to profile.level,
            "kills" to sessionKills.toLong(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun removePlayerPresence(mapId: String) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("rooms").document(mapId).collection("players").document(uid).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Safe cleanup during disconnect
        }
    }

    suspend fun openRoomChest(mapId: String, chestId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val ref = db.collection("rooms").document(mapId).collection("chests").document(chestId)
        return try {
            ref.update(
                mapOf(
                    "opened" to true,
                    "openedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun syncBossState(
        mapId: String,
        x: Float,
        y: Float,
        hp: Int,
        phase: Int,
        ability: String,
        alive: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val ref = db.collection("rooms").document(mapId).collection("boss").document("main")
        return try {
            ref.update(
                mapOf(
                    "x" to x.toDouble().coerceIn(0.0, 4000.0),
                    "y" to y.toDouble().coerceIn(0.0, 4000.0),
                    "hp" to hp.coerceIn(0, 25000).toLong(),
                    "phase" to phase.coerceIn(1, 3).toLong(),
                    "ability" to ability,
                    "alive" to alive,
                    "lastAttackerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun postRoomEvent(
        mapId: String,
        nickname: String,
        eventType: String,
        x: Float,
        y: Float,
        angle: Float,
        weaponId: String,
        message: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val id = "ev_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
        val ref = db.collection("rooms").document(mapId).collection("events").document(id)
        return try {
            ref.set(
                mapOf(
                    "mapId" to mapId,
                    "userId" to uid,
                    "nickname" to safeNickname(nickname),
                    "eventType" to eventType,
                    "x" to x.toDouble().coerceIn(0.0, 4000.0),
                    "y" to y.toDouble().coerceIn(0.0, 4000.0),
                    "angle" to angle.toDouble().coerceIn(-10.0, 10.0),
                    "weaponId" to weaponId.take(64),
                    "message" to message.take(140),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- ADMIN PANEL OPERATIONS (SERVER-VERIFIED VIA firestore.rules) ---
    private fun parsePlayerProfileSafe(doc: com.google.firebase.firestore.DocumentSnapshot): PlayerProfile? {
        return try {
            doc.toObject(PlayerProfile::class.java, ServerTimestampBehavior.ESTIMATE)
        } catch (_: Exception) {
            try {
                val rawCoins = doc.get("coins")
                val safeCoins = when (rawCoins) {
                    is Number -> rawCoins.toLong()
                    is String -> rawCoins.filter { it.isDigit() || it == '-' }.toLongOrNull() ?: 0L
                    else -> 0L
                }.coerceIn(0L, MAX_COINS)
                PlayerProfile(
                    docId = doc.id,
                    userId = doc.getString("userId").orEmpty().ifBlank { doc.id },
                    nickname = doc.getString("nickname").orEmpty().ifBlank { "Боец" },
                    skinColor = doc.getString("skinColor") ?: "#F1C27D",
                    hairStyle = (doc.get("hairStyle") as? Number)?.toInt() ?: 0,
                    hairColor = doc.getString("hairColor") ?: "#1F2937",
                    outfitColor = doc.getString("outfitColor") ?: "#00E5FF",
                    coins = safeCoins,
                    level = (doc.get("level") as? Number)?.toLong() ?: 1L,
                    xp = (doc.get("xp") as? Number)?.toLong() ?: 0L,
                    hpUpgrade = (doc.get("hpUpgrade") as? Number)?.toLong() ?: 0L,
                    speedUpgrade = (doc.get("speedUpgrade") as? Number)?.toLong() ?: 0L,
                    damageUpgrade = (doc.get("damageUpgrade") as? Number)?.toLong() ?: 0L,
                    defenseUpgrade = (doc.get("defenseUpgrade") as? Number)?.toLong() ?: 0L,
                    equippedWeaponId = doc.getString("equippedWeaponId") ?: "rusty_pistol",
                    equippedArmorId = doc.getString("equippedArmorId") ?: "cloth_vest",
                    totalKills = (doc.get("totalKills") as? Number)?.toLong() ?: 0L,
                    bossKills = (doc.get("bossKills") as? Number)?.toLong() ?: 0L,
                    chestsOpened = (doc.get("chestsOpened") as? Number)?.toLong() ?: 0L,
                    role = doc.getString("role") ?: "player",
                    banned = doc.getBoolean("banned") ?: false,
                    createdAt = doc.getTimestamp("createdAt"),
                    updatedAt = doc.getTimestamp("updatedAt")
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    fun observeAllPlayers(): Flow<List<PlayerProfile>> = flow {
        emitAll(
            db.collection("players")
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parsePlayerProfileSafe(it) }
                        .sortedByDescending { it.coins }
                }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, "players", null)
                    throw error
                }
        )
    }

    suspend fun adminFetchPlayerProfileServer(targetUserId: String): PlayerProfile? {
        return try {
            val snap = db.collection("players").document(targetUserId).get(Source.SERVER).await()
            if (snap.exists()) parsePlayerProfileSafe(snap) else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun adminFetchAllPlayers(): Result<List<PlayerProfile>> {
        return try {
            val snap = try {
                db.collection("players").get(Source.SERVER).await()
            } catch (e: FirebaseFirestoreException) {
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                        try {
                            auth.currentUser?.getIdToken(true)?.await()
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                        }
                        db.collection("players").get(Source.SERVER).await()
                    }
                    FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> {
                        ensureNetworkEnabled()
                        db.collection("players").get(Source.SERVER).await()
                    }
                    else -> throw e
                }
            }
            val list = snap.documents
                .mapNotNull { parsePlayerProfileSafe(it) }
                .sortedByDescending { it.coins }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "players")
            Result.failure(e)
        }
    }

    suspend fun adminFetchCachedPlayers(): List<PlayerProfile> {
        return try {
            db.collection("players").get(Source.CACHE).await()
                .documents
                .mapNotNull { parsePlayerProfileSafe(it) }
                .sortedByDescending { it.coins }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun adminFetchPrivateInfo(targetUserId: String): PlayerPrivateInfo? {
        return try {
            db.collection("players").document(targetUserId)
                .collection("private").document("account")
                .get().await()
                .toObject(PlayerPrivateInfo::class.java, ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun adminFetchPlayerInventory(targetUserId: String): List<InventoryItem> {
        return try {
            db.collection("players").document(targetUserId)
                .collection("inventory")
                .get().await()
                .toObjects(InventoryItem::class.java, ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseAuditLogSafe(doc: com.google.firebase.firestore.DocumentSnapshot): AdminAuditLog? {
        return try {
            val rawDelta = doc.get("deltaCoins")
            val safeDelta = when (rawDelta) {
                is Number -> rawDelta.toLong()
                is String -> rawDelta.filter { it.isDigit() || it == '-' }.toLongOrNull() ?: 0L
                else -> 0L
            }
            AdminAuditLog(
                docId = doc.id,
                adminUid = doc.getString("adminUid").orEmpty(),
                targetUserId = doc.getString("targetUserId").orEmpty(),
                targetNickname = doc.getString("targetNickname").orEmpty().ifBlank { "Игрок" },
                deltaCoins = safeDelta,
                reason = doc.getString("reason").orEmpty().ifBlank { "Операция администратора" },
                createdAt = doc.getTimestamp("createdAt", ServerTimestampBehavior.ESTIMATE)
            )
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun writeAdminAuditLog(
        adminUid: String,
        targetUserId: String,
        targetNickname: String,
        deltaCoins: Long,
        reason: String
    ) {
        val logId = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val safeReason = reason.trim().take(120).ifBlank { "Операция администратора" }
        val payload = mapOf(
            "adminUid" to adminUid,
            "targetUserId" to targetUserId.ifBlank { adminUid },
            "targetNickname" to targetNickname.trim().take(30).ifBlank { "Игрок" },
            "deltaCoins" to deltaCoins.coerceIn(-MAX_COINS, MAX_COINS),
            "reason" to safeReason,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val ref = db.collection("admin_logs").document(logId)
        try {
            withTimeoutOrNull(6_000L) {
                try {
                    ref.set(payload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        auth.currentUser?.getIdToken(true)?.await()
                        ref.set(payload).await()
                    } else {
                        throw e
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "admin_logs")
        }
    }

    fun observeAdminAuditLogs(): Flow<List<AdminAuditLog>> = flow {
        emitAll(
            db.collection("admin_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { parseAuditLogSafe(it) }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, "admin_logs", null)
                    throw error
                }
        )
    }

    suspend fun adminFetchAuditLogs(): Result<List<AdminAuditLog>> {
        return try {
            var snap = try {
                db.collection("admin_logs")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .await()
            } catch (e: FirebaseFirestoreException) {
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                        auth.currentUser?.getIdToken(true)?.await()
                        db.collection("admin_logs")
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(50)
                            .get(Source.SERVER)
                            .await()
                    }
                    FirebaseFirestoreException.Code.UNAVAILABLE -> {
                        ensureNetworkEnabled()
                        db.collection("admin_logs")
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(50)
                            .get(Source.SERVER)
                            .await()
                    }
                    else -> throw e
                }
            }
            if (snap.isEmpty && snap.metadata.isFromCache) {
                ensureNetworkEnabled()
                snap = db.collection("admin_logs")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .get(Source.SERVER)
                    .await()
            }
            val logs = snap.documents
                .mapNotNull { parseAuditLogSafe(it) }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            Result.success(logs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "admin_logs")
            Result.failure(e)
        }
    }

    suspend fun adminAdjustCoins(
        target: PlayerProfile,
        delta: Long,
        reason: String
    ): Result<Long> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val targetId = target.docId.ifBlank { target.userId }
        if (targetId.isBlank()) {
            return Result.failure(IllegalStateException("Не найден ID игрока"))
        }
        return try {
            ensureNetworkEnabled()
            val targetRef = db.collection("players").document(targetId)
            val serverSnap = withFirestoreRetry { targetRef.get(Source.SERVER).await() }
            if (!serverSnap.exists()) {
                return Result.failure(IllegalStateException("Документ игрока ($targetId) не найден в базе."))
            }
            val rawServerCoins = parseCoinLong(serverSnap.get("coins")) ?: target.coins
            val currentCoins = rawServerCoins.coerceIn(0L, MAX_COINS)
            val safeDelta = delta.coerceIn(-MAX_COINS, MAX_COINS)
            val newCoins = (currentCoins + safeDelta).coerceIn(0L, MAX_COINS)
            val actualDelta = newCoins - rawServerCoins
            if (safeDelta > 0L && rawServerCoins >= MAX_COINS && rawServerCoins <= MAX_COINS) {
                return Result.failure(IllegalStateException("Достигнут макс. баланс: 1 000 000 000 🪙"))
            }
            if (safeDelta < 0L && rawServerCoins <= 0L) {
                return Result.failure(IllegalStateException("Баланс игрока уже 0 🪙"))
            }
            val payload = mapOf(
                "coins" to newCoins,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withFirestoreRetry {
                targetRef.update(payload).await()
            }
            writeAdminAuditLog(
                adminUid = adminUid,
                targetUserId = targetId,
                targetNickname = target.nickname,
                deltaCoins = actualDelta.coerceIn(-MAX_COINS, MAX_COINS),
                reason = reason.ifBlank { "Корректировка баланса" }
            )
            Result.success(newCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Нет прав на изменение баланса (PERMISSION_DENIED). Перезайдите в аккаунт владельца."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Документ игрока ($targetId) не найден в базе."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "UNAVAILABLE:${e.localizedMessage ?: "нет связи с Firestore"}"
                else ->
                    "Ошибка сервера (${e.code}): ${e.localizedMessage ?: "неизвестная ошибка"}"
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
            Result.failure(e)
        }
    }

    suspend fun adminSetCoins(
        target: PlayerProfile,
        exactCoins: Long,
        reason: String
    ): Result<Long> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val targetId = target.docId.ifBlank { target.userId }
        if (targetId.isBlank()) {
            return Result.failure(IllegalStateException("Не найден ID игрока"))
        }
        val clampedCoins = exactCoins.coerceIn(0L, MAX_COINS)
        return try {
            ensureNetworkEnabled()
            val targetRef = db.collection("players").document(targetId)
            val serverCoins = try {
                parseCoinLong(targetRef.get(Source.SERVER).await().get("coins")) ?: target.coins
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                target.coins
            }
            val payload = mapOf(
                "coins" to clampedCoins,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withFirestoreRetry {
                targetRef.update(payload).await()
            }
            val delta = (clampedCoins - serverCoins).coerceIn(-MAX_COINS, MAX_COINS)
            writeAdminAuditLog(
                adminUid = adminUid,
                targetUserId = targetId,
                targetNickname = target.nickname,
                deltaCoins = delta,
                reason = reason.ifBlank { "Установка баланса: $clampedCoins" }
            )
            Result.success(clampedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Нет прав на установку баланса (PERMISSION_DENIED). Перезайдите в аккаунт владельца."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Документ игрока ($targetId) не найден в базе."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "UNAVAILABLE:${e.localizedMessage ?: "нет связи с Firestore"}"
                else ->
                    "Ошибка сервера (${e.code}): ${e.localizedMessage ?: "неизвестная ошибка"}"
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
            Result.failure(e)
        }
    }

    suspend fun adminSetBanned(target: PlayerProfile, banned: Boolean): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val targetId = target.docId.ifBlank { target.userId }
        return try {
            db.collection("players").document(targetId).update(
                mapOf(
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAdminAuditLog(
                adminUid = adminUid,
                targetUserId = targetId,
                targetNickname = target.nickname,
                deltaCoins = 0L,
                reason = if (banned) "Блокировка аккаунта" else "Разблокировка аккаунта"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
            Result.failure(e)
        }
    }

    suspend fun adminIsUserAdmin(targetUserId: String): Boolean {
        return try {
            db.collection("admins").document(targetUserId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun adminSetAdminRole(target: PlayerProfile, makeAdmin: Boolean): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val targetId = target.docId.ifBlank { target.userId }
        return try {
            val batch = db.batch()
            val adminRef = db.collection("admins").document(targetId)
            val playerRef = db.collection("players").document(targetId)
            if (makeAdmin) {
                batch.set(
                    adminRef,
                    mapOf(
                        "grantedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.delete(adminRef)
            }
            batch.update(
                playerRef,
                mapOf(
                    "role" to if (makeAdmin) "admin" else "player",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeAdminAuditLog(
                adminUid = adminUid,
                targetUserId = targetId,
                targetNickname = target.nickname,
                deltaCoins = 0L,
                reason = if (makeAdmin) "Выданы права администратора" else "Сняты права администратора"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admins/$targetId")
            Result.failure(e)
        }
    }

    suspend fun grantAdminWeapon(currentInventory: List<InventoryItem>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        if (!checkAdminAccess()) return Result.failure(SecurityException("Только для администратора"))
        val w = GameCatalog.weaponById("admin_reaper")
        return try {
            val existing = currentInventory.firstOrNull { it.itemDefId == w.id }
            if (existing == null) {
                val addRes = addInventoryItem(
                    itemDefId = w.id,
                    name = w.name,
                    category = "WEAPON",
                    rarity = w.rarity.name,
                    damage = w.damage,
                    defense = 0,
                    bonusHp = 0,
                    quantity = 1,
                    equipped = false
                )
                if (addRes.isFailure) return addRes
            }
            val col = db.collection("players").document(uid).collection("inventory")
            val snap = col.whereEqualTo("itemDefId", w.id).get().await()
            val doc = snap.documents.firstOrNull()
            val batch = db.batch()
            currentInventory.filter { it.category == "WEAPON" && it.equipped && it.docId != doc?.id }.forEach {
                batch.update(col.document(it.docId), mapOf("equipped" to false, "updatedAt" to FieldValue.serverTimestamp()))
            }
            if (doc != null) {
                batch.update(doc.reference, mapOf("equipped" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.update(
                db.collection("players").document(uid),
                mapOf("equippedWeaponId" to w.id, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            writeAdminAuditLog(
                adminUid = uid,
                targetUserId = uid,
                targetNickname = auth.currentUser?.displayName?.take(30)?.ifBlank { "Админ" } ?: "Админ",
                deltaCoins = 0L,
                reason = "Выдано оружие: ${w.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "players/$uid/inventory")
            Result.failure(e)
        }
    }

    // --- ONLINE LEADERBOARD (zero-PII) ---
    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .orderBy("totalKills", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<LeaderboardEntry> { it.bossKills }.thenByDescending { it.totalKills }.thenByDescending { it.bestWave })
                }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, "leaderboard", uid)
                    throw error
                }
        )
    }

    suspend fun syncLeaderboard(profile: PlayerProfile, bestWave: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        return try {
            db.collection("leaderboard").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "nickname" to safeNickname(profile.nickname),
                    "level" to profile.level.coerceIn(1L, 999L),
                    "totalKills" to profile.totalKills.coerceAtLeast(0L),
                    "bossKills" to profile.bossKills.coerceAtLeast(0L),
                    "bestWave" to bestWave.coerceIn(0, 9999).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(Exception("Не удалось обновить таблицу лидеров"))
        }
    }

    // --- PLAYER-TO-PLAYER GIFTS ---
    fun observeIncomingGifts(userId: String): Flow<List<PlayerGift>> = flow {
        emitAll(
            db.collection("gifts")
                .whereEqualTo("recipientUid", userId)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerGift::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.claimed }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, "gifts", userId)
                    throw error
                }
        )
    }

    suspend fun sendGiftCoins(sender: PlayerProfile, recipientUid: String, amount: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val safeAmt = amount.coerceIn(10, 500)
        if (recipientUid == uid) return Result.failure(IllegalArgumentException("Нельзя отправить подарок себе"))
        if (sender.coins < safeAmt) return Result.failure(IllegalStateException("Недостаточно монет"))
        return try {
            val giftId = "gift_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
            val batch = db.batch()
            batch.update(
                db.collection("players").document(uid),
                mapOf("coins" to (sender.coins - safeAmt), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("gifts").document(giftId),
                mapOf(
                    "senderUid" to uid,
                    "senderNick" to safeNickname(sender.nickname),
                    "recipientUid" to recipientUid,
                    "giftType" to "COINS",
                    "amount" to safeAmt.toLong(),
                    "claimed" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "gifts")
            Result.failure(e)
        }
    }

    suspend fun sendGiftMedkit(sender: PlayerProfile, recipientUid: String, medkitItem: InventoryItem?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        if (recipientUid == uid) return Result.failure(IllegalArgumentException("Нельзя отправить подарок себе"))
        if (medkitItem == null || medkitItem.quantity < 1L) return Result.failure(IllegalStateException("Нет аптечек для подарка"))
        return try {
            val consumeRes = consumeItem(medkitItem)
            if (consumeRes.isFailure) return consumeRes
            val giftId = "gift_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
            db.collection("gifts").document(giftId).set(
                mapOf(
                    "senderUid" to uid,
                    "senderNick" to safeNickname(sender.nickname),
                    "recipientUid" to recipientUid,
                    "giftType" to "MEDKIT",
                    "amount" to 1L,
                    "claimed" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "gifts")
            Result.failure(e)
        }
    }

    suspend fun claimGift(profile: PlayerProfile, gift: PlayerGift): Result<Unit> {
        if (gift.claimed) return Result.success(Unit)
        return try {
            db.collection("gifts").document(gift.docId).update(mapOf("claimed" to true)).await()
            if (gift.giftType == "COINS") {
                grantGameplayReward(profile, gift.amount.toInt().coerceIn(1, 500), 15)
            } else {
                addInventoryItem("medkit_s", "Аптечка", "CONSUMABLE", "COMMON", 0, 0, 60, quantity = gift.amount.toInt().coerceIn(1, 5))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "gifts/${gift.docId}")
            Result.failure(e)
        }
    }

    // --- FRIEND PVP DUEL ROOMS ---
    fun observeWaitingPvpRooms(): Flow<List<com.example.data.model.PvpRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pvp_rooms")
                .whereEqualTo("status", "WAITING")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(com.example.data.model.PvpRoom::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, "pvp_rooms", uid)
                    emit(emptyList())
                }
        )
    }

    fun observePvpRoom(roomCode: String): Flow<com.example.data.model.PvpRoom?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pvp_rooms").document(roomCode)
                .snapshots()
                .map { snap -> snap.toObject(com.example.data.model.PvpRoom::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    safeCatchLog(error, OperationType.GET, "pvp_rooms/$roomCode", uid)
                    emit(null)
                }
        )
    }

    fun observePvpPlayers(roomCode: String): Flow<List<com.example.data.model.PvpPlayerState>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pvp_rooms").document(roomCode).collection("players")
                .snapshots()
                .map { snap -> snap.toObjects(com.example.data.model.PvpPlayerState::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, "pvp_rooms/$roomCode/players", uid)
                    emit(emptyList())
                }
        )
    }

    fun observePvpHits(roomCode: String): Flow<List<com.example.data.model.PvpHitEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pvp_rooms").document(roomCode).collection("hits")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(com.example.data.model.PvpHitEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    safeCatchLog(error, OperationType.LIST, "pvp_rooms/$roomCode/hits", uid)
                    emit(emptyList())
                }
        )
    }

    suspend fun createPvpRoom(host: PlayerProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        return try {
            var lastError: Exception? = null
            for (attempt in 0..3) {
                val code = ((1000..9999).random()).toString()
                val ref = db.collection("pvp_rooms").document(code)
                val exists = try {
                    ref.get().await().exists()
                } catch (_: Exception) {
                    false
                }
                if (exists) continue
                try {
                    ref.set(
                        mapOf(
                            "roomCode" to code,
                            "hostUid" to uid,
                            "hostNick" to safeNickname(host.nickname, "Хост"),
                            "guestUid" to "",
                            "guestNick" to "",
                            "status" to "WAITING",
                            "hostScore" to 0L,
                            "guestScore" to 0L,
                            "targetScore" to 5L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    return Result.success(code)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    handleFirestoreError(e, OperationType.CREATE, ref.path)
                }
            }
            Result.failure(lastError ?: IllegalStateException("Не удалось подобрать свободный код комнаты"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "pvp_rooms")
            Result.failure(e)
        }
    }

    suspend fun joinPvpRoom(codeRaw: String, guest: PlayerProfile): Result<com.example.data.model.PvpRoom> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        val code = codeRaw.trim().filter { it.isLetterOrDigit() }.take(8)
        if (code.length < 3) return Result.failure(IllegalArgumentException("Введите код комнаты"))
        val ref = db.collection("pvp_rooms").document(code)
        return try {
            val snap = ref.get().await()
            val room = snap.toObject(com.example.data.model.PvpRoom::class.java)
                ?: return Result.failure(IllegalStateException("Комната $code не найдена"))
            if (room.hostUid != uid && room.status == "WAITING" && room.guestUid.isBlank()) {
                ref.update(
                    mapOf(
                        "guestUid" to uid,
                        "guestNick" to safeNickname(guest.nickname, "Гость"),
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(room.copy(guestUid = uid, guestNick = safeNickname(guest.nickname, "Гость"), status = "ACTIVE"))
            } else if (room.hostUid == uid || room.guestUid == uid) {
                Result.success(room)
            } else {
                Result.failure(IllegalStateException("В комнате уже идёт дуэль"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun syncPvpPlayer(
        roomCode: String,
        profile: PlayerProfile,
        x: Float,
        y: Float,
        aimAngle: Float,
        hp: Int,
        maxHp: Int,
        armor: Int,
        maxArmor: Int,
        shooting: Boolean,
        alive: Boolean
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("pvp_rooms").document(roomCode).collection("players").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "nickname" to safeNickname(profile.nickname),
                    "x" to x.toDouble().coerceIn(0.0, 2000.0),
                    "y" to y.toDouble().coerceIn(0.0, 1600.0),
                    "aimAngle" to aimAngle.toDouble().coerceIn(-10.0, 10.0),
                    "hp" to hp.coerceIn(0, 2000).toLong(),
                    "maxHp" to maxHp.coerceIn(1, 2000).toLong(),
                    "armor" to armor.coerceIn(0, 1000).toLong(),
                    "maxArmor" to maxArmor.coerceIn(0, 1000).toLong(),
                    "weaponId" to profile.equippedWeaponId,
                    "skinColor" to profile.skinColor,
                    "hairStyle" to profile.hairStyle.toLong(),
                    "hairColor" to profile.hairColor,
                    "outfitColor" to profile.outfitColor,
                    "shooting" to shooting,
                    "alive" to alive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-fatal frame sync error
        }
    }

    suspend fun postPvpHitEvent(
        roomCode: String,
        targetUid: String,
        eventType: String,
        damage: Int,
        x: Float,
        y: Float,
        angle: Float
    ) {
        val uid = auth.currentUser?.uid ?: return
        val hitId = "h_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
        try {
            db.collection("pvp_rooms").document(roomCode).collection("hits").document(hitId).set(
                mapOf(
                    "senderUid" to uid,
                    "targetUid" to targetUid.take(128),
                    "eventType" to eventType,
                    "damage" to damage.coerceIn(0, 2000).toLong(),
                    "shotX" to x.toDouble().coerceIn(0.0, 2000.0),
                    "shotY" to y.toDouble().coerceIn(0.0, 1600.0),
                    "shotAngle" to angle.toDouble().coerceIn(-10.0, 10.0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun updatePvpScore(roomCode: String, hostScore: Long, guestScore: Long, status: String) {
        try {
            db.collection("pvp_rooms").document(roomCode).update(
                mapOf(
                    "hostScore" to hostScore.coerceIn(0L, 50L),
                    "guestScore" to guestScore.coerceIn(0L, 50L),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun leavePvpRoom(roomCode: String, deleteIfHost: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val ref = db.collection("pvp_rooms").document(roomCode)
            ref.collection("players").document(uid).delete().await()
            if (deleteIfHost) {
                ref.delete().await()
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "ognenuidrakon@gmail.com"
        const val MAX_COINS = 1_000_000_000L
    }
}
