package com.example.game

import com.example.data.model.BreakableWall
import com.example.data.model.ExtraCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.GameMapDef
import com.example.data.model.HeroClass
import com.example.data.model.PlayerProfile
import com.example.data.model.RoomBoss
import com.example.data.model.RoomChest
import com.example.data.model.TeleporterPair
import com.example.data.model.TrapPad
import com.example.data.model.WallRect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class EnemyKind { RUSHER, GUNNER, TANK, MINION }

data class GameEnemy(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var hp: Int,
    val maxHp: Int,
    var speed: Float,
    val damage: Int,
    val radius: Float,
    var angle: Float = 0f,
    var fireCooldown: Float = 1.2f,
    var hitFlash: Float = 0f,
    var slowTimer: Float = 0f,
    var aggroed: Boolean = false,
    var patrolAngle: Float = 0f,
    var patrolTimer: Float = 2f
)

data class BossEntity(
    var x: Float,
    var y: Float,
    var hp: Int,
    val maxHp: Int,
    var phase: Int = 1,
    var ability: String = "IDLE", // IDLE, CHARGE, BARRAGE, NOVA, SUMMON
    var alive: Boolean = true,
    var abilityTimer: Float = 2.8f,
    var telegraphTimer: Float = 0f,
    var chargeDirX: Float = 0f,
    var chargeDirY: Float = 0f,
    var novaRadius: Float = 0f,
    var hitFlash: Float = 0f,
    var slowTimer: Float = 0f,
    var isGolden: Boolean = false,
    var dirtySync: Boolean = false
)

data class RuntimeBreakable(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    var hp: Int,
    val maxHp: Int,
    val rewardCoins: Int,
    var broken: Boolean = false
)

data class WorldPing(
    val id: String,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Long,
    var life: Float = 11f
)

data class Bullet(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Int,
    val color: Long,
    val fromPlayer: Boolean,
    val radius: Float = 5f,
    var life: Float = 1.6f,
    val piercing: Boolean = false,
    val frostSlow: Boolean = false,
    val oneShot: Boolean = false,
    val ignoreWalls: Boolean = false,
    val hitIds: MutableSet<Int> = mutableSetOf()
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Long,
    val size: Float,
    var life: Float,
    val maxLife: Float
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Long,
    var life: Float = 0.85f
)

data class GroundDecal(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Long,
    var life: Float = 16f,
    val maxLife: Float = 16f,
    val isBones: Boolean = false
)

data class LootResult(
    val chestId: String,
    val coins: Int,
    val xp: Int,
    val itemDefId: String?,
    val itemName: String?,
    val itemCategory: String?,
    val itemRarity: String?,
    val itemDamage: Int = 0,
    val itemDefense: Int = 0,
    val itemBonusHp: Int = 0,
    val summary: String
)

class GameCallbacks(
    val onEnemyKilled: (coins: Int, xp: Int, x: Float, y: Float) -> Unit,
    val onBossKilled: (bossName: String, coins: Int, xp: Int, x: Float, y: Float) -> Unit,
    val onChestOpened: (LootResult) -> Unit,
    val onPlayerShot: (x: Float, y: Float, angle: Float, weaponId: String) -> Unit,
    val onMapWiped: (coins: Int, xp: Int, kills: Int, bossKilled: Boolean, bossName: String, bx: Float, by: Float) -> Unit = { _, _, _, _, _, _, _ -> },
    val onWaveCleared: (wave: Int, coins: Int, xp: Int) -> Unit = { _, _, _ -> },
    val onBreakableCoins: (coins: Int, xp: Int) -> Unit = { _, _ -> }
)

class GameEngine(private val callbacks: GameCallbacks) {
    var mapDef: GameMapDef = GameCatalog.maps.first()
        private set

    // Player runtime state
    var playerX = 240f
    var playerY = 1340f
    var aimAngle = 0f
    var walkCycle = 0f
    var isMoving = false
    var hp = 115
    var maxHp = 115
    var armor = 30
    var maxArmor = 30
    var ammoInMag = 12
    var maxAmmo = 12
    var reloadTimer = 0f
    var fireCooldown = 0f
    var hitFlash = 0f
    var shieldRegenDelay = 0f
    var alive = true
    var respawnTimer = 0f
    var muzzleFlash = 0f
    var screenShake = 0f
    var sessionKills = 0
    var nearbyChestId: String? = null
    var lastWeaponId = "rusty_pistol"
    var godMode = false
    // Owner-only superpowers (strictly gated by ognenuidrakon@gmail.com)
    var ownerNoclip = false
    var ownerSuperSpeed = false
    var ownerRapidFire = false
    var ownerWallbang = false
    var frameTick = 0L

    // Hero class & active Ultimate state
    var heroClass: HeroClass = HeroClass.ASSAULT
    var ultCooldown = 0f
    var dashTimer = 0f
    var dashDirX = 0f
    var dashDirY = 0f
    var domeTimer = 0f
    var rageTimer = 0f

    // Companion Drone & Cosmetics
    var equippedDroneId: String = ""
    var equippedWingsId: String = ""
    var equippedAuraId: String = ""
    var equippedTrailId: String = ""
    var droneX = 240f
    var droneY = 1300f
    var droneAngle = 0f
    private var droneFireCooldown = 0f
    private var droneOrbitAngle = 0f
    private var trailTimer = 0f

    // Teleporters, Traps, Breakables, Pings, Waves
    var teleporters: List<TeleporterPair> = emptyList()
    var traps: List<TrapPad> = emptyList()
    val breakables = mutableListOf<RuntimeBreakable>()
    val worldPings = mutableListOf<WorldPing>()
    private var teleportCooldown = 0f
    private var trapHitCooldown = 0f
    var worldTimeSec = 0f

    // Survival wave state
    var survivalWave = 1
    var waveBannerTimer = 0f
    var allyOnlineCount = 0

    // --- NEW GAMEPLAY MECHANICS STATE ---
    // 1. Tactical Dodge / Dash Roll (available to ALL classes!)
    var dodgeCooldown = 0f
    val dodgeMaxCooldown = 3.5f
    var dodgeTimer = 0f
    private var dodgeDirX = 0f
    private var dodgeDirY = 0f

    // 2. Frag Grenade throwable
    var grenadeCooldown = 0f
    val grenadeMaxCooldown = 8.0f
    val grenades = mutableListOf<ActiveGrenade>()
    val shockwaves = mutableListOf<ShockwaveRing>()

    // 3. Kill Combo Multiplier (x1..x5)
    var comboCount = 0
    var comboTimer = 0f
    val comboMaxTime = 4.5f
    val comboTier: Int get() = comboCount.coerceIn(0, 5)
    val comboCoinMult: Float get() = 1f + comboTier * 0.2f

    // 4. Live Ground Pickups & Buffs
    val pickups = mutableListOf<GroundPickup>()
    var turboTimer = 0f
    var magnetTimer = 0f

    // 5. Explosive Red Barrels (chain-reaction explosions!)
    val barrels = mutableListOf<ExplosiveBarrel>()

    // 6. Dynamic Arena Mini-Events
    var activeEvent: ArenaEventKind = ArenaEventKind.NONE
    var eventTimer = 0f
    var eventBannerText = ""
    var eventBannerTimer = 0f
    private var nextEventCooldown = 28f

    private var nextDynamicId = 1

    // World entities
    val enemies = mutableListOf<GameEnemy>()
    val bullets = mutableListOf<Bullet>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()
    val decals = mutableListOf<GroundDecal>()
    val chests = mutableListOf<RoomChest>()
    var boss = BossEntity(1180f, 380f, 1200, 1200)

    // Exploration fog-of-war (24x24 grid per map)
    private val exploredByMap = mutableMapOf<String, BooleanArray>()
    val gridSize = 24

    private var nextEnemyId = 1
    private var enemyRespawnTimer = 8f
    private var bossSyncThrottle = 0f
    private var shotEventThrottle = 0f

    fun isSurvivalMode(): Boolean = mapDef.id == "survival_arena"

    fun isTrapActive(t: TrapPad): Boolean {
        val cycle = ((worldTimeSec + t.phaseOffset) % t.cycleSec) / t.cycleSec
        return cycle >= 0.62f
    }

    fun isTrapWarning(t: TrapPad): Boolean {
        val cycle = ((worldTimeSec + t.phaseOffset) % t.cycleSec) / t.cycleSec
        return cycle in 0.42f..0.62f
    }

    fun loadMap(newMap: GameMapDef, profile: PlayerProfile) {
        mapDef = newMap
        playerX = newMap.playerSpawnX
        playerY = newMap.playerSpawnY
        droneX = playerX - 36f
        droneY = playerY - 36f
        applyProfileStats(profile, healToFull = true)
        enemies.clear()
        bullets.clear()
        particles.clear()
        decals.clear()
        floatingTexts.clear()
        worldPings.clear()
        ultCooldown = 0f
        dashTimer = 0f
        domeTimer = 0f
        rageTimer = 0f
        teleportCooldown = 0f
        trapHitCooldown = 0f
        survivalWave = 1
        waveBannerTimer = if (newMap.id == "survival_arena") 2.6f else 0f

        // Reset new mechanics cleanly for the map
        dodgeCooldown = 0f
        dodgeTimer = 0f
        grenadeCooldown = 0f
        grenades.clear()
        shockwaves.clear()
        pickups.clear()
        turboTimer = 0f
        magnetTimer = 0f
        comboCount = 0
        comboTimer = 0f
        activeEvent = ArenaEventKind.NONE
        eventTimer = 0f
        eventBannerText = ""
        eventBannerTimer = 0f
        nextEventCooldown = 26f
        spawnExplosiveBarrels(if (newMap.id == "survival_arena") 12 else 18)

        teleporters = ExtraCatalog.teleportersForMap(newMap.id)
        traps = ExtraCatalog.trapsForMap(newMap.id)
        breakables.clear()
        ExtraCatalog.breakablesForMap(newMap.id).forEach { bw ->
            breakables.add(RuntimeBreakable(bw.id, bw.x, bw.y, bw.w, bw.h, bw.maxHp, bw.maxHp, bw.rewardCoins))
        }

        // 18% chance to spawn a rare Golden Boss with massive coin reward
        val goldenRoll = !isSurvivalMode() && Random.nextInt(100) < 18
        boss = BossEntity(
            x = newMap.bossSpawnX,
            y = newMap.bossSpawnY,
            hp = if (goldenRoll) (newMap.bossMaxHp * 1.25f).toInt() else newMap.bossMaxHp,
            maxHp = if (goldenRoll) (newMap.bossMaxHp * 1.25f).toInt() else newMap.bossMaxHp,
            alive = !isSurvivalMode(),
            isGolden = goldenRoll
        )
        chests.clear()
        newMap.chestSpawns.forEach { sp ->
            chests.add(RoomChest(docId = sp.id, mapId = newMap.id, x = sp.x.toDouble(), y = sp.y.toDouble(), tier = sp.tier, opened = false))
        }
        if (isSurvivalMode()) {
            spawnWaveEnemies(8)
            floatingTexts.add(FloatingText(playerX, playerY - 48f, "ВОЛНА 1!", 0xFFFFB800L, 1.8f))
        } else {
            spawnWaveEnemies(18 + newMap.difficulty * 3)
            if (goldenRoll) {
                floatingTexts.add(FloatingText(playerX, playerY - 52f, "РЕДКИЙ ЗОЛОТОЙ БОСС (×5)!", 0xFFFFB800L, 2.2f))
            }
        }
        markExplored(playerX, playerY)
    }

