package com.example.data.model

object EconomyMath {
    const val MAX_COINS = 1_000_000_000L
    const val MAX_XP = 100_000_000L
    const val MAX_REWARD_PER_UPDATE = 5_000L
    const val MAX_LEVEL = 999L
    const val MAX_UPGRADE_TIER = 10
    const val MAX_ITEM_QTY = 999L
    const val MAX_GIFT_COINS = 500L
    const val MIN_GIFT_COINS = 10L

    data class RewardUpdate(
        val nextCoins: Long,
        val appliedCoins: Long,
        val nextXp: Long,
        val nextLevel: Long,
        val nextKills: Long,
        val nextBossKills: Long,
        val nextChests: Long
    )

    data class AdminCoinAdjustment(
        val nextCoins: Long,
        val actualDelta: Long,
        val errorMessage: String? = null
    )

    data class UpgradeUpdate(
        val nextCoins: Long,
        val nextTier: Int,
        val cost: Long,
        val errorMessage: String? = null
    )

    fun parseSafeLong(raw: Any?): Long? = when (raw) {
        is Long -> raw
        is Int -> raw.toLong()
        is Short -> raw.toLong()
        is Byte -> raw.toLong()
        is Double -> if (raw.isFinite()) raw.toLong() else null
        is Float -> if (raw.isFinite()) raw.toLong() else null
        is Number -> raw.toLong()
        is String -> raw.trim().replace(" ", "").replace("\u00A0", "").toLongOrNull()
        else -> null
    }

    /**
     * Splits a total coin delta into chunks that never exceed [MAX_REWARD_PER_UPDATE]
     * so every Firestore owner update satisfies `incoming().coins <= existing().coins + 5000`.
     */
    fun chunkCoinDelta(totalCoins: Long): List<Long> {
        if (totalCoins <= 0L) return listOf(0L)
        val chunks = mutableListOf<Long>()
        var remaining = totalCoins
        while (remaining > 0L) {
            val step = minOf(remaining, MAX_REWARD_PER_UPDATE)
            chunks.add(step)
            remaining -= step
        }
        return chunks
    }

    fun computeRewardResult(
        serverCoins: Long,
        serverXp: Long,
        serverKills: Long,
        serverBossKills: Long,
        serverChests: Long,
        coinDelta: Long,
        xpDelta: Long,
        killsDelta: Long = 0L,
        bossKillsDelta: Long = 0L,
        chestsDelta: Long = 0L
    ): RewardUpdate {
        val safeBaseCoins = serverCoins.coerceIn(0L, MAX_COINS)
        val boundedDelta = coinDelta.coerceIn(0L, MAX_REWARD_PER_UPDATE)
        val nextCoins = (safeBaseCoins + boundedDelta).coerceIn(0L, MAX_COINS)
        val safeBaseXp = serverXp.coerceIn(0L, MAX_XP)
        val nextXp = (safeBaseXp + xpDelta.coerceAtLeast(0L)).coerceIn(0L, MAX_XP)
        val nextLevel = (1L + nextXp / 200L).coerceIn(1L, MAX_LEVEL)
        return RewardUpdate(
            nextCoins = nextCoins,
            appliedCoins = nextCoins - safeBaseCoins,
            nextXp = nextXp,
            nextLevel = nextLevel,
            nextKills = serverKills.coerceAtLeast(0L) + killsDelta.coerceAtLeast(0L),
            nextBossKills = serverBossKills.coerceAtLeast(0L) + bossKillsDelta.coerceAtLeast(0L),
            nextChests = serverChests.coerceAtLeast(0L) + chestsDelta.coerceAtLeast(0L)
        )
    }

