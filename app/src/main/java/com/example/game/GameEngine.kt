package com.example.game

import com.example.data.model.GameCatalog
import com.example.data.model.GameMapDef
import com.example.data.model.PlayerProfile
import com.example.data.model.RoomBoss
import com.example.data.model.RoomChest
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
    var dirtySync: Boolean = false
)

data class Bullet(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Int,
    val color: Long,
    val fromPlayer: Boolean,
    val radius: Float = 5f,
    val life: Float = 1.6f,
    val piercing: Boolean = false,
    val frostSlow: Boolean = false,
    val oneShot: Boolean = false,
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
    val onMapWiped: (coins: Int, xp: Int, kills: Int, bossKilled: Boolean, bossName: String, bx: Float, by: Float) -> Unit = { _, _, _, _, _, _, _ -> }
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
    var frameTick = 0L

    // World entities
    val enemies = mutableListOf<GameEnemy>()
    val bullets = mutableListOf<Bullet>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()
    val chests = mutableListOf<RoomChest>()
    var boss = BossEntity(1180f, 380f, 1200, 1200)

    // Exploration fog-of-war (24x24 grid per map)
    private val exploredByMap = mutableMapOf<String, BooleanArray>()
    val gridSize = 24

    private var nextEnemyId = 1
    private var enemyRespawnTimer = 8f
    private var bossSyncThrottle = 0f
    private var shotEventThrottle = 0f

    fun loadMap(newMap: GameMapDef, profile: PlayerProfile) {
        mapDef = newMap
        playerX = newMap.playerSpawnX
        playerY = newMap.playerSpawnY
        applyProfileStats(profile, healToFull = true)
        enemies.clear()
        bullets.clear()
        particles.clear()
        floatingTexts.clear()
        boss = BossEntity(
            x = newMap.bossSpawnX,
            y = newMap.bossSpawnY,
            hp = newMap.bossMaxHp,
            maxHp = newMap.bossMaxHp,
            alive = true
        )
        // Default chests before server sync arrives
        chests.clear()
        newMap.chestSpawns.forEach { sp ->
            chests.add(RoomChest(docId = sp.id, mapId = newMap.id, x = sp.x.toDouble(), y = sp.y.toDouble(), tier = sp.tier, opened = false))
        }
        spawnWaveEnemies(12 + newMap.difficulty * 3)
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

    fun applyRemoteChests(remote: List<RoomChest>) {
        if (remote.isEmpty()) return
        chests.clear()
        chests.addAll(remote)
    }

    fun applyRemoteBoss(remote: RoomBoss?) {
        if (remote == null) return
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
        playerX = mapDef.playerSpawnX
        playerY = mapDef.playerSpawnY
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

    private fun enemyCoinReward(kind: EnemyKind): Int {
        val base = when (kind) {
            EnemyKind.TANK -> 42 + mapDef.difficulty * 12
            EnemyKind.GUNNER -> 28 + mapDef.difficulty * 8
            EnemyKind.MINION -> 14 + mapDef.difficulty * 4
            EnemyKind.RUSHER -> 20 + mapDef.difficulty * 6
        }
        return (base * mapDef.coinMultiplier).toInt().coerceIn(10, 900)
    }

    private fun bossCoinReward(): Int {
        val base = 240 + mapDef.difficulty * 95
        return (base * mapDef.coinMultiplier).toInt().coerceIn(200, 4800)
    }

    private fun rollChestLoot(chest: RoomChest): LootResult {
        val mult = mapDef.coinMultiplier
        val coinBase = (when (chest.tier) {
            "GOLD" -> Random.nextInt(140, 260)
            "SILVER" -> Random.nextInt(70, 145)
            else -> Random.nextInt(35, 85)
        } * mult).toInt().coerceIn(30, 2500)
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
        profile: PlayerProfile
    ): Boolean {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        frameTick++
        if (screenShake > 0f) screenShake = max(0f, screenShake - dt * 28f)
        if (muzzleFlash > 0f) muzzleFlash = max(0f, muzzleFlash - dt)
        if (hitFlash > 0f) hitFlash = max(0f, hitFlash - dt)
        if (bossSyncThrottle > 0f) bossSyncThrottle = max(0f, bossSyncThrottle - dt)
        if (shotEventThrottle > 0f) shotEventThrottle = max(0f, shotEventThrottle - dt)

        // Update particles & floating texts even when dead
        particles.forEach { p ->
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.92f
            p.vy *= 0.92f
            p.life -= dt
        }
        particles.removeAll { it.life <= 0f }

        floatingTexts.forEach { ft ->
            ft.y -= 36f * dt
            ft.life -= dt
        }
        floatingTexts.removeAll { it.life <= 0f }

        if (!alive) {
            respawnTimer -= dt
            if (respawnTimer <= 0f) instantRespawn()
            return false
        }

        // Armor passive regen out of combat
        if (shieldRegenDelay > 0f) {
            shieldRegenDelay -= dt
        } else if (armor < maxArmor && frameTick % 12L == 0L) {
            armor = (armor + 1).coerceAtMost(maxArmor)
        }

        // Player movement
        val mag = hypot(joyX, joyY)
        isMoving = mag > 0.08f
        if (isMoving) {
            val speed = profile.moveSpeed
            val nx = joyX / max(1f, mag)
            val ny = joyY / max(1f, mag)
            moveWithCollision(nx * speed * dt, ny * speed * dt, 18f)
            walkCycle += dt * 11f
            if (!isFiring) {
                aimAngle = atan2(ny, nx)
            }
            markExplored(playerX, playerY)
        }

        // Find nearby chest for Interact button
        nearbyChestId = chests.firstOrNull { !it.opened && hypot(it.x.toFloat() - playerX, it.y.toFloat() - playerY) < 76f }?.docId

        // Reload timer
        val weapon = GameCatalog.weaponById(profile.equippedWeaponId)
        if (reloadTimer > 0f) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                ammoInMag = weapon.magSize
            }
        }
        if (fireCooldown > 0f) fireCooldown -= dt

        // Shooting with smart auto-aim toward closest enemy or boss in range
        if (isFiring && reloadTimer <= 0f && fireCooldown <= 0f) {
            if (ammoInMag <= 0) {
                reloadTimer = weapon.reloadSec
            } else if (weapon.mapWipe) {
                wipeAllOnMap()
                ammoInMag--
                fireCooldown = weapon.fireCooldownSec
                muzzleFlash = 0.2f
                if (ammoInMag == 0) reloadTimer = weapon.reloadSec
                if (shotEventThrottle <= 0f) {
                    shotEventThrottle = 0.45f
                    callbacks.onPlayerShot(playerX, playerY, aimAngle, weapon.id)
                }
            } else {
                val targetAngle = findAutoAimAngle(aimAngle)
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
                            piercing = weapon.piercing,
                            frostSlow = weapon.frostSlow,
                            oneShot = weapon.oneShot
                        )
                    )
                }
                ammoInMag--
                fireCooldown = weapon.fireCooldownSec
                muzzleFlash = if (weapon.oneShot) 0.14f else 0.09f
                screenShake = max(screenShake, if (weapon.oneShot) 7.5f else if (weapon.pellets > 1) 4.5f else 2.2f)
                if (ammoInMag == 0) reloadTimer = weapon.reloadSec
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

        // Keep enemies populated across the larger map
        enemyRespawnTimer -= dt
        if (enemyRespawnTimer <= 0f && enemies.size < 11 + mapDef.difficulty * 3) {
            spawnWaveEnemies(3)
            enemyRespawnTimer = 6.0f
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
                val idealDist = if (e.kind == EnemyKind.GUNNER) 210f else 28f
                if (dist > idealDist) {
                    val mx = cos(e.angle) * spd * dt
                    val my = sin(e.angle) * spd * dt
                    val next = resolveCircleWalls(e.x + mx, e.y + my, e.radius)
                    e.x = next.first
                    e.y = next.second
                }
                if (e.kind == EnemyKind.GUNNER && dist < 410f) {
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
                                color = 0xFFFF3B5CL,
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
            spawnBurst(e.x, e.y, 0xFFFF3B5CL, 14)
            val coinGain = enemyCoinReward(e.kind)
            floatingTexts.add(FloatingText(e.x, e.y - 16f, "+${coinGain}🪙", 0xFFFFB800L))
            callbacks.onEnemyKilled(coinGain, 25 + mapDef.difficulty * 10, e.x, e.y)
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

        val slowMult = if (boss.slowTimer > 0f) 0.55f else 1f
        val angleToPlayer = atan2(playerY - boss.y, playerX - boss.x)

        if (boss.ability == "CHARGE" && boss.telegraphTimer <= 0f) {
            val next = resolveCircleWalls(boss.x + boss.chargeDirX * 360f * slowMult * dt, boss.y + boss.chargeDirY * 360f * slowMult * dt, 38f)
            boss.x = next.first
            boss.y = next.second
            if (dist < 54f) {
                applyDamageToPlayer(24 + mapDef.difficulty * 5, profile)
                boss.ability = "IDLE"
                boss.abilityTimer = 1.8f
            }
            boss.abilityTimer -= dt
            if (boss.abilityTimer <= 0f) {
                boss.ability = "IDLE"
                boss.abilityTimer = 2.0f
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
                        val shots = 8 + boss.phase * 4
                        repeat(shots) { i ->
                            val a = angleToPlayer + (i.toFloat() / shots) * (2f * PI.toFloat())
                            bullets.add(Bullet(boss.x, boss.y, cos(a) * 290f, sin(a) * 290f, 16 + mapDef.difficulty * 4, 0xFFA855F7L, false, radius = 7f))
                        }
                        boss.ability = "IDLE"
                        boss.abilityTimer = 2.2f
                    }
                    "NOVA" -> {
                        boss.novaRadius = 18f
                        screenShake = max(screenShake, 9f)
                        if (dist < 220f) applyDamageToPlayer(28 + mapDef.difficulty * 6, profile)
                        spawnBurst(boss.x, boss.y, 0xFFFF6D00L, 26)
                        boss.ability = "IDLE"
                        boss.abilityTimer = 2.4f
                    }
                    "SUMMON" -> {
                        if (enemies.size < 12) spawnMinionsNear(boss.x, boss.y, 2 + boss.phase)
                        boss.ability = "IDLE"
                        boss.abilityTimer = 2.6f
                    }
                }
                boss.dirtySync = true
            }
            return
        }

        // Slow menacing approach
        val moveSpd = (72f + boss.phase * 14f) * slowMult
        if (dist > 140f) {
            val next = resolveCircleWalls(boss.x + cos(angleToPlayer) * moveSpd * dt, boss.y + sin(angleToPlayer) * moveSpd * dt, 38f)
            boss.x = next.first
            boss.y = next.second
        }

        boss.abilityTimer -= dt
        if (boss.abilityTimer <= 0f) {
            val options = listOf("CHARGE", "BARRAGE", "NOVA", "SUMMON")
            boss.ability = options.random()
            boss.telegraphTimer = 0.75f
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
            if (nextLife <= 0f || nx < 16f || ny < 16f || nx > mapDef.worldSize - 16f || ny > mapDef.worldSize - 16f || hitsWall(nx, ny, b.radius)) {
                spawnBurst(b.x, b.y, b.color, 4)
                iter.remove()
                continue
            }
            var remove = false
            if (b.fromPlayer) {
                for (e in enemies) {
                    if (e.id !in b.hitIds && hypot(nx - e.x, ny - e.y) < e.radius + b.radius) {
                        val dealt = if (b.oneShot) e.hp.coerceAtLeast(1) else b.damage
                        e.hp = (e.hp - dealt).coerceAtLeast(0)
                        e.hitFlash = 0.12f
                        e.aggroed = true
                        if (b.frostSlow) e.slowTimer = 2.5f
                        b.hitIds.add(e.id)
                        floatingTexts.add(
                            FloatingText(
                                e.x,
                                e.y - e.radius,
                                if (b.oneShot) "ВАНШОТ!" else "-$dealt",
                                if (b.oneShot) 0xFFFF1744L else if (b.frostSlow) 0xFF80DEEAL else 0xFFFFFFFFL
                            )
                        )
                        spawnBurst(nx, ny, b.color, if (b.oneShot) 12 else 5)
                        if (!b.piercing) {
                            remove = true
                            break
                        }
                    }
                }
                if (!remove && boss.alive && -999 !in b.hitIds && hypot(nx - boss.x, ny - boss.y) < 40f + b.radius) {
                    val dealt = if (b.oneShot) boss.hp.coerceAtLeast(1) else b.damage
                    boss.hp = (boss.hp - dealt).coerceAtLeast(0)
                    boss.hitFlash = 0.1f
                    boss.dirtySync = true
                    if (b.frostSlow) boss.slowTimer = 2.0f
                    b.hitIds.add(-999)
                    floatingTexts.add(
                        FloatingText(
                            boss.x,
                            boss.y - 44f,
                            if (b.oneShot) "ВАНШОТ!" else "-$dealt",
                            if (b.oneShot) 0xFFFF1744L else 0xFFFFB800L
                        )
                    )
                    spawnBurst(nx, ny, if (b.oneShot) 0xFFFF1744L else 0xFFFFB800L, if (b.oneShot) 18 else 6)
                    if (boss.hp <= 0) {
                        boss.alive = false
                        sessionKills += 3
                        screenShake = 14f
                        spawnBurst(boss.x, boss.y, 0xFFFF6D00L, 38)
                        val rewardCoins = bossCoinReward()
                        floatingTexts.add(FloatingText(boss.x, boss.y - 52f, "БОСС ПОВЕРЖЕН! +${rewardCoins}🪙", 0xFFFFB800L, 1.8f))
                        callbacks.onBossKilled(mapDef.bossName, rewardCoins, 180 + mapDef.difficulty * 60, boss.x, boss.y)
                    }
                    if (!b.piercing) remove = true
                }
            } else {
                if (hypot(nx - playerX, ny - playerY) < 18f + b.radius) {
                    applyDamageToPlayer(b.damage, profile)
                    spawnBurst(nx, ny, 0xFFFF3B5CL, 6)
                    remove = true
                }
            }
            if (remove) {
                iter.remove()
            } else {
                bullets[bullets.indexOf(b)] = b.copy(x = nx, y = ny, life = nextLife)
            }
        }
    }

    private fun applyDamageToPlayer(rawDamage: Int, profile: PlayerProfile) {
        if (!alive || godMode) return
        val reduction = (profile.defenseRating / (profile.defenseRating + 60f)).coerceIn(0f, 0.72f)
        val reduced = (rawDamage * (1f - reduction)).toInt().coerceAtLeast(2)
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
        repeat(count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val sp = Random.nextFloat() * 190f + 50f
            val life = Random.nextFloat() * 0.35f + 0.18f
            particles.add(Particle(x, y, cos(a) * sp, sin(a) * sp, color, Random.nextFloat() * 4f + 3f, life, life))
        }
    }

    private fun moveWithCollision(dx: Float, dy: Float, radius: Float) {
        val tryX = resolveCircleWalls(playerX + dx, playerY, radius)
        playerX = tryX.first
        val tryY = resolveCircleWalls(playerX, playerY + dy, radius)
        playerY = tryY.second
    }

    private fun resolveCircleWalls(cx: Float, cy: Float, radius: Float): Pair<Float, Float> {
        var rx = cx.coerceIn(radius + 20f, mapDef.worldSize - radius - 20f)
        var ry = cy.coerceIn(radius + 20f, mapDef.worldSize - radius - 20f)
        for (w in mapDef.walls) {
            val closestX = rx.coerceIn(w.x, w.x + w.w)
            val closestY = ry.coerceIn(w.y, w.y + w.h)
            val dx = rx - closestX
            val dy = ry - closestY
            val distSq = dx * dx + dy * dy
            if (distSq < radius * radius) {
                val dist = max(0.001f, hypot(dx, dy))
                val push = radius - dist
                rx += (dx / dist) * push
                ry += (dy / dist) * push
            }
        }
        return rx to ry
    }

    private fun hitsWall(px: Float, py: Float, r: Float): Boolean {
        return mapDef.walls.any { w: WallRect ->
            if (w.kind == 3) false // Bullets fly over lava rivers!
            else px + r > w.x && px - r < w.x + w.w && py + r > w.y && py - r < w.y + w.h
        }
    }

    private data class Quad(val hp: Int, val spd: Float, val dmg: Int, val rad: Float)
}