    fun applyProfileStats(profile: PlayerProfile, healToFull: Boolean = false) {
        val weapon = GameCatalog.weaponById(profile.equippedWeaponId)
        val oldMaxHp = maxHp
        maxHp = profile.maxHp
        maxArmor = profile.maxArmor
        if (lastWeaponId != weapon.id) {
            lastWeaponId = weapon.id
            maxAmmo = weapon.magSize
            ammoInMag = weapon.magSize
            reloadTimer = 0f
            fireCooldown = 0f
        } else {
            maxAmmo = weapon.magSize
            ammoInMag = ammoInMag.coerceAtMost(maxAmmo)
        }
        if (healToFull) {
            hp = maxHp
            armor = maxArmor
            alive = true
            respawnTimer = 0f
        } else if (maxHp > oldMaxHp) {
            hp = (hp + (maxHp - oldMaxHp)).coerceAtMost(maxHp)
        } else {
            hp = hp.coerceAtMost(maxHp)
        }
        armor = armor.coerceAtMost(maxArmor)
    }

    fun triggerUlt(profile: PlayerProfile): Boolean {
        if (!alive || ultCooldown > 0f) return false
        ultCooldown = heroClass.cooldownSec
        when (heroClass) {
            HeroClass.ASSAULT -> {
                val radius = 260f
                val dmg = (140 * profile.damageMultiplier).toInt().coerceAtLeast(100)
                spawnBurst(playerX, playerY, heroClass.color, 34)
                screenShake = max(screenShake, 12f)
                floatingTexts.add(FloatingText(playerX, playerY - 40f, "УДАРНАЯ ВОЛНА!", heroClass.color, 1.1f))
                enemies.forEach { e ->
                    val d = hypot(e.x - playerX, e.y - playerY)
                    if (d < radius) {
                        e.hp = (e.hp - dmg).coerceAtLeast(0)
                        e.hitFlash = 0.2f
                        e.aggroed = true
                        val ang = atan2(e.y - playerY, e.x - playerX)
                        val pushed = resolveCircleWalls(e.x + cos(ang) * 70f, e.y + sin(ang) * 70f, e.radius)
                        e.x = pushed.first; e.y = pushed.second
                        floatingTexts.add(FloatingText(e.x, e.y - e.radius, "-$dmg", heroClass.color))
                    }
                }
                if (boss.alive && hypot(boss.x - playerX, boss.y - playerY) < radius + 36f) {
                    val bdmg = (dmg * 1.4f).toInt()
                    boss.hp = (boss.hp - bdmg).coerceAtLeast(0)
                    boss.hitFlash = 0.18f
                    boss.dirtySync = true
                    floatingTexts.add(FloatingText(boss.x, boss.y - 44f, "-$bdmg", heroClass.color))
                    if (boss.hp <= 0) handleBossDefeated()
                }
            }
            HeroClass.PHANTOM -> {
                dashTimer = 0.24f
                dashDirX = cos(aimAngle)
                dashDirY = sin(aimAngle)
                spawnBurst(playerX, playerY, heroClass.color, 18)
                floatingTexts.add(FloatingText(playerX, playerY - 36f, "РЫВОК!", heroClass.color, 0.9f))
            }
            HeroClass.ENGINEER -> {
                domeTimer = 4.5f
                armor = (armor + 70).coerceAtMost(maxArmor)
                spawnBurst(playerX, playerY, heroClass.color, 22)
                floatingTexts.add(FloatingText(playerX, playerY - 40f, "ЩИТ-КУПОЛ!", heroClass.color, 1.1f))
            }
            HeroClass.BLITZ -> {
                rageTimer = 4.5f
                ammoInMag = maxAmmo
                reloadTimer = 0f
                spawnBurst(playerX, playerY, heroClass.color, 24)
                floatingTexts.add(FloatingText(playerX, playerY - 40f, "ЯРОСТЬ ОГНЯ!", heroClass.color, 1.1f))
            }
        }
        return true
    }

    fun triggerDodge(joyX: Float, joyY: Float): Boolean {
        if (!alive || dodgeCooldown > 0f || dodgeTimer > 0f) return false
        val mag = hypot(joyX, joyY)
        if (mag > 0.15f) {
            dodgeDirX = joyX / mag
            dodgeDirY = joyY / mag
        } else {
            dodgeDirX = cos(aimAngle)
            dodgeDirY = sin(aimAngle)
        }
        dodgeTimer = 0.24f
        dodgeCooldown = dodgeMaxCooldown
        spawnBurst(playerX, playerY, 0xFF00E5FFL, 14)
        floatingTexts.add(FloatingText(playerX, playerY - 34f, "ПЕРЕКАТ!", 0xFF00E5FFL, 0.7f))
        return true
    }

    fun triggerGrenade(profile: PlayerProfile): Boolean {
        if (!alive || grenadeCooldown > 0f) return false
        grenadeCooldown = grenadeMaxCooldown
        var tx = playerX + cos(aimAngle) * 240f
        var ty = playerY + sin(aimAngle) * 240f
        var bestD = 340f
        enemies.forEach { e ->
            val d = hypot(e.x - playerX, e.y - playerY)
            if (d in 60f..bestD) {
                bestD = d
                tx = e.x
                ty = e.y
            }
        }
        if (boss.alive) {
            val bd = hypot(boss.x - playerX, boss.y - playerY)
            if (bd in 80f..bestD) {
                tx = boss.x
                ty = boss.y
            }
        }
        val safeTarget = resolveCircleWalls(
            tx.coerceIn(60f, mapDef.worldSize - 60f),
            ty.coerceIn(60f, mapDef.worldSize - 60f),
            12f
        )
        val dmg = ((165 + mapDef.difficulty * 35) * profile.damageMultiplier).toInt()
        grenades.add(
            ActiveGrenade(
                id = nextDynamicId++,
                startX = playerX,
                startY = playerY,
                targetX = safeTarget.first,
                targetY = safeTarget.second,
                blastRadius = 175f,
                damage = dmg
            )
        )
        floatingTexts.add(FloatingText(playerX, playerY - 38f, "ГРАНАТА!", 0xFFF97316L, 0.8f))
        return true
    }

    fun addOrRefreshWorldPing(id: String, x: Float, y: Float, text: String, color: Long) {
        if (worldPings.any { it.id == id }) return
        worldPings.add(WorldPing(id, x, y, text, color, 11f))
        if (worldPings.size > 6) worldPings.removeAt(0)
    }

    fun applyRemoteChests(remote: List<RoomChest>) {
        val matching = remote.filter { it.mapId == mapDef.id }
        if (matching.isEmpty()) return
        val localAirdrops = chests.filter { it.docId.startsWith("airdrop_") && !it.opened }
        chests.clear()
        chests.addAll(matching)
        chests.addAll(localAirdrops)
    }

    fun applyRemoteBoss(remote: RoomBoss?) {
        if (remote == null || remote.mapId != mapDef.id) return
        // Prefer lower HP (shared co-op damage) or respawn when remote is alive & local was dead
        if (!remote.alive && boss.alive) {
            boss.hp = 0
            boss.alive = false
            boss.phase = 3
        } else if (remote.alive && !boss.alive) {
            boss.hp = remote.hp.toInt().coerceIn(0, boss.maxHp)
            boss.alive = true
            boss.x = remote.x.toFloat()
            boss.y = remote.y.toFloat()
            boss.phase = remote.phase.toInt().coerceIn(1, 3)
        } else if (remote.hp < boss.hp && !boss.dirtySync) {
            boss.hp = remote.hp.toInt().coerceIn(0, boss.maxHp)
            boss.phase = remote.phase.toInt().coerceIn(1, 3)
        }
    }

    fun exploredGrid(): BooleanArray =
        exploredByMap.getOrPut(mapDef.id) { BooleanArray(gridSize * gridSize) }

    fun explorationPercent(): Int {
        val grid = exploredGrid()
        val count = grid.count { it }
        return ((count * 100f) / grid.size).toInt().coerceIn(0, 100)
    }

    private fun markExplored(wx: Float, wy: Float) {
        val grid = exploredGrid()
        val cellSize = mapDef.worldSize / gridSize
        val cx = (wx / cellSize).toInt().coerceIn(0, gridSize - 1)
        val cy = (wy / cellSize).toInt().coerceIn(0, gridSize - 1)
        for (dy in -2..2) {
            for (dx in -2..2) {
                if (dx * dx + dy * dy > 5) continue
                val nx = cx + dx
                val ny = cy + dy
                if (nx in 0 until gridSize && ny in 0 until gridSize) {
                    grid[ny * gridSize + nx] = true
                }
            }
        }
    }

    fun startReload(profile: PlayerProfile) {
        if (!alive || reloadTimer > 0f) return
        val w = GameCatalog.weaponById(profile.equippedWeaponId)
        if (ammoInMag < w.magSize) {
            reloadTimer = w.reloadSec
        }
    }

