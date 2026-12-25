package com.example

import com.example.data.model.EconomyMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomyMathTest {

    @Test
    fun parseSafeLong_handlesNumbersStringsAndGarbage() {
        assertEquals(123L, EconomyMath.parseSafeLong(123L))
        assertEquals(456L, EconomyMath.parseSafeLong(456))
        assertEquals(789L, EconomyMath.parseSafeLong(789.9))
        assertEquals(8357152L, EconomyMath.parseSafeLong("8 357 152"))
        assertNull(EconomyMath.parseSafeLong(Double.NaN))
        assertNull(EconomyMath.parseSafeLong("abc"))
        assertNull(EconomyMath.parseSafeLong(null))
    }

    @Test
    fun chunkCoinDelta_splitsAboveFirestoreLimit() {
        assertEquals(listOf(0L), EconomyMath.chunkCoinDelta(0L))
        assertEquals(listOf(500L), EconomyMath.chunkCoinDelta(500L))
        assertEquals(listOf(5_000L, 5_000L, 2_345L), EconomyMath.chunkCoinDelta(12_345L))
    }

    @Test
    fun computeRewardResult_clampsCoinsAndXpToRulesMax() {
        val res = EconomyMath.computeRewardResult(
            serverCoins = EconomyMath.MAX_COINS - 100L,
            serverXp = EconomyMath.MAX_XP - 10L,
            serverKills = 5L,
            serverBossKills = 1L,
            serverChests = 2L,
            coinDelta = 500L,
            xpDelta = 100L,
            killsDelta = 3L,
            bossKillsDelta = 1L,
            chestsDelta = 1L
        )
        assertEquals(EconomyMath.MAX_COINS, res.nextCoins)
        assertEquals(100L, res.appliedCoins)
        assertEquals(EconomyMath.MAX_XP, res.nextXp)
        assertEquals(EconomyMath.MAX_LEVEL, res.nextLevel)
        assertEquals(8L, res.nextKills)
        assertEquals(2L, res.nextBossKills)
        assertEquals(3L, res.nextChests)
    }

    @Test
    fun computeRewardResult_bringsOverCapServerBalanceBackInRange() {
        val res = EconomyMath.computeRewardResult(
            serverCoins = 1_000_413_231L,
            serverXp = 100_500_000L,
            serverKills = 0L,
            serverBossKills = 0L,
            serverChests = 0L,
            coinDelta = 50L,
            xpDelta = 10L
        )
        assertEquals(EconomyMath.MAX_COINS, res.nextCoins)
        assertEquals(EconomyMath.MAX_XP, res.nextXp)
    }

    @Test
    fun computeAdminAdjust_handlesBoundaryConditions() {
        val addAtCap = EconomyMath.computeAdminAdjust(EconomyMath.MAX_COINS, 100L)
        assertNotNull(addAtCap.errorMessage)

        val addAboveCap = EconomyMath.computeAdminAdjust(1_000_413_231L, 100L)
        assertNotNull(addAboveCap.errorMessage)

        val takeAtZero = EconomyMath.computeAdminAdjust(0L, -100L)
        assertNotNull(takeAtZero.errorMessage)

        val takeAboveCap = EconomyMath.computeAdminAdjust(1_000_413_231L, -500_000L)
        assertNull(takeAboveCap.errorMessage)
        assertEquals(999_500_000L, takeAboveCap.nextCoins)

        val normalAdd = EconomyMath.computeAdminAdjust(8_000_000L, 357_152L)
        assertNull(normalAdd.errorMessage)
        assertEquals(8_357_152L, normalAdd.nextCoins)
        assertEquals(357_152L, normalAdd.actualDelta)

        val clampToZero = EconomyMath.computeAdminAdjust(50L, -200L)
        assertNull(clampToZero.errorMessage)
        assertEquals(0L, clampToZero.nextCoins)
        assertEquals(-50L, clampToZero.actualDelta)
    }

    @Test
    fun computePurchaseBalance_validatesPriceAndBalance() {
        assertTrue(EconomyMath.computePurchaseBalance(100L, -10L).isFailure)
        assertTrue(EconomyMath.computePurchaseBalance(1_000_000_001L, 100L).isFailure)
        assertTrue(EconomyMath.computePurchaseBalance(50L, 200L).isFailure)
        assertEquals(300L, EconomyMath.computePurchaseBalance(500L, 200L).getOrThrow())
    }

    @Test
    fun computeUpgradeResult_blocksMaxTierAndShortfall() {
        val maxed = EconomyMath.computeUpgradeResult(10_000L, 10L, 500L)
        assertNotNull(maxed.errorMessage)

        val broke = EconomyMath.computeUpgradeResult(100L, 2L, 500L)
        assertNotNull(broke.errorMessage)

        val ok = EconomyMath.computeUpgradeResult(1_000L, 2L, 500L)
        assertNull(ok.errorMessage)
        assertEquals(500L, ok.nextCoins)
        assertEquals(3, ok.nextTier)
    }

    @Test
    fun formatCoinCount_groupsThousands() {
        assertEquals("0", EconomyMath.formatCoinCount(0L))
        assertEquals("8 357 152", EconomyMath.formatCoinCount(8_357_152L))
        assertEquals("-1 000 000", EconomyMath.formatCoinCount(-1_000_000L))
    }

    @Test
    fun diagnoseInvalidProfileFields_detectsViolations() {
        val clean = EconomyMath.diagnoseInvalidProfileFields(
            banned = false,
            nickname = "slopa",
            skinColor = "#F1C27D",
            hairStyle = 0L,
            hairColor = "#1F2937",
            outfitColor = "#00E5FF",
            coins = 8_357_152L,
            level = 999L,
            xp = 40_883L,
            upgrades = mapOf("hpUpgrade" to 10L, "speedUpgrade" to 10L),
            equippedWeaponId = "rusty_pistol",
            equippedArmorId = "cloth_vest",
            role = "player"
        )
        assertTrue(clean.isEmpty())

        val bad = EconomyMath.diagnoseInvalidProfileFields(
            banned = true,
            nickname = "x",
            skinColor = "red",
            hairStyle = 9L,
            hairColor = "#1F2937",
            outfitColor = "#00E5FF",
            coins = 1_500_000_000L,
            level = 1000L,
            xp = 150_000_000L,
            upgrades = mapOf("hpUpgrade" to 11L),
            equippedWeaponId = "",
            equippedArmorId = "",
            role = "superadmin"
        )
        assertTrue(bad.size >= 7)
    }

    @Test
    fun inventoryDocId_isDeterministicAndSanitized() {
        assertEquals("stack_medkit_s", EconomyMath.inventoryDocId("CONSUMABLE", "medkit_s"))
        assertEquals("owned_plasma_rifle", EconomyMath.inventoryDocId("WEAPON", "plasma_rifle"))
        assertEquals("owned_neon_vest", EconomyMath.inventoryDocId("ARMOR", "neon_vest"))
        assertEquals("owned_bad_id__1", EconomyMath.inventoryDocId("DRONE", "bad/id..1"))
        assertEquals("stack_item", EconomyMath.inventoryDocId("CONSUMABLE", "   "))
    }

    @Test
    fun shouldIgnoreStalePvpFinish_blocksOldFinishedSnapshotOnRematch() {
        assertTrue(EconomyMath.shouldIgnoreStalePvpFinish(awaitingActiveReset = true, roomStatus = "FINISHED", hostScore = 5L, guestScore = 3L))
        assertTrue(EconomyMath.shouldIgnoreStalePvpFinish(awaitingActiveReset = true, roomStatus = "FINISHED", hostScore = 0L, guestScore = 5L))
        assertEquals(false, EconomyMath.shouldIgnoreStalePvpFinish(awaitingActiveReset = true, roomStatus = "ACTIVE", hostScore = 5L, guestScore = 3L))
        assertEquals(false, EconomyMath.shouldIgnoreStalePvpFinish(awaitingActiveReset = true, roomStatus = "FINISHED", hostScore = 0L, guestScore = 0L))
        assertEquals(false, EconomyMath.shouldIgnoreStalePvpFinish(awaitingActiveReset = false, roomStatus = "FINISHED", hostScore = 5L, guestScore = 2L))
    }
}