    fun computeAdminAdjust(rawServerCoins: Long, delta: Long): AdminCoinAdjustment {
        val safeDelta = delta.coerceIn(-MAX_COINS, MAX_COINS)
        if (safeDelta == 0L) {
            return AdminCoinAdjustment(
                nextCoins = rawServerCoins.coerceIn(0L, MAX_COINS),
                actualDelta = 0L,
                errorMessage = "Укажите сумму больше 0."
            )
        }
        if (safeDelta > 0L && rawServerCoins > MAX_COINS) {
            return AdminCoinAdjustment(
                nextCoins = rawServerCoins,
                actualDelta = 0L,
                errorMessage = "Баланс превышает лимит (${formatCoinCount(rawServerCoins)}). Сначала уменьшите или сбросьте до 0."
            )
        }
        if (safeDelta > 0L && rawServerCoins == MAX_COINS) {
            return AdminCoinAdjustment(
                nextCoins = MAX_COINS,
                actualDelta = 0L,
                errorMessage = "Достигнут макс. баланс: ${formatCoinCount(MAX_COINS)} 🪙"
            )
        }
        if (safeDelta < 0L && rawServerCoins <= 0L) {
            return AdminCoinAdjustment(
                nextCoins = 0L,
                actualDelta = 0L,
                errorMessage = "Баланс игрока уже 0 🪙"
            )
        }
        val base = rawServerCoins.coerceIn(0L, MAX_COINS)
        val nextCoins = (base + safeDelta).coerceIn(0L, MAX_COINS)
        return AdminCoinAdjustment(
            nextCoins = nextCoins,
            actualDelta = (nextCoins - rawServerCoins).coerceIn(-MAX_COINS, MAX_COINS),
            errorMessage = null
        )
    }

    fun computePurchaseBalance(serverCoins: Long, price: Long): Result<Long> {
        if (price < 0L) {
            return Result.failure(IllegalArgumentException("Некорректная цена товара."))
        }
        if (serverCoins > MAX_COINS) {
            return Result.failure(
                IllegalStateException(
                    "На балансе больше ${formatCoinCount(MAX_COINS)} 🪙 (${formatCoinCount(serverCoins)}) — уменьшите значение в базе или админ-панели."
                )
            )
        }
        if (serverCoins < 0L) {
            return Result.failure(
                IllegalStateException("Баланс в базе отрицательный ($serverCoins). Сбросьте его до 0 в админ-панели.")
            )
        }
        if (serverCoins < price) {
            val missing = price - serverCoins
            return Result.failure(
                IllegalStateException(
                    "Недостаточно монет: на сервере ${formatCoinCount(serverCoins)} 🪙, нужно ${formatCoinCount(price)} 🪙 (не хватает ${formatCoinCount(missing)})."
                )
            )
        }
        return Result.success((serverCoins - price).coerceAtLeast(0L))
    }

    fun computeUpgradeResult(serverCoins: Long, currentTierRaw: Long, cost: Long): UpgradeUpdate {
        if (currentTierRaw >= MAX_UPGRADE_TIER) {
            return UpgradeUpdate(
                nextCoins = serverCoins,
                nextTier = MAX_UPGRADE_TIER,
                cost = cost,
                errorMessage = "Достигнут максимальный уровень ($MAX_UPGRADE_TIER/$MAX_UPGRADE_TIER)."
            )
        }
        val currentTier = currentTierRaw.toInt().coerceIn(0, MAX_UPGRADE_TIER - 1)
        val balanceCheck = computePurchaseBalance(serverCoins, cost)
        if (balanceCheck.isFailure) {
            return UpgradeUpdate(
                nextCoins = serverCoins,
                nextTier = currentTier,
                cost = cost,
                errorMessage = balanceCheck.exceptionOrNull()?.message ?: "Недостаточно монет."
            )
        }
        return UpgradeUpdate(
            nextCoins = balanceCheck.getOrThrow(),
            nextTier = currentTier + 1,
            cost = cost,
            errorMessage = null
        )
    }

    fun formatCoinCount(value: Long): String {
        val neg = value < 0L
        val digits = if (value == Long.MIN_VALUE) "9223372036854775808" else kotlin.math.abs(value).toString()
        val grouped = digits.reversed().chunked(3).joinToString(" ").reversed()
        return if (neg) "-$grouped" else grouped
    }

    private val hexColorRegex = Regex("^#[0-9a-fA-F]{3,8}$")