    fun instantRespawn() {
        val safe = resolveCircleWalls(mapDef.playerSpawnX, mapDef.playerSpawnY, 18f)
        playerX = safe.first
        playerY = safe.second
        hp = maxHp
        armor = maxArmor
        ammoInMag = maxAmmo
        reloadTimer = 0f
        alive = true
        respawnTimer = 0f
        hitFlash = 0f
        spawnBurst(playerX, playerY, 0xFF00E5FFL, 14)
    }

    fun healPlayer(addHp: Int, addArmor: Int) {
        if (!alive) return
        if (addHp > 0) {
            hp = (hp + addHp).coerceAtMost(maxHp)
            floatingTexts.add(FloatingText(playerX, playerY - 26f, "+$addHp HP", 0xFF22C55EL))
        }
        if (addArmor > 0) {
            armor = (armor + addArmor).coerceAtMost(maxArmor)
            floatingTexts.add(FloatingText(playerX, playerY - 40f, "+$addArmor ЩИТ", 0xFF00E5FFL))
        }
        spawnBurst(playerX, playerY, 0xFF22C55EL, 10)
    }

    fun interactWithNearbyChest(): String? {
        val cid = nearbyChestId ?: return null
        val idx = chests.indexOfFirst { it.docId == cid && !it.opened }
        if (idx < 0) return null
        val chest = chests[idx]
        chests[idx] = chest.copy(opened = true)
        val loot = rollChestLoot(chest)
        spawnBurst(chest.x.toFloat(), chest.y.toFloat(), 0xFFFFB800L, 18)
        floatingTexts.add(FloatingText(chest.x.toFloat(), chest.y.toFloat() - 28f, loot.summary, 0xFFFFB800L, 1.4f))
        callbacks.onChestOpened(loot)
        return cid
    }

    fun wipeAllOnMap(): Int {
        val enemyList = enemies.toList()
        var totalCoins = 0
        var totalXp = 0
        var killed = 0
        enemyList.forEach { e ->
            spawnBurst(e.x, e.y, 0xFFD946EFL, 14)
            floatingTexts.add(FloatingText(e.x, e.y - 18f, "СТЁРТО!", 0xFFD946EFL))
            totalCoins += enemyCoinReward(e.kind)
            totalXp += 25 + mapDef.difficulty * 10
            killed++
        }
        enemies.clear()

        var bossKilled = false
        val bx = boss.x
        val by = boss.y
        if (boss.alive) {
            boss.hp = 0
            boss.alive = false
            boss.phase = 3
            boss.dirtySync = true
            bossKilled = true
            killed += 1
            spawnBurst(bx, by, 0xFFD946EFL, 44)
            floatingTexts.add(FloatingText(bx, by - 52f, "КАРТА ЗАЧИЩЕНА!", 0xFFFFB800L, 1.8f))
            totalCoins += bossCoinReward()
            totalXp += 200 + mapDef.difficulty * 60
        }
        sessionKills += killed
        screenShake = 16f
        spawnBurst(playerX, playerY, 0xFFD946EFL, 28)
        if (killed > 0) {
            callbacks.onMapWiped(
                totalCoins.coerceAtMost(5000),
                totalXp,
                killed,
                bossKilled,
                mapDef.bossName,
                bx,
                by
            )
        }
        return killed
    }

    fun teleportToBoss(): Boolean {
        if (!boss.alive) return false
        spawnBurst(playerX, playerY, 0xFF00E5FFL, 18)
        val rawX = boss.x - 110f
        val rawY = boss.y + 40f
        val target = if (ownerNoclip) {
            rawX.coerceIn(38f, mapDef.worldSize - 38f) to rawY.coerceIn(38f, mapDef.worldSize - 38f)
        } else {
            resolveCircleWalls(rawX, rawY, 18f)
        }
        playerX = target.first
        playerY = target.second
        spawnBurst(playerX, playerY, 0xFF00E5FFL, 22)
        floatingTexts.add(FloatingText(playerX, playerY - 36f, "БЛИНК К БОССУ!", 0xFF00E5FFL, 1.1f))
        markExplored(playerX, playerY)
        return true
    }

    fun fullHealOwner() {
        alive = true
        respawnTimer = 0f
        hp = maxHp
        armor = maxArmor
        ammoInMag = maxAmmo
        reloadTimer = 0f
        spawnBurst(playerX, playerY, 0xFF65A30DL, 20)
        floatingTexts.add(FloatingText(playerX, playerY - 36f, "FULL HP + БРОНЯ!", 0xFF65A30DL, 1.2f))
    }

    fun spawnGoldenBossNow() {
        val gHp = (mapDef.bossMaxHp * 1.25f).toInt()
        boss = BossEntity(
            x = mapDef.bossSpawnX,
            y = mapDef.bossSpawnY,
            hp = gHp,
            maxHp = gHp,
            alive = true,
            phase = 1,
            dirtySync = true,
            isGolden = true
        )
        spawnBurst(boss.x, boss.y, 0xFFFFB800L, 36)
        floatingTexts.add(FloatingText(playerX, playerY - 46f, "ЗОЛОТОЙ БОСС ПРИЗВАН!", 0xFFFFB800L, 1.6f))
    }

    private fun enemyCoinReward(kind: EnemyKind): Int {
        val base = when (kind) {
            EnemyKind.TANK -> 42 + mapDef.difficulty * 12
            EnemyKind.GUNNER -> 28 + mapDef.difficulty * 8
            EnemyKind.MINION -> 14 + mapDef.difficulty * 4
            EnemyKind.RUSHER -> 20 + mapDef.difficulty * 6
        }
        val droneMult = 1f + (ExtraCatalog.droneById(equippedDroneId)?.coinBonusPct ?: 0) / 100f
        val eventMult = if (activeEvent == ArenaEventKind.HORDE) 1.5f else 1f
        return (base * mapDef.coinMultiplier * droneMult * comboCoinMult * eventMult).toInt().coerceIn(10, 1800)
    }

    private fun bossCoinReward(): Int {
        val base = 240 + mapDef.difficulty * 95
        val goldenMult = if (boss.isGolden) 3.5f else 1f
        val coopMult = if (allyOnlineCount > 0) 1.25f else 1f
        return (base * mapDef.coinMultiplier * goldenMult * coopMult).toInt().coerceIn(200, 4900)
    }

    private fun handleBossDefeated() {
        boss.alive = false
        sessionKills += 3
        screenShake = 14f
        spawnBurst(boss.x, boss.y, if (boss.isGolden) 0xFFFFB800L else 0xFFFF6D00L, 42)
        val rewardCoins = bossCoinReward()
        val label = if (boss.isGolden) "ЗОЛОТОЙ БОСС! +${rewardCoins}🪙" else "БОСС ПОВЕРЖЕН! +${rewardCoins}🪙"
        floatingTexts.add(FloatingText(boss.x, boss.y - 52f, label, 0xFFFFB800L, 2.0f))
        callbacks.onBossKilled(if (boss.isGolden) "Золотой ${mapDef.bossName}" else mapDef.bossName, rewardCoins, 180 + mapDef.difficulty * 60, boss.x, boss.y)
    }

    private fun rollChestLoot(chest: RoomChest): LootResult {
        val mult = mapDef.coinMultiplier
        val droneMult = 1f + (ExtraCatalog.droneById(equippedDroneId)?.coinBonusPct ?: 0) / 100f
        val coinBase = (when (chest.tier) {
            "GOLD" -> Random.nextInt(140, 260)
            "SILVER" -> Random.nextInt(70, 145)
            else -> Random.nextInt(35, 85)
        } * mult * droneMult).toInt().coerceIn(30, 3000)
        val xp = when (chest.tier) {
            "GOLD" -> 90 + mapDef.difficulty * 25
            "SILVER" -> 50 + mapDef.difficulty * 15
            else -> 25 + mapDef.difficulty * 8
        }
        val roll = Random.nextInt(100)
        return when {
            chest.tier == "GOLD" && roll < 55 -> {
                val w = GameCatalog.weapons.filter { it.price >= 480 && !it.oneShot && !it.adminOnly }.random()
                LootResult(chest.docId, coinBase, xp, w.id, w.name, "WEAPON", w.rarity.name, itemDamage = w.damage, summary = "+${w.name} +${coinBase}🪙")
            }
            chest.tier == "GOLD" && roll < 88 -> {
                val a = GameCatalog.armors.filter { it.price >= 300 }.random()
                LootResult(chest.docId, coinBase, xp, a.id, a.name, "ARMOR", a.rarity.name, itemDefense = a.defense, itemBonusHp = a.bonusHp, summary = "+${a.name} +${coinBase}🪙")
            }
            chest.tier == "SILVER" && roll < 40 -> {
                val w = GameCatalog.weapons.filter { it.price in 300..900 && !it.oneShot && !it.adminOnly }.random()
                LootResult(chest.docId, coinBase, xp, w.id, w.name, "WEAPON", w.rarity.name, itemDamage = w.damage, summary = "+${w.name} +${coinBase}🪙")
            }
            roll < 80 -> {
                val c = GameCatalog.consumables.random()
                LootResult(chest.docId, coinBase, xp, c.id, c.name, "CONSUMABLE", c.rarity.name, itemBonusHp = c.healHp, itemDefense = c.healArmor, summary = "+${c.name} +${coinBase}🪙")
            }
            else -> LootResult(chest.docId, coinBase, xp, null, null, null, null, summary = "+${coinBase}🪙")
        }
    }

