package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val nickname: String = "Боец",
    val skinColor: String = "#F1C27D",
    val hairStyle: Int = 0,
    val hairColor: String = "#1F2937",
    val outfitColor: String = "#00E5FF",
    val coins: Long = 250L,
    val level: Long = 1L,
    val xp: Long = 0L,
    val hpUpgrade: Long = 0L,
    val speedUpgrade: Long = 0L,
    val damageUpgrade: Long = 0L,
    val defenseUpgrade: Long = 0L,
    val equippedWeaponId: String = "rusty_pistol",
    val equippedArmorId: String = "cloth_vest",
    val totalKills: Long = 0L,
    val bossKills: Long = 0L,
    val chestsOpened: Long = 0L,
    val role: String = "player",
    val banned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val maxHp: Int
        get() {
            val armorHp = GameCatalog.armorById(equippedArmorId)?.bonusHp ?: 0
            return 100 + (hpUpgrade.toInt() * 25) + armorHp
        }

    val maxArmor: Int
        get() = (GameCatalog.armorById(equippedArmorId)?.shieldPoints ?: 0) + (defenseUpgrade.toInt() * 12)

    val defenseRating: Int
        get() = (GameCatalog.armorById(equippedArmorId)?.defense ?: 0) + (defenseUpgrade.toInt() * 6)

    val damageMultiplier: Float
        get() = 1f + (damageUpgrade.toInt() * 0.12f)

    val moveSpeed: Float
        get() = 230f * (1f + speedUpgrade.toInt() * 0.08f)
}

@Keep
@IgnoreExtraProperties
data class PlayerPrivateInfo(
    val userId: String = "",
    val email: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastLoginAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val itemDefId: String = "",
    val name: String = "",
    val category: String = "WEAPON",
    val rarity: String = "COMMON",
    val damage: Long = 0L,
    val defense: Long = 0L,
    val bonusHp: Long = 0L,
    val quantity: Long = 1L,
    val equipped: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val mapId: String = "ruins",
    val nickname: String = "Боец",
    val x: Double = 240.0,
    val y: Double = 240.0,
    val aimAngle: Double = 0.0,
    val hp: Long = 100L,
    val maxHp: Long = 100L,
    val armor: Long = 30L,
    val maxArmor: Long = 30L,
    val weaponId: String = "rusty_pistol",
    val skinColor: String = "#F1C27D",
    val hairStyle: Long = 0L,
    val hairColor: String = "#1F2937",
    val outfitColor: String = "#00E5FF",
    val shooting: Boolean = false,
    val alive: Boolean = true,
    val level: Long = 1L,
    val kills: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomChest(
    @DocumentId val docId: String = "",
    val mapId: String = "ruins",
    val x: Double = 0.0,
    val y: Double = 0.0,
    val tier: String = "WOOD",
    val opened: Boolean = false,
    val openedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomBoss(
    @DocumentId val docId: String = "",
    val mapId: String = "ruins",
    val bossType: String = "GOLEM",
    val name: String = "Босс",
    val x: Double = 800.0,
    val y: Double = 400.0,
    val hp: Long = 1200L,
    val maxHp: Long = 1200L,
    val phase: Long = 1L,
    val ability: String = "IDLE",
    val alive: Boolean = true,
    val lastAttackerUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomEvent(
    @DocumentId val docId: String = "",
    val mapId: String = "ruins",
    val userId: String = "",
    val nickname: String = "",
    val eventType: String = "JOIN",
    val x: Double = 0.0,
    val y: Double = 0.0,
    val angle: Double = 0.0,
    val weaponId: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val docId: String = "",
    val adminUid: String = "",
    val targetUserId: String = "",
    val targetNickname: String = "",
    val deltaCoins: Long = 0L,
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val nickname: String = "Боец",
    val level: Long = 1L,
    val totalKills: Long = 0L,
    val bossKills: Long = 0L,
    val bestWave: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerGift(
    @DocumentId val docId: String = "",
    val senderUid: String = "",
    val senderNick: String = "Боец",
    val recipientUid: String = "",
    val giftType: String = "COINS",
    val amount: Long = 50L,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PvpRoom(
    @DocumentId val docId: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostNick: String = "Хост",
    val guestUid: String = "",
    val guestNick: String = "",
    val status: String = "WAITING", // WAITING, ACTIVE, FINISHED
    val hostScore: Long = 0L,
    val guestScore: Long = 0L,
    val targetScore: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PvpPlayerState(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val nickname: String = "Боец",
    val x: Double = 180.0,
    val y: Double = 500.0,
    val aimAngle: Double = 0.0,
    val hp: Long = 100L,
    val maxHp: Long = 100L,
    val armor: Long = 30L,
    val maxArmor: Long = 30L,
    val weaponId: String = "rusty_pistol",
    val skinColor: String = "#F1C27D",
    val hairStyle: Long = 0L,
    val hairColor: String = "#1F2937",
    val outfitColor: String = "#65A30D",
    val shooting: Boolean = false,
    val alive: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PvpHitEvent(
    @DocumentId val docId: String = "",
    val senderUid: String = "",
    val targetUid: String = "",
    val eventType: String = "SHOT", // SHOT, HIT, KILL
    val damage: Long = 0L,
    val shotX: Double = 0.0,
    val shotY: Double = 0.0,
    val shotAngle: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)


