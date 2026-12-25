package com.example.data.local

import android.content.Context
import com.example.data.model.EconomyMath
import com.example.data.model.GameCatalog
import com.example.data.model.InventoryItem
import com.example.data.model.PlayerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Purely local offline profile & inventory store backed by SharedPreferences.
 * Never touches Firebase Auth or Firestore so players can launch and play without internet.
 */
class OfflineGameStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<PlayerProfile> = _profile.asStateFlow()

    private val _inventory = MutableStateFlow(loadInventory())
    val inventory: StateFlow<List<InventoryItem>> = _inventory.asStateFlow()

    fun hasSavedProfile(): Boolean = prefs.getBoolean(KEY_INITIALIZED, false)

    fun saveAppearance(
        nickname: String,
        skinColor: String,
        hairStyle: Int,
        hairColor: String,
        outfitColor: String
    ): Result<Unit> {
        val cleanNick = nickname.trim().take(20).ifBlank { "Боец" }
        val updated = _profile.value.copy(
            nickname = cleanNick,
            skinColor = skinColor,
            hairStyle = hairStyle.coerceIn(0, 5),
            hairColor = hairColor,
            outfitColor = outfitColor
        )
        persistProfile(updated)
        return Result.success(Unit)
    }

    fun grantGameplayReward(
        coinDelta: Int,
        xpDelta: Int,
        killsDelta: Int = 0,
        bossKillsDelta: Int = 0,
        chestsDelta: Int = 0
    ): PlayerProfile {
        val cur = _profile.value
        val newXp = (cur.xp.coerceIn(0L, com.example.data.model.EconomyMath.MAX_XP) + xpDelta.coerceAtLeast(0).toLong())
            .coerceIn(0L, com.example.data.model.EconomyMath.MAX_XP)
        val newLevel = (1L + newXp / 200L).coerceIn(1L, com.example.data.model.EconomyMath.MAX_LEVEL)
        val nextCoins = (cur.coins.coerceIn(0L, com.example.data.model.EconomyMath.MAX_COINS) + coinDelta.coerceAtLeast(0).toLong())
            .coerceIn(0L, com.example.data.model.EconomyMath.MAX_COINS)
        val updated = cur.copy(
            coins = nextCoins,
            xp = newXp,
            level = newLevel,
            totalKills = cur.totalKills.coerceAtLeast(0L) + killsDelta.coerceAtLeast(0),
            bossKills = cur.bossKills.coerceAtLeast(0L) + bossKillsDelta.coerceAtLeast(0),
            chestsOpened = cur.chestsOpened.coerceAtLeast(0L) + chestsDelta.coerceAtLeast(0)
        )
        persistProfile(updated)
        return updated
    }

    fun addInventoryItem(
        itemDefId: String,
        name: String,
        category: String,
        rarity: String,
        damage: Int = 0,
        defense: Int = 0,
        bonusHp: Int = 0,
        quantityDelta: Long = 1L
    ) {
        val current = _inventory.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.itemDefId == itemDefId && category == "CONSUMABLE" }
        if (existingIdx >= 0) {
            val old = current[existingIdx]
            current[existingIdx] = old.copy(
                quantity = (old.quantity.coerceAtLeast(0L) + quantityDelta.coerceAtLeast(1L))
                    .coerceAtMost(com.example.data.model.EconomyMath.MAX_ITEM_QTY)
            )
        } else if (category != "CONSUMABLE" && current.any { it.itemDefId == itemDefId }) {
            return
        } else {
            current.add(
                InventoryItem(
                    docId = "off_${itemDefId}_${System.currentTimeMillis()}",
                    userId = OFFLINE_USER_ID,
                    itemDefId = itemDefId,
                    name = name,
                    category = category,
                    rarity = rarity,
                    damage = damage.coerceIn(0, 500).toLong(),
                    defense = defense.coerceIn(0, 200).toLong(),
                    bonusHp = bonusHp.coerceIn(0, 500).toLong(),
                    quantity = quantityDelta.coerceIn(1L, com.example.data.model.EconomyMath.MAX_ITEM_QTY),
                    equipped = false
                )
            )
        }
        persistInventory(current)
    }

    fun buyShopItem(
        itemDefId: String,
        name: String,
        category: String,
        rarity: String,
        damage: Int,
        defense: Int,
        bonusHp: Int,
        price: Int
    ): Result<Unit> {
        val cur = _profile.value
        val balRes = com.example.data.model.EconomyMath.computePurchaseBalance(cur.coins, price.toLong())
        if (balRes.isFailure) {
            return Result.failure(balRes.exceptionOrNull() ?: IllegalStateException("Не хватает монет"))
        }
        val existingConsumable = _inventory.value.firstOrNull { it.itemDefId == itemDefId && category == "CONSUMABLE" }
        if (existingConsumable != null && existingConsumable.quantity >= com.example.data.model.EconomyMath.MAX_ITEM_QTY) {
            return Result.failure(IllegalStateException("Максимум ${com.example.data.model.EconomyMath.MAX_ITEM_QTY} шт. этого предмета."))
        }
        if (category != "CONSUMABLE" && _inventory.value.any { it.itemDefId == itemDefId }) {
            return Result.failure(IllegalStateException("Уже куплено"))
        }
        persistProfile(cur.copy(coins = balRes.getOrThrow()))
        addInventoryItem(itemDefId, name, category, rarity, damage, defense, bonusHp, 1L)
        return Result.success(Unit)
    }

    fun buyUpgrade(statKey: String, cost: Int): Result<Unit> {
        val cur = _profile.value
        val currentTier = when (statKey) {
            "hpUpgrade" -> cur.hpUpgrade
            "damageUpgrade" -> cur.damageUpgrade
            "defenseUpgrade" -> cur.defenseUpgrade
            "speedUpgrade" -> cur.speedUpgrade
            else -> return Result.failure(IllegalArgumentException("Неизвестное улучшение"))
        }
        val upg = com.example.data.model.EconomyMath.computeUpgradeResult(cur.coins, currentTier, cost.toLong())
        if (upg.errorMessage != null) {
            return Result.failure(IllegalStateException(upg.errorMessage))
        }
        val updated = when (statKey) {
            "hpUpgrade" -> cur.copy(hpUpgrade = upg.nextTier.toLong(), coins = upg.nextCoins)
            "damageUpgrade" -> cur.copy(damageUpgrade = upg.nextTier.toLong(), coins = upg.nextCoins)
            "defenseUpgrade" -> cur.copy(defenseUpgrade = upg.nextTier.toLong(), coins = upg.nextCoins)
            "speedUpgrade" -> cur.copy(speedUpgrade = upg.nextTier.toLong(), coins = upg.nextCoins)
            else -> return Result.failure(IllegalArgumentException("Неизвестное улучшение"))
        }
        persistProfile(updated)
        return Result.success(Unit)
    }

    fun equipItem(item: InventoryItem, equip: Boolean): Result<Unit> {
        val list = _inventory.value.toMutableList()
        val curProfile = _profile.value
        when (item.category) {
            "WEAPON" -> {
                val eqId = if (equip) item.itemDefId else "rusty_pistol"
                for (i in list.indices) {
                    if (list[i].category == "WEAPON") {
                        list[i] = list[i].copy(
                            equipped = if (equip) list[i].docId == item.docId else list[i].itemDefId == "rusty_pistol"
                        )
                    }
                }
                persistInventory(list)
                persistProfile(curProfile.copy(equippedWeaponId = eqId))
            }
            "ARMOR" -> {
                for (i in list.indices) {
                    if (list[i].category == "ARMOR") {
                        list[i] = list[i].copy(equipped = equip && list[i].docId == item.docId)
                    }
                }
                val eqId = if (equip) item.itemDefId else ""
                persistInventory(list)
                persistProfile(curProfile.copy(equippedArmorId = eqId))
            }
        }
        return Result.success(Unit)
    }

    fun consumeItem(item: InventoryItem): Result<Unit> {
        val list = _inventory.value.toMutableList()
        val idx = list.indexOfFirst { it.docId == item.docId }
        if (idx < 0 || list[idx].quantity <= 0L) {
            return Result.failure(IllegalStateException("Предмет закончился"))
        }
        val nextQty = list[idx].quantity - 1L
        if (nextQty <= 0L) list.removeAt(idx) else list[idx] = list[idx].copy(quantity = nextQty)
        persistInventory(list)
        return Result.success(Unit)
    }

    private fun loadProfile(): PlayerProfile {
        val initialized = prefs.getBoolean(KEY_INITIALIZED, false)
        if (!initialized) {
            val fresh = PlayerProfile(
                userId = OFFLINE_USER_ID,
                nickname = "Боец",
                coins = 350L,
                equippedWeaponId = "rusty_pistol"
            )
            persistProfile(fresh)
            return fresh
        }
        return PlayerProfile(
            userId = OFFLINE_USER_ID,
            nickname = (prefs.getString("nickname", "Боец") ?: "Боец").trim().take(20).ifBlank { "Боец" },
            skinColor = prefs.getString("skinColor", "#F1C27D") ?: "#F1C27D",
            hairStyle = prefs.getInt("hairStyle", 0).coerceIn(0, 5),
            hairColor = prefs.getString("hairColor", "#1F2937") ?: "#1F2937",
            outfitColor = prefs.getString("outfitColor", "#00E5FF") ?: "#00E5FF",
            coins = prefs.getLong("coins", 350L).coerceIn(0L, EconomyMath.MAX_COINS),
            level = prefs.getLong("level", 1L).coerceIn(1L, EconomyMath.MAX_LEVEL),
            xp = prefs.getLong("xp", 0L).coerceIn(0L, EconomyMath.MAX_XP),
            hpUpgrade = prefs.getLong("hpUpgrade", 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
            speedUpgrade = prefs.getLong("speedUpgrade", 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
            damageUpgrade = prefs.getLong("damageUpgrade", 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
            defenseUpgrade = prefs.getLong("defenseUpgrade", 0L).coerceIn(0L, EconomyMath.MAX_UPGRADE_TIER.toLong()),
            equippedWeaponId = prefs.getString("equippedWeaponId", "rusty_pistol") ?: "rusty_pistol",
            equippedArmorId = prefs.getString("equippedArmorId", "") ?: "",
            totalKills = prefs.getLong("totalKills", 0L).coerceAtLeast(0L),
            bossKills = prefs.getLong("bossKills", 0L).coerceAtLeast(0L),
            chestsOpened = prefs.getLong("chestsOpened", 0L).coerceAtLeast(0L)
        )
    }

    private fun persistProfile(p: PlayerProfile) {
        prefs.edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString("nickname", p.nickname)
            .putString("skinColor", p.skinColor)
            .putInt("hairStyle", p.hairStyle)
            .putString("hairColor", p.hairColor)
            .putString("outfitColor", p.outfitColor)
            .putLong("coins", p.coins)
            .putLong("level", p.level)
            .putLong("xp", p.xp)
            .putLong("hpUpgrade", p.hpUpgrade)
            .putLong("speedUpgrade", p.speedUpgrade)
            .putLong("damageUpgrade", p.damageUpgrade)
            .putLong("defenseUpgrade", p.defenseUpgrade)
            .putString("equippedWeaponId", p.equippedWeaponId)
            .putString("equippedArmorId", p.equippedArmorId)
            .putLong("totalKills", p.totalKills)
            .putLong("bossKills", p.bossKills)
            .putLong("chestsOpened", p.chestsOpened)
            .apply()
        _profile.value = p
    }

    private fun loadInventory(): List<InventoryItem> {
        val raw = prefs.getString(KEY_INVENTORY, null)
        if (raw.isNullOrBlank()) {
            val starterWeapon = GameCatalog.weaponById("rusty_pistol")
            val starterMedkit = GameCatalog.consumableById("medkit_s")
            val starter = listOf(
                InventoryItem(
                    docId = "off_rusty_pistol",
                    userId = OFFLINE_USER_ID,
                    itemDefId = starterWeapon.id,
                    name = starterWeapon.name,
                    category = "WEAPON",
                    rarity = starterWeapon.rarity.name,
                    damage = starterWeapon.damage.toLong(),
                    quantity = 1L,
                    equipped = true
                ),
                InventoryItem(
                    docId = "off_medkit_s",
                    userId = OFFLINE_USER_ID,
                    itemDefId = starterMedkit?.id ?: "medkit_s",
                    name = starterMedkit?.name ?: "Аптечка и бинты",
                    category = "CONSUMABLE",
                    rarity = starterMedkit?.rarity?.name ?: "COMMON",
                    bonusHp = (starterMedkit?.healHp ?: 60).toLong(),
                    quantity = 3L,
                    equipped = false
                )
            )
            persistInventory(starter)
            return starter
        }
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        InventoryItem(
                            docId = o.optString("docId", "off_$i"),
                            userId = OFFLINE_USER_ID,
                            itemDefId = o.optString("itemDefId", ""),
                            name = o.optString("name", ""),
                            category = o.optString("category", "WEAPON"),
                            rarity = o.optString("rarity", "COMMON"),
                            damage = o.optLong("damage", 0L),
                            defense = o.optLong("defense", 0L),
                            bonusHp = o.optLong("bonusHp", 0L),
                            quantity = o.optLong("quantity", 1L),
                            equipped = o.optBoolean("equipped", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistInventory(items: List<InventoryItem>) {
        val arr = JSONArray()
        items.forEach { it ->
            arr.put(
                JSONObject()
                    .put("docId", it.docId)
                    .put("itemDefId", it.itemDefId)
                    .put("name", it.name)
                    .put("category", it.category)
                    .put("rarity", it.rarity)
                    .put("damage", it.damage)
                    .put("defense", it.defense)
                    .put("bonusHp", it.bonusHp)
                    .put("quantity", it.quantity)
                    .put("equipped", it.equipped)
            )
        }
        prefs.edit().putString(KEY_INVENTORY, arr.toString()).apply()
        _inventory.value = items
    }

    companion object {
        const val OFFLINE_USER_ID = "offline_local"
        private const val PREFS_NAME = "pixelstrike_offline_save"
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_INVENTORY = "inventory_json"
    }
}
