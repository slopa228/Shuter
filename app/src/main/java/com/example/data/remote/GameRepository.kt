package com.example.data.remote

import com.example.data.model.AdminAuditLog
import com.example.data.model.EconomyMath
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class GameRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth
    private val rewardTxMutex = Mutex()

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

    private fun parseCoinLong(raw: Any?): Long? = EconomyMath.parseSafeLong(raw)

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

    private suspend fun diagnoseProfileIssues(uid: String): String? {
        return try {
            val snap = db.collection("players").document(uid).get(Source.SERVER).await()
            if (!snap.exists()) return "профиль игрока отсутствует в базе"
            val issues = EconomyMath.diagnoseInvalidProfileFields(
                banned = snap.getBoolean("banned"),
                nickname = snap.getString("nickname"),
                skinColor = snap.getString("skinColor"),
                hairStyle = EconomyMath.parseSafeLong(snap.get("hairStyle")),
                hairColor = snap.getString("hairColor"),
                outfitColor = snap.getString("outfitColor"),
                coins = EconomyMath.parseSafeLong(snap.get("coins")),
                level = EconomyMath.parseSafeLong(snap.get("level")),
                xp = EconomyMath.parseSafeLong(snap.get("xp")),
                upgrades = mapOf(
                    "hpUpgrade" to EconomyMath.parseSafeLong(snap.get("hpUpgrade")),
                    "speedUpgrade" to EconomyMath.parseSafeLong(snap.get("speedUpgrade")),
                    "damageUpgrade" to EconomyMath.parseSafeLong(snap.get("damageUpgrade")),
                    "defenseUpgrade" to EconomyMath.parseSafeLong(snap.get("defenseUpgrade"))
                ),
                equippedWeaponId = snap.getString("equippedWeaponId"),
                equippedArmorId = snap.getString("equippedArmorId"),
                role = snap.getString("role")
            )
            if (issues.isEmpty()) null else issues.joinToString("; ")
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            null
        }
    }

    private fun explainPurchaseError(e: FirebaseFirestoreException, diagnosticDetails: String? = null): String = when (e.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (!diagnosticDetails.isNullOrBlank()) {
                "База отклонила покупку (PERMISSION_DENIED): $diagnosticDetails."
            } else {
                "База отклонила покупку (PERMISSION_DENIED). Проверьте, что аккаунт не заблокирован, ник 2–20 символов, XP ≤ 100 000 000 и баланс от 0 до 1 000 000 000 🪙."
            }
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
        if (itemDefId.isBlank() || category !in EconomyMath.ALLOWED_CATEGORIES) {
            return Result.failure(IllegalArgumentException("Некорректные данные предмета"))
        }
        val safeRarity = if (rarity in EconomyMath.ALLOWED_RARITIES) rarity else "COMMON"
        val colPath = "players/$uid/inventory"
        return try {
            ensureNetworkEnabled()
            val colRef = db.collection("players").document(uid).collection("inventory")
            val deterministicRef = colRef.document(EconomyMath.inventoryDocId(category, itemDefId))
            withFirestoreRetry {
                val existingQuery = colRef.whereEqualTo("itemDefId", itemDefId).get().await()
                val legacyRef = existingQuery.documents.firstOrNull()?.reference
                if (legacyRef != null && category != "CONSUMABLE") {
                    return@withFirestoreRetry
                }
                val readTargetRef = legacyRef ?: deterministicRef
                db.runTransaction { tx ->
                    val existingSnap = tx.get(readTargetRef)
                    if (existingSnap.exists()) {
                        if (category == "CONSUMABLE") {
                            val curQty = (parseCoinLong(existingSnap.get("quantity")) ?: 1L).coerceAtLeast(0L)
                            tx.update(
                                existingSnap.reference,
                                mapOf(
                                    "quantity" to (curQty + quantity.coerceAtLeast(1)).coerceAtMost(EconomyMath.MAX_ITEM_QTY),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else {
                        val payload = mapOf(
                            "userId" to uid,
                            "itemDefId" to itemDefId.take(64),
                            "name" to name.trim().take(60).ifBlank { itemDefId },
                            "category" to category,
                            "rarity" to safeRarity,
                            "damage" to damage.coerceIn(0, 500).toLong(),
                            "defense" to defense.coerceIn(0, 200).toLong(),
                            "bonusHp" to bonusHp.coerceIn(0, 500).toLong(),
                            "quantity" to quantity.coerceIn(1, EconomyMath.MAX_ITEM_QTY.toInt()).toLong(),
                            "equipped" to equipped,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        tx.set(deterministicRef, payload)
                    }
                    Unit
                }.await()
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
            withFirestoreRetry {
                db.runTransaction { tx ->
                    val snap = tx.get(docRef)
                    if (!snap.exists()) {
                        throw IllegalStateException("Предмет закончился")
                    }
                    val serverQty = (parseCoinLong(snap.get("quantity")) ?: 0L).coerceAtLeast(0L)
                    if (serverQty <= 0L) {
                        tx.delete(docRef)
                        throw IllegalStateException("Предмет закончился")
                    }
                    if (serverQty <= 1L) {
                        tx.delete(docRef)
                    } else {
                        tx.update(
                            docRef,
                            mapOf(
                                "quantity" to (serverQty - 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    Unit
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.UPDATE, docRef.path)
                Result.failure(causeFs)
            } else {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
                Result.failure(e)
            }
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
        if (itemDefId.isBlank() || category !in EconomyMath.ALLOWED_CATEGORIES) {
            return Result.failure(IllegalArgumentException("Некорректный товар"))
        }
        val safeRarity = if (rarity in EconomyMath.ALLOWED_RARITIES) rarity else "COMMON"
        return try {
            ensureNetworkEnabled()
            val playerRef = db.collection("players").document(uid)
            val invCol = playerRef.collection("inventory")
            val deterministicRef = invCol.document(EconomyMath.inventoryDocId(category, itemDefId))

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
            val legacyRef = existingSnap.documents.firstOrNull()?.reference
            if (category != "CONSUMABLE" && legacyRef != null) {
                return Result.failure(IllegalStateException("Предмет уже есть в инвентаре"))
            }
            val readTargetRef = legacyRef ?: deterministicRef

            withFirestoreRetry {
                db.runTransaction { tx ->
                    val pSnap = tx.get(playerRef)
                    val invSnap = tx.get(readTargetRef)
                    if (!pSnap.exists()) {
                        throw IllegalStateException("Профиль игрока не найден в базе. Перезайдите в аккаунт.")
                    }
                    if (pSnap.getBoolean("banned") == true) {
                        throw IllegalStateException("Аккаунт заблокирован — покупки недоступны.")
                    }
                    val serverCoins = parseCoinLong(pSnap.get("coins"))
                        ?: throw IllegalStateException("Поле coins в базе имеет неверный формат (нужно целое число).")
                    val nextCoins = EconomyMath.computePurchaseBalance(serverCoins, price.toLong()).getOrThrow()
                    if (category != "CONSUMABLE" && invSnap.exists()) {
                        throw IllegalStateException("Предмет уже есть в инвентаре")
                    }

                    tx.update(
                        playerRef,
                        mapOf(
                            "coins" to nextCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (invSnap.exists()) {
                        val curQty = (parseCoinLong(invSnap.get("quantity")) ?: 1L).coerceAtLeast(0L)
                        if (curQty >= EconomyMath.MAX_ITEM_QTY) {
                            throw IllegalStateException("Максимум ${EconomyMath.MAX_ITEM_QTY} шт. этого предмета в инвентаре.")
                        }
                        tx.update(
                            invSnap.reference,
                            mapOf(
                                "quantity" to (curQty + 1L).coerceAtMost(EconomyMath.MAX_ITEM_QTY),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val payload = mapOf(
                            "userId" to uid,
                            "itemDefId" to itemDefId.take(64),
                            "name" to name.trim().take(60).ifBlank { itemDefId },
                            "category" to category,
                            "rarity" to safeRarity,
                            "damage" to damage.coerceIn(0, 500).toLong(),
                            "defense" to defense.coerceIn(0, 200).toLong(),
                            "bonusHp" to bonusHp.coerceIn(0, 500).toLong(),
                            "quantity" to 1L,
                            "equipped" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        tx.set(deterministicRef, payload)
                    }
                    nextCoins
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
            val diag = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
            Result.failure(IllegalStateException(explainPurchaseError(e, diag), e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.UPDATE, "players/$uid")
                val diag = if (causeFs.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
                Result.failure(IllegalStateException(explainPurchaseError(causeFs, diag), causeFs))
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
                    val currentTierRaw = parseCoinLong(pSnap.get(stat)) ?: 0L
                    val cost = GameCatalog.upgradeCost(currentTierRaw.toInt().coerceIn(0, EconomyMath.MAX_UPGRADE_TIER)).toLong()
                    val upg = EconomyMath.computeUpgradeResult(serverCoins, currentTierRaw, cost)
                    if (upg.errorMessage != null) {
                        throw IllegalStateException(upg.errorMessage)
                    }
                    tx.update(
                        playerRef,
                        mapOf(
                            "coins" to upg.nextCoins,
                            stat to upg.nextTier.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    upg.nextTier.toLong()
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
            val diag = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
            Result.failure(IllegalStateException(explainPurchaseError(e, diag), e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.UPDATE, "players/$uid")
                val diag = if (causeFs.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
                Result.failure(IllegalStateException(explainPurchaseError(causeFs, diag), causeFs))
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
        val safeCoinDelta = coinDelta.coerceAtLeast(0).toLong()
        val safeXpDelta = xpDelta.coerceAtLeast(0).toLong()
        val safeKillsDelta = killsDelta.coerceAtLeast(0).toLong()
        val safeBossDelta = bossKillsDelta.coerceAtLeast(0).toLong()
        val safeChestsDelta = chestsDelta.coerceAtLeast(0).toLong()
        if (safeCoinDelta == 0L && safeXpDelta == 0L && safeKillsDelta == 0L && safeBossDelta == 0L && safeChestsDelta == 0L) {
            return Result.success(Unit)
        }
        val chunks = EconomyMath.chunkCoinDelta(safeCoinDelta)
        return rewardTxMutex.withLock {
            try {
                ensureNetworkEnabled()
                val playerRef = db.collection("players").document(uid)
                chunks.forEachIndexed { idx, coinChunk ->
                    val isFirst = idx == 0
                    withFirestoreRetry {
                        db.runTransaction { tx ->
                            val pSnap = tx.get(playerRef)
                            if (!pSnap.exists()) {
                                throw IllegalStateException("Профиль игрока не найден в базе.")
                            }
                            if (pSnap.getBoolean("banned") == true) {
                                throw IllegalStateException("Аккаунт заблокирован — награды недоступны.")
                            }
                            val serverCoins = parseCoinLong(pSnap.get("coins")) ?: 0L
                            val serverXp = parseCoinLong(pSnap.get("xp")) ?: 0L
                            val serverKills = parseCoinLong(pSnap.get("totalKills")) ?: 0L
                            val serverBossKills = parseCoinLong(pSnap.get("bossKills")) ?: 0L
                            val serverChests = parseCoinLong(pSnap.get("chestsOpened")) ?: 0L
                            val result = EconomyMath.computeRewardResult(
                                serverCoins = serverCoins,
                                serverXp = serverXp,
                                serverKills = serverKills,
                                serverBossKills = serverBossKills,
                                serverChests = serverChests,
                                coinDelta = coinChunk,
                                xpDelta = if (isFirst) safeXpDelta else 0L,
                                killsDelta = if (isFirst) safeKillsDelta else 0L,
                                bossKillsDelta = if (isFirst) safeBossDelta else 0L,
                                chestsDelta = if (isFirst) safeChestsDelta else 0L
                            )
                            tx.update(
                                playerRef,
                                mapOf(
                                    "coins" to result.nextCoins,
                                    "xp" to result.nextXp,
                                    "level" to result.nextLevel,
                                    "totalKills" to result.nextKills,
                                    "bossKills" to result.nextBossKills,
                                    "chestsOpened" to result.nextChests,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            result.nextCoins
                        }.await()
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
                Result.failure(e)
            } catch (e: Exception) {
                val causeFs = generateSequence<Throwable>(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (causeFs != null) {
                    handleFirestoreError(causeFs, OperationType.UPDATE, "players/$uid")
                    Result.failure(causeFs)
                } else {
                    handleFirestoreError(e, OperationType.UPDATE, "players/$uid")
                    Result.failure(e)
                }
            }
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
                    level = ((doc.get("level") as? Number)?.toLong() ?: 1L).coerceIn(1L, EconomyMath.MAX_LEVEL),
                    xp = ((doc.get("xp") as? Number)?.toLong() ?: 0L).coerceIn(0L, EconomyMath.MAX_XP),
                    hpUpgrade = ((doc.get("hpUpgrade") as? Number)?.toLong() ?: 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
                    speedUpgrade = ((doc.get("speedUpgrade") as? Number)?.toLong() ?: 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
                    damageUpgrade = ((doc.get("damageUpgrade") as? Number)?.toLong() ?: 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
                    defenseUpgrade = ((doc.get("defenseUpgrade") as? Number)?.toLong() ?: 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
                    equippedWeaponId = doc.getString("equippedWeaponId") ?: "rusty_pistol",
                    equippedArmorId = doc.getString("equippedArmorId") ?: "cloth_vest",
                    totalKills = ((doc.get("totalKills") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                    bossKills = ((doc.get("bossKills") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                    chestsOpened = ((doc.get("chestsOpened") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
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
            val txOutcome = withFirestoreRetry {
                db.runTransaction { tx ->
                    val serverSnap = tx.get(targetRef)
                    if (!serverSnap.exists()) {
                        throw IllegalStateException("Документ игрока ($targetId) не найден в базе.")
                    }
                    val rawServerCoins = parseCoinLong(serverSnap.get("coins")) ?: target.coins
                    val adj = EconomyMath.computeAdminAdjust(rawServerCoins, delta)
                    if (adj.errorMessage != null) {
                        throw IllegalStateException(adj.errorMessage)
                    }
                    tx.update(
                        targetRef,
                        mapOf(
                            "coins" to adj.nextCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    adj
                }.await()
            }
            writeAdminAuditLog(
                adminUid = adminUid,
                targetUserId = targetId,
                targetNickname = target.nickname,
                deltaCoins = txOutcome.actualDelta,
                reason = reason.ifBlank { "Корректировка баланса" }
            )
            Result.success(txOutcome.nextCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Нет прав на изменение баланса (PERMISSION_DENIED). Перезайдите в аккаунт владельца."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Документ игрока ($targetId) не найден в базе."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "UNAVAILABLE:${e.localizedMessage ?: "нет связи с Firestore"}"
                else ->
                    "Ошибка сервера (${e.code}): ${e.localizedMessage ?: "неизвестная ошибка"}"
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.UPDATE, "players/$targetId")
                val msg = when (causeFs.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Нет прав на изменение баланса (PERMISSION_DENIED). Перезайдите в аккаунт владельца."
                    FirebaseFirestoreException.Code.NOT_FOUND ->
                        "Документ игрока ($targetId) не найден в базе."
                    FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                        "UNAVAILABLE:${causeFs.localizedMessage ?: "нет связи с Firestore"}"
                    else ->
                        "Ошибка сервера (${causeFs.code}): ${causeFs.localizedMessage ?: "неизвестная ошибка"}"
                }
                Result.failure(IllegalStateException(msg, causeFs))
            } else {
                handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
                Result.failure(e)
            }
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
            val delta = withFirestoreRetry {
                db.runTransaction { tx ->
                    val serverSnap = tx.get(targetRef)
                    if (!serverSnap.exists()) {
                        throw IllegalStateException("Документ игрока ($targetId) не найден в базе.")
                    }
                    val serverCoins = parseCoinLong(serverSnap.get("coins")) ?: target.coins
                    tx.update(
                        targetRef,
                        mapOf(
                            "coins" to clampedCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    (clampedCoins - serverCoins).coerceIn(-MAX_COINS, MAX_COINS)
                }.await()
            }
            writeAdminAuditLog(
                adminUid = adminUid,
                targetUserId = targetId,
                targetNickname = target.nickname,
                deltaCoins = delta,
                reason = reason.ifBlank { "Установка баланса: ${EconomyMath.formatCoinCount(clampedCoins)}" }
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
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "UNAVAILABLE:${e.localizedMessage ?: "нет связи с Firestore"}"
                else ->
                    "Ошибка сервера (${e.code}): ${e.localizedMessage ?: "неизвестная ошибка"}"
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.UPDATE, "players/$targetId")
                val msg = when (causeFs.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Нет прав на установку баланса (PERMISSION_DENIED). Перезайдите в аккаунт владельца."
                    FirebaseFirestoreException.Code.NOT_FOUND ->
                        "Документ игрока ($targetId) не найден в базе."
                    FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                        "UNAVAILABLE:${causeFs.localizedMessage ?: "нет связи с Firestore"}"
                    else ->
                        "Ошибка сервера (${causeFs.code}): ${causeFs.localizedMessage ?: "неизвестная ошибка"}"
                }
                Result.failure(IllegalStateException(msg, causeFs))
            } else {
                handleFirestoreError(e, OperationType.UPDATE, "players/$targetId")
                Result.failure(e)
            }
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
        val safeAmt = amount.toLong().coerceIn(EconomyMath.MIN_GIFT_COINS, EconomyMath.MAX_GIFT_COINS)
        if (recipientUid == uid) return Result.failure(IllegalArgumentException("Нельзя отправить подарок себе"))
        if (recipientUid.isBlank()) return Result.failure(IllegalArgumentException("Не указан получатель"))
        return try {
            ensureNetworkEnabled()
            val senderRef = db.collection("players").document(uid)
            val giftId = "gift_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
            val giftRef = db.collection("gifts").document(giftId)
            withFirestoreRetry {
                db.runTransaction { tx ->
                    val sSnap = tx.get(senderRef)
                    if (!sSnap.exists()) {
                        throw IllegalStateException("Профиль отправителя не найден в базе.")
                    }
                    if (sSnap.getBoolean("banned") == true) {
                        throw IllegalStateException("Аккаунт заблокирован — подарки недоступны.")
                    }
                    val serverCoins = parseCoinLong(sSnap.get("coins"))
                        ?: throw IllegalStateException("Некорректный формат поля coins в базе.")
                    val nextCoins = EconomyMath.computePurchaseBalance(serverCoins, safeAmt).getOrThrow()
                    tx.update(
                        senderRef,
                        mapOf("coins" to nextCoins, "updatedAt" to FieldValue.serverTimestamp())
                    )
                    tx.set(
                        giftRef,
                        mapOf(
                            "senderUid" to uid,
                            "senderNick" to safeNickname(sSnap.getString("nickname") ?: sender.nickname),
                            "recipientUid" to recipientUid,
                            "giftType" to "COINS",
                            "amount" to safeAmt,
                            "claimed" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    nextCoins
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, "gifts")
            val diag = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
            Result.failure(IllegalStateException(explainPurchaseError(e, diag), e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.CREATE, "gifts")
                val diag = if (causeFs.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
                Result.failure(IllegalStateException(explainPurchaseError(causeFs, diag), causeFs))
            } else {
                handleFirestoreError(e, OperationType.CREATE, "gifts")
                Result.failure(e)
            }
        }
    }

    suspend fun sendGiftMedkit(sender: PlayerProfile, recipientUid: String, medkitItem: InventoryItem?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        if (recipientUid == uid) return Result.failure(IllegalArgumentException("Нельзя отправить подарок себе"))
        if (medkitItem == null || medkitItem.docId.isBlank() || medkitItem.quantity < 1L) {
            return Result.failure(IllegalStateException("Нет аптечек для подарка"))
        }
        return try {
            ensureNetworkEnabled()
            val medkitRef = db.collection("players").document(uid).collection("inventory").document(medkitItem.docId)
            val giftId = "gift_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
            val giftRef = db.collection("gifts").document(giftId)
            withFirestoreRetry {
                db.runTransaction { tx ->
                    val mSnap = tx.get(medkitRef)
                    if (!mSnap.exists()) {
                        throw IllegalStateException("Аптечка не найдена в инвентаре.")
                    }
                    val curQty = (parseCoinLong(mSnap.get("quantity")) ?: 0L).coerceAtLeast(0L)
                    if (curQty < 1L) {
                        throw IllegalStateException("Нет аптечек для подарка.")
                    }
                    if (curQty <= 1L) {
                        tx.delete(medkitRef)
                    } else {
                        tx.update(
                            medkitRef,
                            mapOf("quantity" to curQty - 1L, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                    tx.set(
                        giftRef,
                        mapOf(
                            "senderUid" to uid,
                            "senderNick" to safeNickname(sender.nickname),
                            "recipientUid" to recipientUid,
                            "giftType" to "MEDKIT",
                            "amount" to 1L,
                            "claimed" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    Unit
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, "gifts")
            Result.failure(IllegalStateException(explainPurchaseError(e), e))
        } catch (e: Exception) {
            val causeFs = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (causeFs != null) {
                handleFirestoreError(causeFs, OperationType.CREATE, "gifts")
                Result.failure(IllegalStateException(explainPurchaseError(causeFs), causeFs))
            } else {
                handleFirestoreError(e, OperationType.CREATE, "gifts")
                Result.failure(e)
            }
        }
    }

    suspend fun claimGift(profile: PlayerProfile, gift: PlayerGift): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Не авторизован"))
        if (gift.docId.isBlank()) return Result.failure(IllegalStateException("Некорректный ID подарка"))
        if (gift.claimed) return Result.success(Unit)
        return rewardTxMutex.withLock {
            try {
                ensureNetworkEnabled()
                val giftRef = db.collection("gifts").document(gift.docId)
                val playerRef = db.collection("players").document(uid)
                val invCol = playerRef.collection("inventory")

                val existingMedkitRef = if (gift.giftType != "COINS") {
                    withFirestoreRetry {
                        invCol.whereEqualTo("itemDefId", "medkit_s").limit(1).get(Source.SERVER).await()
                    }.documents.firstOrNull()?.reference
                } else {
                    null
                }

                withFirestoreRetry {
                    db.runTransaction { tx ->
                        val gSnap = tx.get(giftRef)
                        if (!gSnap.exists()) {
                            throw IllegalStateException("Подарок не найден или уже удалён.")
                        }
                        if (gSnap.getString("recipientUid") != uid) {
                            throw IllegalStateException("Этот подарок предназначен другому игроку.")
                        }
                        if (gSnap.getBoolean("claimed") == true) {
                            return@runTransaction Unit
                        }
                        val giftType = gSnap.getString("giftType") ?: gift.giftType
                        val rawAmount = (parseCoinLong(gSnap.get("amount")) ?: gift.amount).coerceAtLeast(1L)

                        if (giftType == "COINS") {
                            val pSnap = tx.get(playerRef)
                            if (!pSnap.exists()) {
                                throw IllegalStateException("Профиль игрока не найден в базе.")
                            }
                            if (pSnap.getBoolean("banned") == true) {
                                throw IllegalStateException("Аккаунт заблокирован — получение подарков недоступно.")
                            }
                            val serverCoins = parseCoinLong(pSnap.get("coins")) ?: 0L
                            val serverXp = parseCoinLong(pSnap.get("xp")) ?: 0L
                            val serverKills = parseCoinLong(pSnap.get("totalKills")) ?: 0L
                            val serverBossKills = parseCoinLong(pSnap.get("bossKills")) ?: 0L
                            val serverChests = parseCoinLong(pSnap.get("chestsOpened")) ?: 0L
                            val reward = EconomyMath.computeRewardResult(
                                serverCoins = serverCoins,
                                serverXp = serverXp,
                                serverKills = serverKills,
                                serverBossKills = serverBossKills,
                                serverChests = serverChests,
                                coinDelta = rawAmount.coerceIn(1L, EconomyMath.MAX_GIFT_COINS),
                                xpDelta = 15L
                            )
                            if (reward.appliedCoins <= 0L && serverCoins >= EconomyMath.MAX_COINS) {
                                throw IllegalStateException("Достигнут лимит монет (${EconomyMath.formatCoinCount(EconomyMath.MAX_COINS)} 🪙) — подарок сохранён до траты монет.")
                            }
                            tx.update(giftRef, mapOf("claimed" to true))
                            tx.update(
                                playerRef,
                                mapOf(
                                    "coins" to reward.nextCoins,
                                    "xp" to reward.nextXp,
                                    "level" to reward.nextLevel,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            val deterministicMedkitRef = invCol.document(EconomyMath.inventoryDocId("CONSUMABLE", "medkit_s"))
                            val medkitTargetRef = existingMedkitRef ?: deterministicMedkitRef
                            val mSnap = tx.get(medkitTargetRef)
                            val addQty = rawAmount.coerceIn(1L, 5L)
                            tx.update(giftRef, mapOf("claimed" to true))
                            if (mSnap.exists()) {
                                val curQty = (parseCoinLong(mSnap.get("quantity")) ?: 0L).coerceAtLeast(0L)
                                if (curQty >= EconomyMath.MAX_ITEM_QTY) {
                                    throw IllegalStateException("В инвентаре максимум аптечек (${EconomyMath.MAX_ITEM_QTY} шт.).")
                                }
                                tx.update(
                                    mSnap.reference,
                                    mapOf(
                                        "quantity" to (curQty + addQty).coerceAtMost(EconomyMath.MAX_ITEM_QTY),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            } else {
                                tx.set(
                                    deterministicMedkitRef,
                                    mapOf(
                                        "userId" to uid,
                                        "itemDefId" to "medkit_s",
                                        "name" to "Аптечка",
                                        "category" to "CONSUMABLE",
                                        "rarity" to "COMMON",
                                        "damage" to 0L,
                                        "defense" to 0L,
                                        "bonusHp" to 60L,
                                        "quantity" to addQty,
                                        "equipped" to false,
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                        Unit
                    }.await()
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.UPDATE, "gifts/${gift.docId}")
                val diag = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
                Result.failure(IllegalStateException(explainPurchaseError(e, diag), e))
            } catch (e: Exception) {
                val causeFs = generateSequence<Throwable>(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (causeFs != null) {
                    handleFirestoreError(causeFs, OperationType.UPDATE, "gifts/${gift.docId}")
                    val diag = if (causeFs.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) diagnoseProfileIssues(uid) else null
                    Result.failure(IllegalStateException(explainPurchaseError(causeFs, diag), causeFs))
                } else {
                    handleFirestoreError(e, OperationType.UPDATE, "gifts/${gift.docId}")
                    Result.failure(e)
                }
            }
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

    suspend fun updatePvpScore(roomCode: String, hostScore: Long, guestScore: Long, status: String): Result<Unit> {
        return try {
            db.collection("pvp_rooms").document(roomCode).update(
                mapOf(
                    "hostScore" to hostScore.coerceIn(0L, 50L),
                    "guestScore" to guestScore.coerceIn(0L, 50L),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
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
        const val MAX_COINS = EconomyMath.MAX_COINS
    }
}