    /**
     * Inspects a Firestore player document's raw fields against `firestore.rules`
     * `isValidPlayerProfile` constraints so PERMISSION_DENIED errors show the exact culprit.
     */
    fun diagnoseInvalidProfileFields(
        banned: Boolean?,
        nickname: String?,
        skinColor: String?,
        hairStyle: Long?,
        hairColor: String?,
        outfitColor: String?,
        coins: Long?,
        level: Long?,
        xp: Long?,
        upgrades: Map<String, Long?>,
        equippedWeaponId: String?,
        equippedArmorId: String?,
        role: String?
    ): List<String> {
        val issues = mutableListOf<String>()
        if (banned == true) issues.add("аккаунт заблокирован (banned=true)")
        if (nickname == null || nickname.length !in 2..20) {
            issues.add("никнейм должен быть 2–20 символов (сейчас: ${nickname?.length ?: "пусто"})")
        }
        if (skinColor == null || !hexColorRegex.matches(skinColor)) issues.add("некорректный skinColor")
        if (hairColor == null || !hexColorRegex.matches(hairColor)) issues.add("некорректный hairColor")
        if (outfitColor == null || !hexColorRegex.matches(outfitColor)) issues.add("некорректный outfitColor")
        if (hairStyle == null || hairStyle !in 0L..5L) issues.add("hairStyle вне диапазона 0..5")
        if (coins == null || coins !in 0L..MAX_COINS) {
            issues.add("coins вне диапазона 0..${formatCoinCount(MAX_COINS)} (сейчас: ${coins?.let(::formatCoinCount) ?: "не число"})")
        }
        if (level == null || level !in 1L..MAX_LEVEL) issues.add("level вне диапазона 1..$MAX_LEVEL (сейчас: $level)")
        if (xp == null || xp !in 0L..MAX_XP) {
            issues.add("xp вне диапазона 0..${formatCoinCount(MAX_XP)} (сейчас: ${xp?.let(::formatCoinCount) ?: "не число"})")
        }
        upgrades.forEach { (key, value) ->
            if (value == null || value !in 0L..MAX_UPGRADE_TIER.toLong()) {
                issues.add("$key вне диапазона 0..$MAX_UPGRADE_TIER (сейчас: $value)")
            }
        }
        if (equippedWeaponId.isNullOrEmpty() || equippedWeaponId.length > 64) {
            issues.add("некорректный equippedWeaponId")
        }
        if (equippedArmorId != null && equippedArmorId.length > 64) {
            issues.add("некорректный equippedArmorId")
        }
        if (role != "player" && role != "admin") {
            issues.add("role должно быть player или admin (сейчас: $role)")
        }
        return issues
    }

    val ALLOWED_CATEGORIES = setOf("WEAPON", "ARMOR", "CONSUMABLE", "DRONE", "COSMETIC")
    val ALLOWED_RARITIES = setOf("COMMON", "RARE", "EPIC", "LEGENDARY")

    private val invalidIdCharsRegex = Regex("[^a-zA-Z0-9_\\-]")

    /**
     * Generates a deterministic Firestore document ID so concurrent purchases or stale caches
     * cannot create duplicate non-consumable items or unnecessary duplicate consumable stacks.
     */
    fun inventoryDocId(category: String, itemDefId: String): String {
        val cleanId = itemDefId.trim().replace(invalidIdCharsRegex, "_").take(50).ifBlank { "item" }
        return if (category == "CONSUMABLE") "stack_$cleanId" else "owned_$cleanId"
    }

    /**
     * Prevents awarding PvP coins twice or immediately ending a rematch due to a stale
     * FINISHED snapshot emitted before the server resets the room back to ACTIVE.
     */
    fun shouldIgnoreStalePvpFinish(
        awaitingActiveReset: Boolean,
        roomStatus: String,
        hostScore: Long,
        guestScore: Long
    ): Boolean {
        if (!awaitingActiveReset) return false
        return roomStatus == "FINISHED" && (hostScore > 0L || guestScore > 0L)
    }
}