    fun step(
        dtRaw: Float,
        joyX: Float,
        joyY: Float,
        isFiring: Boolean,
        profile: PlayerProfile,
        aimJoyX: Float = 0f,
        aimJoyY: Float = 0f
    ): Boolean {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        frameTick++
        worldTimeSec += dt
        if (screenShake > 0f) screenShake = max(0f, screenShake - dt * 28f)
        if (muzzleFlash > 0f) muzzleFlash = max(0f, muzzleFlash - dt)
        if (hitFlash > 0f) hitFlash = max(0f, hitFlash - dt)
        if (bossSyncThrottle > 0f) bossSyncThrottle = max(0f, bossSyncThrottle - dt)
        if (shotEventThrottle > 0f) shotEventThrottle = max(0f, shotEventThrottle - dt)
        if (ultCooldown > 0f) ultCooldown = max(0f, ultCooldown - dt)
        if (domeTimer > 0f) domeTimer = max(0f, domeTimer - dt)
        if (rageTimer > 0f) rageTimer = max(0f, rageTimer - dt)
        if (teleportCooldown > 0f) teleportCooldown = max(0f, teleportCooldown - dt)
        if (trapHitCooldown > 0f) trapHitCooldown = max(0f, trapHitCooldown - dt)
        if (waveBannerTimer > 0f) waveBannerTimer = max(0f, waveBannerTimer - dt)
        if (dodgeCooldown > 0f) dodgeCooldown = max(0f, dodgeCooldown - dt)
        if (grenadeCooldown > 0f) grenadeCooldown = max(0f, grenadeCooldown - dt)
        if (turboTimer > 0f) turboTimer = max(0f, turboTimer - dt)
        if (magnetTimer > 0f) magnetTimer = max(0f, magnetTimer - dt)
        if (eventBannerTimer > 0f) eventBannerTimer = max(0f, eventBannerTimer - dt)
        if (comboTimer > 0f) {
            comboTimer = max(0f, comboTimer - dt)
            if (comboTimer <= 0f) comboCount = 0
        }

        // Keep runtime lists strictly bounded for stable 60 FPS on phones
        if (floatingTexts.size > 24) floatingTexts.subList(0, floatingTexts.size - 24).clear()
        if (particles.size > 90) particles.subList(0, particles.size - 90).clear()
        if (bullets.size > 90) bullets.subList(0, bullets.size - 90).clear()
        if (pickups.size > 24) pickups.subList(0, pickups.size - 24).clear()
        if (shockwaves.size > 10) shockwaves.subList(0, shockwaves.size - 10).clear()

        worldPings.forEach { it.life -= dt }
        worldPings.removeAll { it.life <= 0f }

        // Update particles & floating texts even when dead
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.92f
            p.vy *= 0.92f
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }

        val ftIter = floatingTexts.iterator()
        while (ftIter.hasNext()) {
            val ft = ftIter.next()
            ft.y -= 36f * dt
            ft.life -= dt
            if (ft.life <= 0f) ftIter.remove()
        }

        val dIter = decals.iterator()
        while (dIter.hasNext()) {
            val d = dIter.next()
            d.life -= dt
            if (d.life <= 0f) dIter.remove()
        }

        if (!alive) {
            respawnTimer -= dt
            if (respawnTimer <= 0f) instantRespawn()
            return false
        }

        // Armor passive regen out of combat (faster with Omega drone)
        val drone = ExtraCatalog.droneById(equippedDroneId)
        val regenPeriod = if (drone?.shieldRegenBoost == true) 7L else 12L
        if (shieldRegenDelay > 0f) {
            shieldRegenDelay -= dt
        } else if (armor < maxArmor && frameTick % regenPeriod == 0L) {
            armor = (armor + 1).coerceAtMost(maxArmor)
        }

        // Manual twin-stick aim override when right stick dragged
        val aimMag = hypot(aimJoyX, aimJoyY)
        val hasManualAim = aimMag > 0.22f
        if (hasManualAim) {
            aimAngle = atan2(aimJoyY, aimJoyX)
        }

        // Dash movement (Phantom ult or universal tactical dodge roll) or standard joystick movement
        if (dodgeTimer > 0f) {
            dodgeTimer -= dt
            moveWithCollision(dodgeDirX * 680f * dt, dodgeDirY * 680f * dt, 18f)
            if (frameTick % 2L == 0L) {
                particles.add(Particle(playerX, playerY, (Random.nextFloat() - 0.5f) * 30f, (Random.nextFloat() - 0.5f) * 30f, 0xFF00E5FFL, 8f, 0.22f, 0.22f))
            }
            isMoving = true
            markExplored(playerX, playerY)
        } else if (dashTimer > 0f) {
            dashTimer -= dt
            moveWithCollision(dashDirX * 780f * dt, dashDirY * 780f * dt, 18f)
            particles.add(Particle(playerX, playerY, (Random.nextFloat() - 0.5f) * 40f, (Random.nextFloat() - 0.5f) * 40f, HeroClass.PHANTOM.color, 9f, 0.24f, 0.24f))
            isMoving = true
            markExplored(playerX, playerY)
        } else {
            val mag = hypot(joyX, joyY)
            isMoving = mag > 0.08f
            if (isMoving) {
                val turboMult = if (turboTimer > 0f) 1.35f else 1f
                val speed = profile.moveSpeed * turboMult * (if (ownerSuperSpeed) 2.2f else 1f)
                val nx = joyX / max(1f, mag)
                val ny = joyY / max(1f, mag)
                if (ownerNoclip) {
                    playerX = (playerX + nx * speed * dt).coerceIn(38f, mapDef.worldSize - 38f)
                    playerY = (playerY + ny * speed * dt).coerceIn(38f, mapDef.worldSize - 38f)
                } else {
                    moveWithCollision(nx * speed * dt, ny * speed * dt, 18f)
                }
                walkCycle += dt * (if (ownerSuperSpeed) 18f else if (turboTimer > 0f) 15f else 11f)
                if (!isFiring && !hasManualAim) {
                    aimAngle = atan2(ny, nx)
                }
                markExplored(playerX, playerY)
                // Equipped cosmetic step trail
                if (equippedTrailId.isNotBlank()) {
                    trailTimer -= dt
                    if (trailTimer <= 0f) {
                        trailTimer = 0.08f
                        val c = ExtraCatalog.cosmeticById(equippedTrailId)
                        if (c != null) {
                            val col = if (Random.nextBoolean()) c.colorHex else c.secondaryHex
                            particles.add(Particle(playerX + (Random.nextFloat() - 0.5f) * 14f, playerY + 10f, 0f, 0f, col, 7f, 0.38f, 0.38f))
                        }
                    }
                }
            }
        }

        // Teleporter pads
        if (teleportCooldown <= 0f) {
            for (tp in teleporters) {
                if (hypot(playerX - tp.ax, playerY - tp.ay) < 34f) {
                    spawnBurst(playerX, playerY, tp.color, 18)
                    val safe = resolveCircleWalls(tp.bx, tp.by, 18f)
                    playerX = safe.first; playerY = safe.second
                    teleportCooldown = 2.0f
                    spawnBurst(playerX, playerY, tp.color, 20)
                    floatingTexts.add(FloatingText(playerX, playerY - 36f, "ТЕЛЕПОРТ!", tp.color))
                    markExplored(playerX, playerY)
                    break
                } else if (hypot(playerX - tp.bx, playerY - tp.by) < 34f) {
                    spawnBurst(playerX, playerY, tp.color, 18)
                    val safe = resolveCircleWalls(tp.ax, tp.ay, 18f)
                    playerX = safe.first; playerY = safe.second
                    teleportCooldown = 2.0f
                    spawnBurst(playerX, playerY, tp.color, 20)
                    floatingTexts.add(FloatingText(playerX, playerY - 36f, "ТЕЛЕПОРТ!", tp.color))
                    markExplored(playerX, playerY)
                    break
                }
            }
        }

        // Active floor traps (damage player and enemies)
        if (trapHitCooldown <= 0f) {
            traps.forEach { t ->
                if (isTrapActive(t)) {
                    if (playerX > t.x && playerX < t.x + t.w && playerY > t.y && playerY < t.y + t.h) {
                        applyDamageToPlayer(t.damage, profile)
                        trapHitCooldown = 0.65f
                    }
                }
            }
        }

        // Companion drone orbit & auto-fire
        if (drone != null) {
            droneOrbitAngle += dt * 2.4f
            val targetX = playerX + cos(droneOrbitAngle) * 44f
            val targetY = playerY + sin(droneOrbitAngle) * 44f
            droneX += (targetX - droneX) * min(1f, dt * 8f)
            droneY += (targetY - droneY) * min(1f, dt * 8f)
            droneFireCooldown -= dt
            if (droneFireCooldown <= 0f) {
                var targetAngle: Float? = null
                var bestD = 380f
                enemies.forEach { e ->
                    val d = hypot(e.x - droneX, e.y - droneY)
                    if (d < bestD) { bestD = d; targetAngle = atan2(e.y - droneY, e.x - droneX) }
                }
                if (boss.alive) {
                    val bd = hypot(boss.x - droneX, boss.y - droneY)
                    if (bd < bestD) targetAngle = atan2(boss.y - droneY, boss.x - droneX)
                }
                if (targetAngle != null) {
                    val ta = targetAngle!!
                    droneAngle = ta
                    droneFireCooldown = drone.fireCooldownSec
                    bullets.add(
                        Bullet(
                            x = droneX + cos(ta) * 10f,
                            y = droneY + sin(ta) * 10f,
                            vx = cos(ta) * 760f,
                            vy = sin(ta) * 760f,
                            damage = (drone.damage * profile.damageMultiplier).toInt(),
                            color = drone.colorHex,
                            fromPlayer = true,
                            radius = 4f,
                            life = 0.9f
                        )
                    )
                }
            }
        }

        // Find nearby chest for Interact button
        nearbyChestId = chests.firstOrNull { !it.opened && hypot(it.x.toFloat() - playerX, it.y.toFloat() - playerY) < 80f }?.docId

        // Reload timer
        val weapon = GameCatalog.weaponById(profile.equippedWeaponId)
        if (reloadTimer > 0f) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                ammoInMag = weapon.magSize
            }
        }
        if (fireCooldown > 0f) fireCooldown -= dt

        // Shooting with optional manual twin-stick aim OR smart auto-aim
        val effectiveFiring = isFiring || hasManualAim
        if (effectiveFiring && (reloadTimer <= 0f || ownerRapidFire) && fireCooldown <= 0f) {
            if (ammoInMag <= 0 && rageTimer <= 0f && !ownerRapidFire) {
                reloadTimer = weapon.reloadSec
            } else if (weapon.mapWipe) {
                wipeAllOnMap()
                if (rageTimer <= 0f && !ownerRapidFire) ammoInMag--
                fireCooldown = if (ownerRapidFire) (weapon.fireCooldownSec * 0.35f).coerceAtLeast(0.06f)
                else if (rageTimer > 0f) weapon.fireCooldownSec * 0.5f else weapon.fireCooldownSec
                muzzleFlash = 0.2f
                if (ammoInMag == 0 && !ownerRapidFire) reloadTimer = weapon.reloadSec
                if (shotEventThrottle <= 0f) {
                    shotEventThrottle = 0.45f
                    callbacks.onPlayerShot(playerX, playerY, aimAngle, weapon.id)
                }
            } else {
                val targetAngle = if (hasManualAim) aimAngle else findAutoAimAngle(aimAngle)
                aimAngle = targetAngle
                val dmg = (weapon.damage * profile.damageMultiplier).toInt().coerceAtLeast(1)
                val halfSpread = weapon.spreadDeg * (PI.toFloat() / 180f)
                repeat(weapon.pellets) { pIdx ->
                    val offset = if (weapon.pellets > 1) {
                        val t = (pIdx.toFloat() / (weapon.pellets - 1)) - 0.5f
                        t * halfSpread * 2f + (Random.nextFloat() - 0.5f) * 0.04f
                    } else {
                        (Random.nextFloat() - 0.5f) * halfSpread
                    }
                    val a = targetAngle + offset
                    bullets.add(
                        Bullet(
                            x = playerX + cos(a) * 20f,
                            y = playerY + sin(a) * 20f,
                            vx = cos(a) * weapon.bulletSpeed,
                            vy = sin(a) * weapon.bulletSpeed,
                            damage = dmg,
                            color = weapon.bulletColor,
                            fromPlayer = true,
                            radius = if (weapon.oneShot) 9.5f else if (weapon.piercing) 7f else 5f,
                            life = if (ownerWallbang) 2.3f else 1.6f,
                            piercing = weapon.piercing || ownerWallbang,
                            frostSlow = weapon.frostSlow,
                            oneShot = weapon.oneShot,
                            ignoreWalls = ownerWallbang
                        )
                    )
                }
                if (rageTimer <= 0f && !ownerRapidFire) ammoInMag--
                val overchargeMult = if (activeEvent == ArenaEventKind.OVERCHARGE) 0.68f else 1f
                val turboFireMult = if (turboTimer > 0f) 0.78f else 1f
                fireCooldown = if (ownerRapidFire) (weapon.fireCooldownSec * 0.35f).coerceAtLeast(0.06f)
                else if (rageTimer > 0f) weapon.fireCooldownSec * 0.5f * overchargeMult
                else weapon.fireCooldownSec * overchargeMult * turboFireMult
                muzzleFlash = if (weapon.oneShot) 0.14f else 0.09f
                screenShake = max(screenShake, if (weapon.oneShot) 7.5f else if (weapon.pellets > 1) 4.5f else 2.2f)
                if (ammoInMag == 0 && rageTimer <= 0f && !ownerRapidFire) reloadTimer = weapon.reloadSec
                if (shotEventThrottle <= 0f) {
                    shotEventThrottle = 0.45f
                    callbacks.onPlayerShot(playerX, playerY, targetAngle, weapon.id)
                }
            }
        }

        // Update enemies AI
        updateEnemies(dt, profile)

        // Update boss AI
        updateBoss(dt, profile)

        // Update bullets & collisions
        updateBullets(dt, profile)

        // Update new combat mechanics
        updateGrenades(dt)
        updateShockwaves(dt)
        updateBarrels(dt)
        updatePickups(dt)
        updateArenaEvents(dt)

        // Survival wave progression vs normal map enemy respawn
        if (isSurvivalMode()) {
            if (enemies.isEmpty() && !boss.alive) {
                val clearedWave = survivalWave
                val bonusCoins = (120 + clearedWave * 55).coerceAtMost(1600)
                val bonusXp = 90 + clearedWave * 30
                callbacks.onWaveCleared(clearedWave, bonusCoins, bonusXp)
                survivalWave++
                waveBannerTimer = 2.6f
                spawnWaveEnemies(5 + survivalWave * 2)
                floatingTexts.add(FloatingText(playerX, playerY - 50f, "ВОЛНА $survivalWave!", 0xFFFFB800L, 1.8f))
                if (survivalWave % 3 == 0) {
                    val hpW = (2400 + survivalWave * 550).coerceAtMost(16000)
                    boss = BossEntity(mapDef.bossSpawnX, mapDef.bossSpawnY, hpW, hpW, alive = true, isGolden = survivalWave % 6 == 0)
                    floatingTexts.add(FloatingText(playerX, playerY - 76f, "МИНИ-БОСС ВОЛНЫ $survivalWave!", 0xFFFF1744L, 2.0f))
                }
            }
        } else {
            enemyRespawnTimer -= dt
            if (enemyRespawnTimer <= 0f && enemies.size < 17 + mapDef.difficulty * 3) {
                spawnWaveEnemies(4)
                enemyRespawnTimer = 5.5f
            }
        }

        val shouldSyncBoss = boss.dirtySync && bossSyncThrottle <= 0f
        if (shouldSyncBoss) {
            boss.dirtySync = false
            bossSyncThrottle = 0.65f
        }
        return shouldSyncBoss
    }

    private fun findAutoAimAngle(fallback: Float): Float {
        var bestDist = 460f
        var bestAngle = fallback
        enemies.forEach { e ->
            val d = hypot(e.x - playerX, e.y - playerY)
            if (d < bestDist) {
                bestDist = d
                bestAngle = atan2(e.y - playerY, e.x - playerX)
            }
        }
        if (boss.alive) {
            val bd = hypot(boss.x - playerX, boss.y - playerY)
            if (bd < bestDist) {
                bestAngle = atan2(boss.y - playerY, boss.x - playerX)
            }
        }
        return bestAngle
    }

    private fun updateEnemies(dt: Float, profile: PlayerProfile) {
        val toRemove = mutableListOf<GameEnemy>()
        enemies.forEach { e ->
            if (e.hitFlash > 0f) e.hitFlash = max(0f, e.hitFlash - dt)
            if (e.slowTimer > 0f) e.slowTimer = max(0f, e.slowTimer - dt)
            val dist = hypot(playerX - e.x, playerY - e.y)
            if (dist < 380f) e.aggroed = true

            val spd = e.speed * if (e.slowTimer > 0f) 0.5f else 1f
            if (e.aggroed) {
                e.angle = atan2(playerY - e.y, playerX - e.x)
                if (e.kind == EnemyKind.GUNNER) {
                    val minDist = 220f
                    val maxDist = 300f
                    val strafeSign = if ((e.id.hashCode() and 1) == 0) 1f else -1f
                    val perpX = -sin(e.angle) * strafeSign
                    val perpY = cos(e.angle) * strafeSign
                    val targetMove = when {
                        dist > maxDist -> {
                            resolveCircleWalls(
                                e.x + cos(e.angle) * spd * dt,
                                e.y + sin(e.angle) * spd * dt,
                                e.radius
                            )
                        }
                        dist < minDist -> {
                            // Back away from the player; if blocked by a wall, slide laterally to keep kiting
                            val backSpeed = spd * 0.92f * dt
                            val retreated = resolveCircleWalls(
                                e.x - cos(e.angle) * backSpeed,
                                e.y - sin(e.angle) * backSpeed,
                                e.radius
                            )
                            val movedDist = hypot(retreated.first - e.x, retreated.second - e.y)
                            if (movedDist < backSpeed * 0.35f) {
                                resolveCircleWalls(
                                    e.x + perpX * spd * 0.8f * dt,
                                    e.y + perpY * spd * 0.8f * dt,
                                    e.radius
                                )
                            } else {
                                retreated
                            }
                        }
                        else -> {
                            // Gentle lateral strafe inside comfort zone
                            resolveCircleWalls(
                                e.x + perpX * spd * 0.38f * dt,
                                e.y + perpY * spd * 0.38f * dt,
                                e.radius
                            )
                        }
                    }
                    e.x = targetMove.first
                    e.y = targetMove.second
                } else if (dist > 28f) {
                    val mx = cos(e.angle) * spd * dt
                    val my = sin(e.angle) * spd * dt
                    val next = resolveCircleWalls(e.x + mx, e.y + my, e.radius)
                    e.x = next.first
                    e.y = next.second
                }
                if (e.kind == EnemyKind.GUNNER && dist < 440f) {
                    e.fireCooldown -= dt
                    if (e.fireCooldown <= 0f) {
                        e.fireCooldown = 1.65f
                        bullets.add(
                            Bullet(
                                x = e.x + cos(e.angle) * 18f,
                                y = e.y + sin(e.angle) * 18f,
                                vx = cos(e.angle) * 320f,
                                vy = sin(e.angle) * 320f,
                                damage = e.damage,
                                color = 0xFFBCEE68L,
                                fromPlayer = false,
                                radius = 5.5f
                            )
                        )
                    }
                } else if (dist < e.radius + 18f) {
                    e.fireCooldown -= dt
                    if (e.fireCooldown <= 0f) {
                        e.fireCooldown = 0.85f
                        applyDamageToPlayer(e.damage, profile)
                    }
                }
            } else {
                e.patrolTimer -= dt
                if (e.patrolTimer <= 0f) {
                    e.patrolTimer = Random.nextFloat() * 2.5f + 1.2f
                    e.patrolAngle = Random.nextFloat() * (2f * PI.toFloat())
                }
                val next = resolveCircleWalls(e.x + cos(e.patrolAngle) * spd * 0.4f * dt, e.y + sin(e.patrolAngle) * spd * 0.4f * dt, e.radius)
                e.x = next.first
                e.y = next.second
            }

            if (e.hp <= 0) toRemove.add(e)
        }
        toRemove.forEach { e ->
            enemies.remove(e)
            sessionKills++
            comboCount = (comboCount + 1).coerceAtMost(5)
            comboTimer = comboMaxTime
            val isSkeleton = e.kind == EnemyKind.GUNNER
            spawnBurst(e.x, e.y, if (isSkeleton) 0xFFE5E7EBL else 0xFF991B1BL, 14)
            spawnDecal(e.x, e.y, isSkeleton)
            val coinGain = enemyCoinReward(e.kind)
            val comboTag = if (comboTier >= 2) " ×$comboTier" else ""
            floatingTexts.add(FloatingText(e.x, e.y - 16f, "+${coinGain}🪙$comboTag", if (comboTier >= 3) 0xFFFF6D00L else 0xFFFFB800L))
            maybeSpawnPickup(e.x, e.y)
            callbacks.onEnemyKilled(coinGain, 25 + mapDef.difficulty * 10 + comboTier * 4, e.x, e.y)
        }
    }

    private fun spawnDecal(x: Float, y: Float, isBones: Boolean) {
        if (decals.size >= 45) decals.removeAt(0)
        val col = if (isBones) 0xFFD6D3D1L else 0xFF6B1111L
        decals.add(GroundDecal(x, y, if (isBones) 13f else 15f, col, isBones = isBones))
        // Extra blood droplets around zombies
        if (!isBones && decals.size < 45) {
            repeat(2) {
                val a = Random.nextFloat() * (2f * PI.toFloat())
                val d = Random.nextFloat() * 18f + 6f
                decals.add(GroundDecal(x + cos(a) * d, y + sin(a) * d, Random.nextFloat() * 4f + 3f, 0xFF450A0AL, 12f, 12f, false))
            }
        }
    }

    private fun updateBoss(dt: Float, profile: PlayerProfile) {
        if (!boss.alive) return
        if (boss.hitFlash > 0f) boss.hitFlash = max(0f, boss.hitFlash - dt)
        if (boss.slowTimer > 0f) boss.slowTimer = max(0f, boss.slowTimer - dt)
        if (boss.novaRadius > 0f) {
            boss.novaRadius += 340f * dt
            if (boss.novaRadius > 230f) boss.novaRadius = 0f
        }

        val ratio = boss.hp.toFloat() / boss.maxHp.toFloat()
        boss.phase = when {
            ratio < 0.34f -> 3
            ratio < 0.67f -> 2
            else -> 1
        }

        val dist = hypot(playerX - boss.x, playerY - boss.y)
        if (dist > 740f) return

        val slowMult = (if (boss.slowTimer > 0f) 0.55f else 1f) * (if (boss.isGolden) 1.15f else 1f)
        val angleToPlayer = atan2(playerY - boss.y, playerX - boss.x)

        if (boss.ability == "CHARGE" && boss.telegraphTimer <= 0f) {
            val chargeSpd = (360f + boss.phase * 45f) * slowMult
            val next = resolveCircleWalls(boss.x + boss.chargeDirX * chargeSpd * dt, boss.y + boss.chargeDirY * chargeSpd * dt, 38f)
            boss.x = next.first
            boss.y = next.second
            if (dist < 54f) {
                applyDamageToPlayer(24 + mapDef.difficulty * 5, profile)
                boss.ability = "IDLE"
                boss.abilityTimer = 1.6f
            }
            boss.abilityTimer -= dt
            if (boss.abilityTimer <= 0f) {
                boss.ability = "IDLE"
                boss.abilityTimer = 1.8f
            }
            return
        }

        if (boss.telegraphTimer > 0f) {
            boss.telegraphTimer -= dt
            if (boss.telegraphTimer <= 0f) {
                when (boss.ability) {
                    "CHARGE" -> {
                        boss.chargeDirX = cos(angleToPlayer)
                        boss.chargeDirY = sin(angleToPlayer)
                        boss.abilityTimer = 0.72f
                    }
                    "BARRAGE" -> {
                        val shots = 8 + boss.phase * 5
                        val baseColor = if (boss.isGolden) 0xFFFFB800L else if (boss.phase >= 3) 0xFFFF1744L else 0xFFA855F7L
                        repeat(shots) { i ->
                            val a = angleToPlayer + (i.toFloat() / shots) * (2f * PI.toFloat())
                            bullets.add(Bullet(boss.x, boss.y, cos(a) * (280f + boss.phase * 22f), sin(a) * (280f + boss.phase * 22f), 16 + mapDef.difficulty * 4, baseColor, false, radius = 7f))
                        }
                        if (boss.phase >= 2) {
                            repeat(6) { i ->
                                val a = angleToPlayer + (i.toFloat() / 6f) * (2f * PI.toFloat()) + 0.25f
                                bullets.add(Bullet(boss.x, boss.y, cos(a) * 210f, sin(a) * 210f, 14 + mapDef.difficulty * 3, 0xFFFF6D00L, false, radius = 6f))
                            }
                        }
                        boss.ability = "IDLE"
                        boss.abilityTimer = (2.3f - boss.phase * 0.25f).coerceAtLeast(1.3f)
                    }
                    "NOVA" -> {
                        boss.novaRadius = 18f
                        screenShake = max(screenShake, 9f)
                        if (dist < 220f) applyDamageToPlayer(28 + mapDef.difficulty * 6, profile)
                        spawnBurst(boss.x, boss.y, if (boss.isGolden) 0xFFFFB800L else 0xFFFF6D00L, 28)
                        boss.ability = "IDLE"
                        boss.abilityTimer = 2.2f
                    }
                    "SUMMON" -> {
                        if (enemies.size < 14) spawnMinionsNear(boss.x, boss.y, 2 + boss.phase)
                        boss.ability = "IDLE"
                        boss.abilityTimer = 2.4f
                    }
                }
                boss.dirtySync = true
            }
            return
        }

        // Slow menacing approach
        val moveSpd = (72f + boss.phase * 16f) * slowMult
        if (dist > 140f) {
            val next = resolveCircleWalls(boss.x + cos(angleToPlayer) * moveSpd * dt, boss.y + sin(angleToPlayer) * moveSpd * dt, 38f)
            boss.x = next.first
            boss.y = next.second
        }

        boss.abilityTimer -= dt
        if (boss.abilityTimer <= 0f) {
            val options = when (boss.phase) {
                3 -> listOf("CHARGE", "BARRAGE", "BARRAGE", "NOVA", "SUMMON")
                2 -> listOf("CHARGE", "BARRAGE", "NOVA", "SUMMON")
                else -> listOf("CHARGE", "BARRAGE", "SUMMON")
            }
            boss.ability = options.random()
            boss.telegraphTimer = (0.80f - boss.phase * 0.08f).coerceAtLeast(0.55f)
            boss.dirtySync = true
        }
    }

    private fun updateBullets(dt: Float, profile: PlayerProfile) {
        val iter = bullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            val nx = b.x + b.vx * dt
            val ny = b.y + b.vy * dt
            val nextLife = b.life - dt
            if (nextLife <= 0f || nx < 16f || ny < 16f || nx > mapDef.worldSize - 16f || ny > mapDef.worldSize - 16f || (!b.ignoreWalls && hitsWall(nx, ny, b.radius))) {
                spawnBurst(b.x, b.y, b.color, 4)
                iter.remove()
                continue
            }
            var remove = false
            if (b.fromPlayer) {
                for (e in enemies) {
                    if (e.id !in b.hitIds && hypot(nx - e.x, ny - e.y) < e.radius + b.radius) {
                        val isCrit = !b.oneShot && rollCrit()
                        val dealt = if (b.oneShot) e.hp.coerceAtLeast(1) else if (isCrit) b.damage * 2 else b.damage
                        e.hp = (e.hp - dealt).coerceAtLeast(0)
                        e.hitFlash = if (isCrit) 0.20f else 0.12f
                        e.aggroed = true
                        if (b.frostSlow) e.slowTimer = 2.5f
                        b.hitIds.add(e.id)
                        floatingTexts.add(
                            FloatingText(
                                e.x,
                                e.y - e.radius,
                                when {
                                    b.oneShot -> "ВАНШОТ!"
                                    isCrit -> "КРИТ -$dealt!"
                                    else -> "-$dealt"
                                },
                                when {
                                    b.oneShot -> 0xFFFF1744L
                                    isCrit -> 0xFFFFD54FL
                                    b.frostSlow -> 0xFF80DEEAL
                                    else -> 0xFFFFFFFFL
                                }
                            )
                        )
                        if (isCrit) screenShake = max(screenShake, 4.2f)
                        spawnBurst(nx, ny, if (isCrit) 0xFFFFD54FL else b.color, if (b.oneShot || isCrit) 12 else 5)
                        if (!b.piercing) {
                            remove = true
                            break
                        }
                    }
                }
                // Explosive red fuel barrels!
                if (!remove) {
                    for (barrel in barrels) {
                        if (!barrel.exploded && hypot(nx - barrel.x, ny - barrel.y) < 18f + b.radius) {
                            barrel.hp = (barrel.hp - if (b.oneShot) barrel.maxHp else b.damage).coerceAtLeast(0)
                            barrel.hitFlash = 0.12f
                            spawnBurst(nx, ny, 0xFFFACC15L, 7)
                            if (barrel.hp <= 0) {
                                explodeBarrel(barrel)
                            }
                            if (!b.piercing) remove = true
                            break
                        }
                    }
                }
                // Breakable secret walls / barrels
                if (!remove) {
                    for (bw in breakables) {
                        if (!bw.broken && nx + b.radius > bw.x && nx - b.radius < bw.x + bw.w && ny + b.radius > bw.y && ny - b.radius < bw.y + bw.h) {
                            bw.hp = (bw.hp - if (b.oneShot) bw.maxHp else b.damage).coerceAtLeast(0)
                            spawnBurst(nx, ny, 0xFFFFB800L, 6)
                            if (bw.hp <= 0) {
                                bw.broken = true
                                spawnBurst(bw.x + bw.w / 2f, bw.y + bw.h / 2f, 0xFFD97706L, 20)
                                floatingTexts.add(FloatingText(bw.x + bw.w / 2f, bw.y, "+${bw.rewardCoins}🪙 СЕКРЕТ!", 0xFFFFB800L, 1.3f))
                                maybeSpawnPickup(bw.x + bw.w / 2f, bw.y + bw.h / 2f, guaranteed = true)
                                callbacks.onBreakableCoins(bw.rewardCoins, 25)
                            }
                            if (!b.piercing) remove = true
                            break
                        }
                    }
                }
                if (!remove && boss.alive && -999 !in b.hitIds && hypot(nx - boss.x, ny - boss.y) < 40f + b.radius) {
                    val isCrit = !b.oneShot && rollCrit()
                    val dealt = if (b.oneShot) boss.hp.coerceAtLeast(1) else if (isCrit) b.damage * 2 else b.damage
                    boss.hp = (boss.hp - dealt).coerceAtLeast(0)
                    boss.hitFlash = if (isCrit) 0.16f else 0.1f
                    boss.dirtySync = true
                    if (b.frostSlow) boss.slowTimer = 2.0f
                    b.hitIds.add(-999)
                    floatingTexts.add(
                        FloatingText(
                            boss.x,
                            boss.y - 44f,
                            when {
                                b.oneShot -> "ВАНШОТ!"
                                isCrit -> "КРИТ -$dealt!"
                                else -> "-$dealt"
                            },
                            if (b.oneShot) 0xFFFF1744L else 0xFFFFD54FL
                        )
                    )
                    if (isCrit) screenShake = max(screenShake, 4.8f)
                    spawnBurst(nx, ny, if (b.oneShot) 0xFFFF1744L else if (isCrit) 0xFFFFD54FL else 0xFFFFB800L, if (b.oneShot || isCrit) 16 else 6)
                    if (boss.hp <= 0) {
                        handleBossDefeated()
                    }
                    if (!b.piercing) remove = true
                }
            } else {
                // Engineer dome shield blocks incoming enemy bullets!
                val dToPlayer = hypot(nx - playerX, ny - playerY)
                if (domeTimer > 0f && dToPlayer < 68f) {
                    spawnBurst(nx, ny, 0xFF22C55EL, 4)
                    remove = true
                } else if (dToPlayer < 18f + b.radius) {
                    applyDamageToPlayer(b.damage, profile)
                    spawnBurst(nx, ny, 0xFFFF3B5CL, 6)
                    remove = true
                }
            }
            if (remove) {
                iter.remove()
            } else {
                // Zero-allocation in-place update (was O(N^2) bullets.indexOf + copy!)
                b.x = nx
                b.y = ny
                b.life = nextLife
            }
        }
    }

    private fun applyDamageToPlayer(rawDamage: Int, profile: PlayerProfile) {
        if (!alive || godMode || dashTimer > 0f || dodgeTimer > 0f) return
        val dmgMult = if (domeTimer > 0f) 0.3f else 1f
        val reduction = (profile.defenseRating / (profile.defenseRating + 60f)).coerceIn(0f, 0.72f)
        val reduced = (rawDamage * dmgMult * (1f - reduction)).toInt().coerceAtLeast(1)
        val armorAbsorb = if (armor > 0) min(armor, (reduced * 0.65f).toInt().coerceAtLeast(1)) else 0
        armor -= armorAbsorb
        val hpLoss = reduced - armorAbsorb
        hp = (hp - hpLoss).coerceAtLeast(0)
        hitFlash = 0.22f
        shieldRegenDelay = 4.2f
        screenShake = max(screenShake, 5.5f)
        floatingTexts.add(FloatingText(playerX, playerY - 22f, "-$reduced", 0xFFFF3B5CL))
        if (hp <= 0) {
            alive = false
            respawnTimer = 3.2f
            spawnBurst(playerX, playerY, 0xFFFF3B5CL, 26)
        }
    }

    private fun spawnWaveEnemies(count: Int) {
        repeat(count) {
            var sx = 800f
            var sy = 800f
            for (attempt in 0..12) {
                val tx = Random.nextFloat() * (mapDef.worldSize - 180f) + 90f
                val ty = Random.nextFloat() * (mapDef.worldSize - 180f) + 90f
                if (hypot(tx - playerX, ty - playerY) > 280f && !hitsWall(tx, ty, 24f)) {
                    sx = tx; sy = ty; break
                }
            }
            val kind = when (Random.nextInt(100)) {
                in 0..42 -> EnemyKind.RUSHER
                in 43..78 -> EnemyKind.GUNNER
                else -> EnemyKind.TANK
            }
            val diff = mapDef.difficulty
            val hpScale = if (diff >= 4) 1f + (diff - 3) * 0.45f else 1f
            val (hpVal, spd, dmg, rad) = when (kind) {
                EnemyKind.RUSHER -> Quad(((55 + diff * 26) * hpScale).toInt(), 138f + diff * 13f, 12 + diff * 5, 16f)
                EnemyKind.GUNNER -> Quad(((48 + diff * 22) * hpScale).toInt(), 98f + diff * 9f, 11 + diff * 4, 16f)
                EnemyKind.TANK -> Quad(((130 + diff * 55) * hpScale).toInt(), 72f + diff * 7f, 20 + diff * 6, 22f)
                EnemyKind.MINION -> Quad(((35 + diff * 14) * hpScale).toInt(), 155f + diff * 6f, 9 + diff * 3, 13f)
            }
            enemies.add(GameEnemy(nextEnemyId++, kind, sx, sy, hpVal, hpVal, spd, dmg, rad))
        }
    }

    private fun spawnMinionsNear(bx: Float, by: Float, count: Int) {
        repeat(count) { i ->
            val a = (i.toFloat() / count) * 2f * PI.toFloat()
            val pos = resolveCircleWalls(bx + cos(a) * 70f, by + sin(a) * 70f, 13f)
            enemies.add(
                GameEnemy(
                    id = nextEnemyId++,
                    kind = EnemyKind.MINION,
                    x = pos.first,
                    y = pos.second,
                    hp = 38 + mapDef.difficulty * 12,
                    maxHp = 38 + mapDef.difficulty * 12,
                    speed = 152f,
                    damage = 10 + mapDef.difficulty * 2,
                    radius = 13f,
                    aggroed = true
                )
            )
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Long, count: Int) {
        val room = (90 - particles.size).coerceAtLeast(0)
        val n = min(count, room)
        repeat(n) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val sp = Random.nextFloat() * 190f + 50f
            val life = Random.nextFloat() * 0.35f + 0.18f
            particles.add(Particle(x, y, cos(a) * sp, sin(a) * sp, color, Random.nextFloat() * 4f + 3f, life, life))
        }
    }

    private fun moveWithCollision(dx: Float, dy: Float, radius: Float) {
        val dist = hypot(dx, dy)
        if (dist <= 0.0001f) {
            val safe = resolveCircleWalls(playerX, playerY, radius)
            playerX = safe.first
            playerY = safe.second
            return
        }
        val maxStep = radius * 0.4f
        val steps = max(1, kotlin.math.ceil(dist / maxStep).toInt()).coerceAtMost(12)
        val stepX = dx / steps
        val stepY = dy / steps
        var cx = playerX
        var cy = playerY
        repeat(steps) {
            val afterX = resolveCircleWalls(cx + stepX, cy, radius)
            cx = afterX.first
            cy = afterX.second
            val afterY = resolveCircleWalls(cx, cy + stepY, radius)
            cx = afterY.first
            cy = afterY.second
        }
        playerX = cx
        playerY = cy
    }

    private fun resolveCircleWalls(cx: Float, cy: Float, radius: Float): Pair<Float, Float> {
        var rx = cx.coerceIn(radius + 20f, mapDef.worldSize - radius - 20f)
        var ry = cy.coerceIn(radius + 20f, mapDef.worldSize - radius - 20f)
        repeat(2) {
            for (w in mapDef.walls) {
                val res = pushCircleOutOfRect(rx, ry, radius, w.x, w.y, w.w, w.h)
                rx = res.first
                ry = res.second
            }
            for (bw in breakables) {
                if (bw.broken) continue
                val res = pushCircleOutOfRect(rx, ry, radius, bw.x, bw.y, bw.w, bw.h)
                rx = res.first
                ry = res.second
            }
            rx = rx.coerceIn(radius + 20f, mapDef.worldSize - radius - 20f)
            ry = ry.coerceIn(radius + 20f, mapDef.worldSize - radius - 20f)
        }
        return rx to ry
    }

    private fun pushCircleOutOfRect(
        rx: Float,
        ry: Float,
        radius: Float,
        wx: Float,
        wy: Float,
        ww: Float,
        wh: Float
    ): Pair<Float, Float> {
        val right = wx + ww
        val bottom = wy + wh
        if (rx + radius <= wx || rx - radius >= right || ry + radius <= wy || ry - radius >= bottom) {
            return rx to ry
        }
        val closestX = rx.coerceIn(wx, right)
        val closestY = ry.coerceIn(wy, bottom)
        val dx = rx - closestX
        val dy = ry - closestY
        val distSq = dx * dx + dy * dy
        if (distSq >= radius * radius) return rx to ry

        // Interior containment fix: when circle center is inside the wall rectangle,
        // dx == 0 && dy == 0 so push out along the shortest axis to the outside face.
        if (distSq < 0.0001f) {
            val dLeft = rx - wx
            val dRight = right - rx
            val dTop = ry - wy
            val dBottom = bottom - ry
            return when (min(min(dLeft, dRight), min(dTop, dBottom))) {
                dLeft -> (wx - radius) to ry
                dRight -> (right + radius) to ry
                dTop -> rx to (wy - radius)
                else -> rx to (bottom + radius)
            }
        }
        val dist = kotlin.math.sqrt(distSq)
        val push = radius - dist
        return (rx + (dx / dist) * push) to (ry + (dy / dist) * push)
    }

    private fun hitsWall(px: Float, py: Float, r: Float): Boolean {
        return mapDef.walls.any { w: WallRect ->
            if (w.kind == 3) false // Bullets fly over lava rivers!
            else px + r > w.x && px - r < w.x + w.w && py + r > w.y && py - r < w.y + w.h
        }
    }

    // --- NEW COMBAT MECHANICS HELPERS ---
    private fun rollCrit(): Boolean {
        val baseChance = 0.14f + comboTier * 0.04f
        val effective = if (activeEvent == ArenaEventKind.OVERCHARGE) baseChance * 2f else baseChance
        return Random.nextFloat() < effective.coerceAtMost(0.65f)
    }

    private fun spawnExplosiveBarrels(count: Int) {
        barrels.clear()
        repeat(count) {
            for (attempt in 0..18) {
                val tx = Random.nextFloat() * (mapDef.worldSize - 320f) + 160f
                val ty = Random.nextFloat() * (mapDef.worldSize - 320f) + 160f
                val clearSpawn = hypot(tx - playerX, ty - playerY) > 220f
                val clearBoss = hypot(tx - mapDef.bossSpawnX, ty - mapDef.bossSpawnY) > 160f
                val clearOther = barrels.none { hypot(tx - it.x, ty - it.y) < 190f }
                if (clearSpawn && clearBoss && clearOther && !hitsWall(tx, ty, 30f)) {
                    barrels.add(ExplosiveBarrel(id = nextDynamicId++, x = tx, y = ty))
                    break
                }
            }
        }
    }

    private fun explodeBarrel(barrel: ExplosiveBarrel) {
        if (barrel.exploded) return
        barrel.exploded = true
        triggerExplosion(barrel.x, barrel.y, barrel.blastRadius, 190 + mapDef.difficulty * 45, 0xFFFF6D00L, "БУМ!")
    }

    private fun triggerExplosion(cx: Float, cy: Float, radius: Float, damage: Int, color: Long, label: String) {
        screenShake = max(screenShake, 13f)
        spawnBurst(cx, cy, color, 28)
        spawnBurst(cx, cy, 0xFFFACC15L, 14)
        shockwaves.add(ShockwaveRing(cx, cy, radius = 16f, maxRadius = radius, color = color))
        if (decals.size >= 45) decals.removeAt(0)
        decals.add(GroundDecal(cx, cy, radius * 0.28f, 0xFF1F1614L, 18f, 18f, false))
        floatingTexts.add(FloatingText(cx, cy - 28f, label, 0xFFFACC15L, 1.1f))

        enemies.forEach { e ->
            val d = hypot(e.x - cx, e.y - cy)
            if (d < radius + e.radius) {
                val falloff = (1f - (d / (radius + e.radius)) * 0.45f).coerceIn(0.55f, 1f)
                val dmg = (damage * falloff).toInt()
                e.hp = (e.hp - dmg).coerceAtLeast(0)
                e.hitFlash = 0.22f
                e.aggroed = true
                val ang = atan2(e.y - cy, e.x - cx)
                val pushed = resolveCircleWalls(e.x + cos(ang) * 75f, e.y + sin(ang) * 75f, e.radius)
                e.x = pushed.first; e.y = pushed.second
                floatingTexts.add(FloatingText(e.x, e.y - e.radius, "-$dmg", 0xFFFACC15L))
            }
        }
        if (boss.alive && hypot(boss.x - cx, boss.y - cy) < radius + 40f) {
            val bdmg = (damage * 1.15f).toInt()
            boss.hp = (boss.hp - bdmg).coerceAtLeast(0)
            boss.hitFlash = 0.20f
            boss.dirtySync = true
            floatingTexts.add(FloatingText(boss.x, boss.y - 46f, "-$bdmg", 0xFFFACC15L))
            if (boss.hp <= 0) handleBossDefeated()
        }
        // Damage breakables in blast
        breakables.forEach { bw ->
            if (!bw.broken) {
                val bx = bw.x + bw.w / 2f
                val by = bw.y + bw.h / 2f
                if (hypot(bx - cx, by - cy) < radius + 24f) {
                    bw.hp = 0
                    bw.broken = true
                    spawnBurst(bx, by, 0xFFD97706L, 14)
                    maybeSpawnPickup(bx, by, guaranteed = true)
                    callbacks.onBreakableCoins(bw.rewardCoins, 25)
                }
            }
        }
        // Chain-react nearby explosive barrels!
        barrels.forEach { other ->
            if (!other.exploded && hypot(other.x - cx, other.y - cy) < radius + 16f) {
                explodeBarrel(other)
            }
        }
    }

    private fun updateGrenades(dt: Float) {
        val iter = grenades.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            g.elapsed += dt
            if (g.elapsed >= g.fuseSec) {
                triggerExplosion(g.targetX, g.targetY, g.blastRadius, g.damage, 0xFFFF3B5CL, "БАБАХ!")
                iter.remove()
            }
        }
    }

    private fun updateShockwaves(dt: Float) {
        val iter = shockwaves.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.life -= dt
            val t = (1f - s.life / s.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            s.radius = 16f + (s.maxRadius - 16f) * t
            if (s.life <= 0f) iter.remove()
        }
    }

    private fun updateBarrels(dt: Float) {
        barrels.forEach { b ->
            if (b.hitFlash > 0f) b.hitFlash = max(0f, b.hitFlash - dt)
        }
    }

    private fun maybeSpawnPickup(x: Float, y: Float, guaranteed: Boolean = false) {
        if (!guaranteed && Random.nextFloat() > 0.38f) return
        val roll = Random.nextInt(100)
        val (kind, value) = when {
            roll < 42 -> PickupKind.COINS to ((22 + mapDef.difficulty * 12) * mapDef.coinMultiplier * comboCoinMult).toInt()
            roll < 64 -> PickupKind.MEDKIT to (maxHp * 0.22f).toInt().coerceAtLeast(18)
            roll < 80 -> PickupKind.SHIELD to (maxArmor * 0.28f).toInt().coerceAtLeast(12)
            roll < 92 -> PickupKind.TURBO to 5
            else -> PickupKind.MAGNET to 6
        }
        pickups.add(
            GroundPickup(
                id = nextDynamicId++,
                kind = kind,
                x = x + (Random.nextFloat() - 0.5f) * 20f,
                y = y + (Random.nextFloat() - 0.5f) * 20f,
                value = value,
                bobPhase = Random.nextFloat() * 6.28f
            )
        )
    }

    private fun updatePickups(dt: Float) {
        val pullRadius = if (magnetTimer > 0f) 9999f else 125f
        val iter = pickups.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            val dx = playerX - p.x
            val dy = playerY - p.y
            val dist = hypot(dx, dy)
            if (dist < pullRadius && dist > 1f) {
                val pullSpd = if (magnetTimer > 0f) 460f else 280f
                p.x += (dx / dist) * pullSpd * dt
                p.y += (dy / dist) * pullSpd * dt
            }
            if (dist < 28f) {
                when (p.kind) {
                    PickupKind.COINS -> {
                        floatingTexts.add(FloatingText(playerX, playerY - 30f, "+${p.value}🪙", 0xFFFFB800L))
                        spawnBurst(playerX, playerY, 0xFFFFB800L, 6)
                        callbacks.onBreakableCoins(p.value, 6)
                    }
                    PickupKind.MEDKIT -> {
                        hp = (hp + p.value).coerceAtMost(maxHp)
                        floatingTexts.add(FloatingText(playerX, playerY - 30f, "+${p.value} HP", 0xFF22C55EL))
                        spawnBurst(playerX, playerY, 0xFF22C55EL, 8)
                    }
                    PickupKind.SHIELD -> {
                        armor = (armor + p.value).coerceAtMost(maxArmor)
                        floatingTexts.add(FloatingText(playerX, playerY - 30f, "+${p.value} ЩИТ", 0xFF00E5FFL))
                        spawnBurst(playerX, playerY, 0xFF00E5FFL, 8)
                    }
                    PickupKind.TURBO -> {
                        turboTimer = max(turboTimer, p.value.toFloat())
                        floatingTexts.add(FloatingText(playerX, playerY - 36f, "ТУРБО 5с!", 0xFFF97316L, 1.1f))
                        spawnBurst(playerX, playerY, 0xFFF97316L, 10)
                    }
                    PickupKind.MAGNET -> {
                        magnetTimer = max(magnetTimer, p.value.toFloat())
                        floatingTexts.add(FloatingText(playerX, playerY - 36f, "МАГНИТ 6с!", 0xFFA855F7L, 1.1f))
                        spawnBurst(playerX, playerY, 0xFFA855F7L, 10)
                    }
                }
                iter.remove()
            }
        }
    }

    private fun updateArenaEvents(dt: Float) {
        if (activeEvent != ArenaEventKind.NONE) {
            eventTimer -= dt
            if (eventTimer <= 0f) {
                activeEvent = ArenaEventKind.NONE
                nextEventCooldown = Random.nextFloat() * 14f + 32f
            }
            return
        }
        nextEventCooldown -= dt
        if (nextEventCooldown <= 0f) {
            val pick = listOf(ArenaEventKind.HORDE, ArenaEventKind.AIRDROP, ArenaEventKind.OVERCHARGE).random()
            activeEvent = pick
            eventBannerText = pick.title
            eventBannerTimer = 4.2f
            when (pick) {
                ArenaEventKind.HORDE -> {
                    eventTimer = 15f
                    if (enemies.size < 20) spawnWaveEnemies(5)
                    floatingTexts.add(FloatingText(playerX, playerY - 54f, "КРОВАВАЯ ОРДА!", 0xFFFF3B5CL, 1.8f))
                }
                ArenaEventKind.AIRDROP -> {
                    eventTimer = 4f
                    val dropPos = resolveCircleWalls(
                        (playerX + (Random.nextFloat() - 0.5f) * 260f).coerceIn(100f, mapDef.worldSize - 100f),
                        (playerY + (Random.nextFloat() - 0.5f) * 260f).coerceIn(100f, mapDef.worldSize - 100f),
                        24f
                    )
                    chests.add(
                        RoomChest(
                            docId = "airdrop_${nextDynamicId++}",
                            mapId = mapDef.id,
                            x = dropPos.first.toDouble(),
                            y = dropPos.second.toDouble(),
                            tier = "GOLD",
                            opened = false
                        )
                    )
                    shockwaves.add(ShockwaveRing(dropPos.first, dropPos.second, radius = 14f, maxRadius = 110f, color = 0xFFFFB800L))
                    addOrRefreshWorldPing("airdrop_${nextDynamicId}", dropPos.first, dropPos.second, "СБРОС ЛУТА!", 0xFFFFB800L)
                    floatingTexts.add(FloatingText(playerX, playerY - 54f, "СБРОС СНАБЖЕНИЯ!", 0xFFFFB800L, 1.8f))
                }
                ArenaEventKind.OVERCHARGE -> {
                    eventTimer = 12f
                    ammoInMag = maxAmmo
                    reloadTimer = 0f
                    floatingTexts.add(FloatingText(playerX, playerY - 54f, "ПЕРЕГРУЗКА!", 0xFF00E5FFL, 1.8f))
                }
                ArenaEventKind.NONE -> Unit
            }
        }
    }

    private data class Quad(val hp: Int, val spd: Float, val dmg: Int, val rad: Float)
}
