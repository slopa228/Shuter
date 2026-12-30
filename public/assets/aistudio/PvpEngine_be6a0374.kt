package com.example.game

import com.example.data.model.DecorKind
import com.example.data.model.GameCatalog
import com.example.data.model.GameMapDef
import com.example.data.model.MapDecor
import com.example.data.model.MapRoad
import com.example.data.model.PlayerProfile
import com.example.data.model.PvpPlayerState
import com.example.data.model.WallRect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class PvpBullet(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Int,
    val color: Long,
    val fromLocal: Boolean,
    val radius: Float = 5.5f,
    var life: Float = 1.6f,
    val ignoreWalls: Boolean = false
)

data class PvpOpponent(
    var userId: String = "bot",
    val motion: DeadReckoning = DeadReckoning(),
    var nickname: String = "Бот-Дуэлянт",
    var x: Float = 1220f,
    var y: Float = 500f,
    var aimAngle: Float = PI.toFloat(),
    var hp: Int = 200,
    var maxHp: Int = 200,
    var armor: Int = 50,
    var maxArmor: Int = 50,
    var weaponId: String = "plasma_rifle",
    var skinColor: String = "#E0AC69",
    var hairStyle: Int = 1,
    var hairColor: String = "#DC2626",
    var outfitColor: String = "#B91C1C",
    var shooting: Boolean = false,
    var alive: Boolean = true,
    var hitFlash: Float = 0f,
    var muzzleFlash: Float = 0f,
    var walkCycle: Float = 0f,
    var isMoving: Boolean = false,
    var targetX: Float = 1220f,
    var targetY: Float = 500f,
    var targetAimAngle: Float = PI.toFloat(),
    var hasRemoteSnapshot: Boolean = false,
    var moveHoldTimer: Float = 0f
)

class PvpEngine(
    private val onLocalShot: (x: Float, y: Float, angle: Float) -> Unit,
    private val onLocalHitOpponent: (damage: Int, targetUid: String, killed: Boolean) -> Unit,
    private val onLocalDied: () -> Unit,
    private val onMatchEnded: (won: Boolean) -> Unit
) {
    val arenaWidth = 1400f
    val arenaHeight = 1000f

    val arenaMap: GameMapDef = buildPvpArenaMap()

    var isBotMode = false
    var isHost = true
    var targetScore = 5
    var localScore = 0
    var opponentScore = 0
    var matchFinished = false
    var localWon = false
    // Owner-only admin toggles (strictly gated by ognenuidrakon@gmail.com)
    var autoAimEnabled = false
    var wallbangEnabled = false
    var noclipEnabled = false
    var superSpeedEnabled = false
    var rapidFireEnabled = false
    var oneShotEnabled = false
    var godModeEnabled = false

    // Local player state
    var playerX = 180f
    var playerY = 500f
    var aimAngle = 0f
    var aimDistRatio = 0.72f // 0.25..1.0 distance factor for crosshair reticle
    var hp = 200
    var maxHp = 200
    var armor = 60
    var maxArmor = 60
    var ammoInMag = 12
    var maxAmmo = 12
    var reloadTimer = 0f
    var fireCooldown = 0f
    var muzzleFlash = 0f
    var hitFlash = 0f
    var hitMarkerTimer = 0f
    var killMarker = false
    var screenShake = 0f
    var walkCycle = 0f
    var isMoving = false
    var alive = true
    var respawnTimer = 0f
    var lastWeaponId = "rusty_pistol"
    var worldTimeSec = 0f

    val opponent = PvpOpponent()
    val bullets = mutableListOf<PvpBullet>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()

    private var botMoveTimer = 0f
    private var botStrafeDir = 1f
    private var botFireTimer = 0.7f
    private var botRespawnTimer = 0f
    private var respawnInvuln = 0f
    private var remoteShotCooldown = 0f

    fun startMatch(profile: PlayerProfile, host: Boolean, botMode: Boolean, goal: Int = 5) {
        isHost = host
        isBotMode = botMode
        targetScore = goal
        localScore = 0
        opponentScore = 0
        matchFinished = false
        localWon = false
        bullets.clear()
        particles.clear()
        floatingTexts.clear()
        hitMarkerTimer = 0f
        killMarker = false
        resetLocalSpawn(profile)
        if (botMode) {
            opponent.apply {
                userId = "bot_duelist"
                nickname = "Бот-Снайпер"
                x = 1220f
                y = 500f
                aimAngle = PI.toFloat()
                maxHp = max(180, profile.maxHp.coerceAtMost(420))
                hp = maxHp
                maxArmor = max(40, profile.maxArmor.coerceAtMost(140))
                armor = maxArmor
                weaponId = "plasma_rifle"
                alive = true
                hitFlash = 0f
                targetX = 1220f
                targetY = 500f
                targetAimAngle = PI.toFloat()
                hasRemoteSnapshot = false
                moveHoldTimer = 0f
            }
            botRespawnTimer = 0f
            botFireTimer = 0.8f
        } else {
            opponent.hasRemoteSnapshot = false
            opponent.moveHoldTimer = 0f
        }
    }

    fun resetLocalSpawn(profile: PlayerProfile) {
        val sx = if (isHost) 180f else 1220f
        val sy = 500f
        val safe = resolveCircleWalls(sx, sy, 18f)
        playerX = safe.first
        playerY = safe.second
        aimAngle = if (isHost) 0f else PI.toFloat()
        val w = GameCatalog.weaponById(profile.equippedWeaponId)
        lastWeaponId = w.id
        maxAmmo = w.magSize
        ammoInMag = w.magSize
        reloadTimer = 0f
        fireCooldown = 0f
        maxHp = profile.maxHp.coerceIn(120, 600)
        hp = maxHp
        maxArmor = profile.maxArmor.coerceIn(0, 220)
        armor = maxArmor
        alive = true
        respawnTimer = 0f
        respawnInvuln = 1.2f
        hitFlash = 0f
    }

    fun startReload(profile: PlayerProfile) {
        if (!alive || reloadTimer > 0f) return
        val w = GameCatalog.weaponById(profile.equippedWeaponId)
        if (ammoInMag < w.magSize) {
            reloadTimer = w.reloadSec
        }
    }

    fun useMedkit() {
        if (!alive || matchFinished) return
        hp = (hp + 70).coerceAtMost(maxHp)
        armor = (armor + 25).coerceAtMost(maxArmor)
        floatingTexts.add(FloatingText(playerX, playerY - 28f, "+70 HP", 0xFF65A30DL))
        spawnBurst(playerX, playerY, 0xFF65A30DL, 10)
    }

    fun fullHealOwner() {
        alive = true
        respawnTimer = 0f
        hp = maxHp
        armor = maxArmor
        ammoInMag = maxAmmo
        reloadTimer = 0f
        floatingTexts.add(FloatingText(playerX, playerY - 32f, "FULL HP!", 0xFF65A30DL))
        spawnBurst(playerX, playerY, 0xFF65A30DL, 18)
    }

    fun teleportToOpponent(): Boolean {
        if (!opponent.alive) return false
        spawnBurst(playerX, playerY, 0xFF00E5FFL, 16)
        val rawX = opponent.x + (if (playerX < opponent.x) -58f else 58f)
        val rawY = opponent.y
        val target = if (noclipEnabled) {
            rawX.coerceIn(38f, arenaWidth - 38f) to rawY.coerceIn(38f, arenaHeight - 38f)
        } else {
            resolveCircleWalls(rawX, rawY, 18f)
        }
        playerX = target.first
        playerY = target.second
        spawnBurst(playerX, playerY, 0xFF00E5FFL, 20)
        floatingTexts.add(FloatingText(playerX, playerY - 34f, "БЛИНК!", 0xFF00E5FFL))
        return true
    }

    fun winMatchInstant() {
        if (matchFinished) return
        localScore = targetScore
        matchFinished = true
        localWon = true
        onMatchEnded(true)
    }

    fun applyRemoteOpponent(remote: PvpPlayerState) {
        if (isBotMode) return
        val nx = remote.x.toFloat().coerceIn(38f, arenaWidth - 38f)
        val ny = remote.y.toFloat().coerceIn(38f, arenaHeight - 38f)
        val nAim = remote.aimAngle.toFloat()
        val snapDistance = hypot(nx - opponent.x, ny - opponent.y)
        val shouldSnap = !opponent.hasRemoteSnapshot ||
            (!opponent.alive && remote.alive) ||
            snapDistance > 360f
        opponent.userId = remote.userId
        opponent.nickname = remote.nickname
        opponent.motion.onSnapshot(nx, ny)
        opponent.targetX = nx
        opponent.targetY = ny
        opponent.targetAimAngle = nAim
        opponent.hasRemoteSnapshot = true
        if (shouldSnap) {
            opponent.x = nx
            opponent.y = ny
            opponent.aimAngle = nAim
            opponent.isMoving = false
            opponent.moveHoldTimer = 0f
        } else if (hypot(nx - opponent.x, ny - opponent.y) > 2.0f) {
            opponent.moveHoldTimer = 0.16f
        }
        opponent.hp = remote.hp.toInt().coerceAtLeast(0)
        opponent.maxHp = remote.maxHp.toInt().coerceAtLeast(1)
        opponent.armor = remote.armor.toInt().coerceAtLeast(0)
        opponent.maxArmor = remote.maxArmor.toInt().coerceAtLeast(0)
        opponent.weaponId = remote.weaponId
        opponent.skinColor = remote.skinColor
        opponent.hairStyle = remote.hairStyle.toInt()
        opponent.hairColor = remote.hairColor
        opponent.outfitColor = remote.outfitColor
        opponent.shooting = remote.shooting
        if (remote.shooting) opponent.muzzleFlash = 0.1f
        opponent.alive = remote.alive
    }

    private fun lerpAngleRad(current: Float, target: Float, alpha: Float): Float {
        var diff = (target - current) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return current + diff * alpha
    }

    fun spawnRemoteShotVisual(sx: Float, sy: Float, angle: Float, weaponId: String) {
        if (remoteShotCooldown > 0f) return
        remoteShotCooldown = 0.06f
        val w = GameCatalog.weaponById(weaponId)
        opponent.muzzleFlash = 0.1f
        bullets.add(
            PvpBullet(
                x = sx + cos(angle) * 20f,
                y = sy + sin(angle) * 20f,
                vx = cos(angle) * w.bulletSpeed.coerceAtMost(1050f),
                vy = sin(angle) * w.bulletSpeed.coerceAtMost(1050f),
                damage = 0, // Damage is delivered reliably via PvP hit event
                color = 0xFFEF4444L,
                fromLocal = false,
                radius = 5.5f
            )
        )
    }

    fun applyIncomingDamage(rawDamage: Int, profile: PlayerProfile, allowLethal: Boolean = false) {
        if (!alive || matchFinished || respawnInvuln > 0f || godModeEnabled) return
        val dmg = rawDamage.coerceIn(1, if (allowLethal) 999 else 95)
        val armorAbsorb = if (armor > 0) min(armor, (dmg * 0.55f).toInt().coerceAtLeast(1)) else 0
        armor -= armorAbsorb
        val hpLoss = dmg - armorAbsorb
        hp = (hp - hpLoss).coerceAtLeast(0)
        hitFlash = 0.22f
        screenShake = max(screenShake, 6f)
        floatingTexts.add(FloatingText(playerX, playerY - 26f, "-$dmg", 0xFFEF4444L))
        spawnBurst(playerX, playerY, 0xFFEF4444L, 7)
        if (hp <= 0) {
            alive = false
            respawnTimer = 2.2f
            opponentScore++
            spawnBurst(playerX, playerY, 0xFFDC2626L, 24)
            onLocalDied()
            if (isBotMode && opponentScore >= targetScore) {
                matchFinished = true
                localWon = false
                onMatchEnded(false)
            }
        }
    }

    /** Raycasts from (playerX, playerY) along aimAngle to place the tactical crosshair accurately before walls. */
    fun computeCrosshairPoint(maxRange: Float = 360f): Pair<Float, Float> {
        if (autoAimEnabled && opponent.alive) {
            return opponent.x to opponent.y
        }
        val desired = (maxRange * aimDistRatio.coerceIn(0.28f, 1.0f)).coerceAtLeast(70f)
        val dx = cos(aimAngle)
        val dy = sin(aimAngle)
        if (wallbangEnabled) {
            val tx = (playerX + dx * desired).coerceIn(22f, arenaWidth - 22f)
            val ty = (playerY + dy * desired).coerceIn(22f, arenaHeight - 22f)
            return tx to ty
        }
        val step = 12f
        var dist = 24f
        while (dist < desired) {
            val px = playerX + dx * dist
            val py = playerY + dy * dist
            if (px < 20f || px > arenaWidth - 20f || py < 20f || py > arenaHeight - 20f || hitsWall(px, py, 3f)) {
                return (playerX + dx * (dist - step * 0.5f)) to (playerY + dy * (dist - step * 0.5f))
            }
            dist += step
        }
        return (playerX + dx * desired) to (playerY + dy * desired)
    }

    fun step(
        dtRaw: Float,
        moveX: Float,
        moveY: Float,
        aimActive: Boolean,
        aimX: Float,
        aimY: Float,
        isFiring: Boolean,
        profile: PlayerProfile
    ) {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        worldTimeSec += dt
        if (screenShake > 0f) screenShake = max(0f, screenShake - dt * 28f)
        if (muzzleFlash > 0f) muzzleFlash = max(0f, muzzleFlash - dt)
        if (hitFlash > 0f) hitFlash = max(0f, hitFlash - dt)
        if (hitMarkerTimer > 0f) hitMarkerTimer = max(0f, hitMarkerTimer - dt)
        if (opponent.hitFlash > 0f) opponent.hitFlash = max(0f, opponent.hitFlash - dt)
        if (opponent.muzzleFlash > 0f) opponent.muzzleFlash = max(0f, opponent.muzzleFlash - dt)
        if (respawnInvuln > 0f) respawnInvuln = max(0f, respawnInvuln - dt)
        if (remoteShotCooldown > 0f) remoteShotCooldown = max(0f, remoteShotCooldown - dt)

        if (floatingTexts.size > 16) floatingTexts.subList(0, floatingTexts.size - 16).clear()
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.90f
            p.vy *= 0.90f
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }

        val ftIter = floatingTexts.iterator()
        while (ftIter.hasNext()) {
            val ft = ftIter.next()
            ft.y -= 34f * dt
            ft.life -= dt
            if (ft.life <= 0f) ftIter.remove()
        }

        if (matchFinished) return

        // Manual crosshair orientation by default; owner-only auto-aim locks onto opponent when enabled
        if (autoAimEnabled && opponent.alive) {
            aimAngle = atan2(opponent.y - playerY, opponent.x - playerX)
        } else {
            val aMag = hypot(aimX, aimY)
            if (aimActive && aMag > 0.14f) {
                aimAngle = atan2(aimY, aimX)
                aimDistRatio = (aMag * 1.15f).coerceIn(0.32f, 1.0f)
            }
        }

        if (!alive) {
            respawnTimer -= dt
            if (respawnTimer <= 0f) {
                resetLocalSpawn(profile)
            }
        } else {
            val mMag = hypot(moveX, moveY)
            isMoving = mMag > 0.08f
            if (isMoving) {
                val spd = profile.moveSpeed.coerceIn(220f, 340f) * (if (superSpeedEnabled) 2.2f else 1f)
                val nx = moveX / max(1f, mMag)
                val ny = moveY / max(1f, mMag)
                if (noclipEnabled) {
                    playerX = (playerX + nx * spd * dt).coerceIn(38f, arenaWidth - 38f)
                    playerY = (playerY + ny * spd * dt).coerceIn(38f, arenaHeight - 38f)
                } else {
                    movePlayerWithCollision(nx * spd * dt, ny * spd * dt, 18f)
                }
                walkCycle += dt * (if (superSpeedEnabled) 18f else 11f)
            }

            // Reload & firing along exact manual crosshair angle
            val weapon = GameCatalog.weaponById(profile.equippedWeaponId)
            if (lastWeaponId != weapon.id) {
                lastWeaponId = weapon.id
                maxAmmo = weapon.magSize
                ammoInMag = weapon.magSize
                reloadTimer = 0f
            }
            if (reloadTimer > 0f) {
                reloadTimer -= dt
                if (reloadTimer <= 0f) ammoInMag = weapon.magSize
            }
            if (fireCooldown > 0f) fireCooldown -= dt

            if (isFiring && (reloadTimer <= 0f || rapidFireEnabled) && fireCooldown <= 0f) {
                if (ammoInMag <= 0 && !rapidFireEnabled) {
                    reloadTimer = weapon.reloadSec
                } else {
                    fireLocalWeapon(weapon.id, profile)
                }
            }
        }

        if (isBotMode) {
            updateBotOpponent(dt, profile)
        } else if (opponent.hasRemoteSnapshot) {
            val prevX = opponent.x
            val prevY = opponent.y
            opponent.targetX = opponent.motion.predictX().coerceIn(38f, arenaWidth - 38f)
            opponent.targetY = opponent.motion.predictY().coerceIn(38f, arenaHeight - 38f)
            val posAlpha = 1f - exp(-14f * dt)
            val aimAlpha = 1f - exp(-18f * dt)
            opponent.x += (opponent.targetX - opponent.x) * posAlpha
            opponent.y += (opponent.targetY - opponent.y) * posAlpha
            opponent.aimAngle = lerpAngleRad(opponent.aimAngle, opponent.targetAimAngle, aimAlpha)
            val moved = hypot(opponent.x - prevX, opponent.y - prevY)
            if (moved > 0.25f || hypot(opponent.targetX - opponent.x, opponent.targetY - opponent.y) > 2.5f) {
                opponent.moveHoldTimer = 0.14f
            } else if (opponent.moveHoldTimer > 0f) {
                opponent.moveHoldTimer = max(0f, opponent.moveHoldTimer - dt)
            }
            opponent.isMoving = opponent.moveHoldTimer > 0f && opponent.alive
            if (opponent.isMoving) {
                opponent.walkCycle += dt * 11f
            }
            if (opponent.shooting && opponent.alive) {
                opponent.muzzleFlash = max(opponent.muzzleFlash, 0.08f)
            }
        }

        updateBullets(dt, profile)
    }

    private fun fireLocalWeapon(weaponId: String, profile: PlayerProfile) {
        val weapon = GameCatalog.weaponById(weaponId)
        val fairBaseDmg = when {
            weapon.oneShot || weapon.mapWipe -> 68
            weapon.damage > 70 -> 60
            else -> weapon.damage
        }
        val dmg = if (oneShotEnabled) 999
        else (fairBaseDmg * (1f + profile.damageUpgrade.toInt() * 0.04f)).toInt().coerceIn(8, 82)
        val halfSpread = if (autoAimEnabled) 0f else weapon.spreadDeg.coerceAtMost(14f) * (PI.toFloat() / 180f)
        repeat(weapon.pellets) { pIdx ->
            val offset = if (weapon.pellets > 1 && halfSpread > 0f) {
                val t = (pIdx.toFloat() / (weapon.pellets - 1)) - 0.5f
                t * halfSpread * 2f
            } else if (halfSpread > 0f) {
                (Random.nextFloat() - 0.5f) * halfSpread * 0.5f
            } else {
                0f
            }
            val a = aimAngle + offset
            bullets.add(
                PvpBullet(
                    x = playerX + cos(a) * 20f,
                    y = playerY + sin(a) * 20f,
                    vx = cos(a) * weapon.bulletSpeed.coerceIn(660f, 1150f),
                    vy = sin(a) * weapon.bulletSpeed.coerceIn(660f, 1150f),
                    damage = dmg,
                    color = if (oneShotEnabled) 0xFFFF1744L else weapon.bulletColor,
                    fromLocal = true,
                    radius = if (oneShotEnabled) 8.5f else 5.5f,
                    life = if (wallbangEnabled) 2.4f else 1.6f,
                    ignoreWalls = wallbangEnabled
                )
            )
        }
        if (!rapidFireEnabled) ammoInMag--
        fireCooldown = if (rapidFireEnabled) (weapon.fireCooldownSec * 0.35f).coerceAtLeast(0.06f)
        else weapon.fireCooldownSec.coerceAtLeast(0.11f)
        muzzleFlash = 0.09f
        screenShake = max(screenShake, 2.5f)
        if (ammoInMag == 0 && !rapidFireEnabled) reloadTimer = weapon.reloadSec
        onLocalShot(playerX, playerY, aimAngle)
    }

    private fun updateBotOpponent(dt: Float, profile: PlayerProfile) {
        if (!opponent.alive) {
            botRespawnTimer -= dt
            if (botRespawnTimer <= 0f) {
                val safe = resolveCircleWalls(1220f, 500f, 18f)
                opponent.x = safe.first
                opponent.y = safe.second
                opponent.hp = opponent.maxHp
                opponent.armor = opponent.maxArmor
                opponent.alive = true
            }
            return
        }
        val dx = playerX - opponent.x
        val dy = playerY - opponent.y
        val dist = hypot(dx, dy)
        val angleToPlayer = atan2(dy, dx)
        opponent.aimAngle = angleToPlayer

        botMoveTimer -= dt
        if (botMoveTimer <= 0f) {
            botMoveTimer = Random.nextFloat() * 1.4f + 0.8f
            botStrafeDir = if (Random.nextBoolean()) 1f else -1f
        }
        val strafeAngle = angleToPlayer + (PI.toFloat() / 2f) * botStrafeDir
        val approach = when {
            dist > 440f -> 0.7f
            dist < 220f -> -0.6f
            else -> 0.0f
        }
        val mvx = (cos(angleToPlayer) * approach + cos(strafeAngle) * 0.85f) * 165f * dt
        val mvy = (sin(angleToPlayer) * approach + sin(strafeAngle) * 0.85f) * 165f * dt
        val next = resolveCircleWalls(opponent.x + mvx, opponent.y + mvy, 18f)
        opponent.isMoving = hypot(next.first - opponent.x, next.second - opponent.y) > 0.4f
        if (opponent.isMoving) opponent.walkCycle += dt * 9f
        opponent.x = next.first
        opponent.y = next.second

        botFireTimer -= dt
        if (botFireTimer <= 0f && alive && dist < 560f && hasLineOfSight(opponent.x, opponent.y, playerX, playerY)) {
            botFireTimer = 0.58f + Random.nextFloat() * 0.35f
            val inaccuracy = (Random.nextFloat() - 0.5f) * 0.22f
            val shotA = angleToPlayer + inaccuracy
            opponent.muzzleFlash = 0.1f
            bullets.add(
                PvpBullet(
                    x = opponent.x + cos(shotA) * 20f,
                    y = opponent.y + sin(shotA) * 20f,
                    vx = cos(shotA) * 580f,
                    vy = sin(shotA) * 580f,
                    damage = 22,
                    color = 0xFFEF4444L,
                    fromLocal = false,
                    radius = 5.5f
                )
            )
        }
    }

    private fun updateBullets(dt: Float, profile: PlayerProfile) {
        val iter = bullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            val nx = b.x + b.vx * dt
            val ny = b.y + b.vy * dt
            val life = b.life - dt
            if (life <= 0f || nx < 16f || ny < 16f || nx > arenaWidth - 16f || ny > arenaHeight - 16f || (!b.ignoreWalls && hitsWall(nx, ny, b.radius))) {
                spawnBurst(b.x, b.y, b.color, 4)
                iter.remove()
                continue
            }
            if (b.fromLocal && opponent.alive && hypot(nx - opponent.x, ny - opponent.y) < 20f + b.radius) {
                opponent.hitFlash = 0.16f
                hitMarkerTimer = 0.18f
                spawnBurst(nx, ny, 0xFFE5A93BL, 7)
                floatingTexts.add(FloatingText(opponent.x, opponent.y - 26f, "-${b.damage}", 0xFFE5A93BL))
                if (isBotMode) {
                    val absorb = if (opponent.armor > 0) min(opponent.armor, (b.damage * 0.5f).toInt().coerceAtLeast(1)) else 0
                    opponent.armor -= absorb
                    opponent.hp = (opponent.hp - (b.damage - absorb)).coerceAtLeast(0)
                    if (opponent.hp <= 0) {
                        opponent.alive = false
                        botRespawnTimer = 2.0f
                        killMarker = true
                        hitMarkerTimer = 0.35f
                        localScore++
                        spawnBurst(opponent.x, opponent.y, 0xFFDC2626L, 26)
                        floatingTexts.add(FloatingText(opponent.x, opponent.y - 42f, "ФРАГ!", 0xFFE5A93BL, 1.4f))
                        if (localScore >= targetScore) {
                            matchFinished = true
                            localWon = true
                            onMatchEnded(true)
                        }
                    } else {
                        killMarker = false
                    }
                } else {
                    val predictedKill = (opponent.hp + opponent.armor) <= b.damage
                    killMarker = predictedKill
                    if (predictedKill) {
                        hitMarkerTimer = 0.32f
                        localScore++
                    }
                    onLocalHitOpponent(b.damage, opponent.userId, predictedKill)
                }
                iter.remove()
                continue
            } else if (!b.fromLocal && b.damage > 0 && alive && hypot(nx - playerX, ny - playerY) < 18f + b.radius) {
                applyIncomingDamage(b.damage, profile)
                iter.remove()
                continue
            }
            b.x = nx
            b.y = ny
            b.life = life
        }
    }

    private fun hasLineOfSight(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val d = hypot(x2 - x1, y2 - y1)
        val steps = max(2, (d / 20f).toInt())
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            if (hitsWall(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, 4f)) return false
        }
        return true
    }

    private fun movePlayerWithCollision(dx: Float, dy: Float, radius: Float) {
        val dist = hypot(dx, dy)
        if (dist <= 0.0001f) return
        val maxStep = radius * 0.4f
        val steps = max(1, ceil(dist / maxStep).toInt()).coerceAtMost(12)
        val sx = dx / steps
        val sy = dy / steps
        var cx = playerX
        var cy = playerY
        repeat(steps) {
            val rx = resolveCircleWalls(cx + sx, cy, radius)
            cx = rx.first; cy = rx.second
            val ry = resolveCircleWalls(cx, cy + sy, radius)
            cx = ry.first; cy = ry.second
        }
        playerX = cx
        playerY = cy
    }

    private fun resolveCircleWalls(cx: Float, cy: Float, radius: Float): Pair<Float, Float> {
        var rx = cx.coerceIn(radius + 20f, arenaWidth - radius - 20f)
        var ry = cy.coerceIn(radius + 20f, arenaHeight - radius - 20f)
        repeat(2) {
            for (w in arenaMap.walls) {
                val right = w.x + w.w
                val bottom = w.y + w.h
                val closestX = rx.coerceIn(w.x, right)
                val closestY = ry.coerceIn(w.y, bottom)
                val dx = rx - closestX
                val dy = ry - closestY
                val distSq = dx * dx + dy * dy
                if (distSq < radius * radius) {
                    if (distSq < 0.0001f) {
                        val dLeft = rx - w.x
                        val dRight = right - rx
                        val dTop = ry - w.y
                        val dBottom = bottom - ry
                        when (min(min(dLeft, dRight), min(dTop, dBottom))) {
                            dLeft -> rx = w.x - radius
                            dRight -> rx = right + radius
                            dTop -> ry = w.y - radius
                            else -> ry = bottom + radius
                        }
                    } else {
                        val dist = sqrt(distSq)
                        val push = radius - dist
                        rx += (dx / dist) * push
                        ry += (dy / dist) * push
                    }
                }
            }
            rx = rx.coerceIn(radius + 20f, arenaWidth - radius - 20f)
            ry = ry.coerceIn(radius + 20f, arenaHeight - radius - 20f)
        }
        return rx to ry
    }

    private fun hitsWall(px: Float, py: Float, r: Float): Boolean {
        return arenaMap.walls.any { w ->
            px + r > w.x && px - r < w.x + w.w && py + r > w.y && py - r < w.y + w.h
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Long, count: Int) {
        val n = min(count, (60 - particles.size).coerceAtLeast(0))
        repeat(n) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val sp = Random.nextFloat() * 170f + 45f
            val life = Random.nextFloat() * 0.30f + 0.14f
            particles.add(Particle(x, y, cos(a) * sp, sin(a) * sp, color, Random.nextFloat() * 4f + 3f, life, life))
        }
    }

    private fun buildPvpArenaMap(): GameMapDef {
        return GameMapDef(
            id = "ruins", // uses zombie-survival olive grass & cobblestone theme in MapRenderer!
            name = "Дуэльный Двор",
            subtitle = "Симметричная тактическая арена 1v1",
            worldSize = arenaWidth,
            floorColor = 0xFF1E2918L,
            floorAltColor = 0xFF24301EL,
            wallColor = 0xFF3A3D39L,
            wallTopColor = 0xFF5A5E58L,
            accentColor = 0xFFDC2626L,
            bossType = "GOLEM",
            bossName = "",
            bossMaxHp = 100,
            difficulty = 1,
            playerSpawnX = 180f,
            playerSpawnY = 500f,
            bossSpawnX = 1220f,
            bossSpawnY = 500f,
            roads = listOf(
                MapRoad(60f, 430f, 1280f, 140f, 0xFF4A423AL, 0xFF6B7280L, false),
                MapRoad(630f, 60f, 140f, 880f, 0xFF4A423AL, 0xFF6B7280L, false)
            ),
            decors = listOf(
                MapDecor(700f, 500f, 180f, 180f, DecorKind.HAZARD_PAD),
                MapDecor(360f, 160f, 24f, 24f, DecorKind.STREET_LAMP),
                MapDecor(1040f, 160f, 24f, 24f, DecorKind.STREET_LAMP),
                MapDecor(360f, 840f, 24f, 24f, DecorKind.STREET_LAMP),
                MapDecor(1040f, 840f, 24f, 24f, DecorKind.STREET_LAMP),
                MapDecor(120f, 150f, 42f, 42f, DecorKind.GRASS_TUFT),
                MapDecor(1280f, 150f, 42f, 42f, DecorKind.GRASS_TUFT),
                MapDecor(120f, 870f, 42f, 42f, DecorKind.GRASS_TUFT),
                MapDecor(1280f, 870f, 42f, 42f, DecorKind.GRASS_TUFT),
                MapDecor(520f, 220f, 40f, 40f, DecorKind.RUBBLE),
                MapDecor(880f, 780f, 40f, 40f, DecorKind.RUBBLE)
            ),
            walls = listOf(
                // Left & Right spawn cover buildings (prevents spawn camping)
                WallRect(280f, 390f, 52f, 220f, 0),
                WallRect(1068f, 390f, 52f, 220f, 0),
                // Top & Bottom symmetrical crates
                WallRect(450f, 180f, 120f, 62f, 2),
                WallRect(830f, 180f, 120f, 62f, 2),
                WallRect(450f, 758f, 120f, 62f, 2),
                WallRect(830f, 758f, 120f, 62f, 2),
                // Central corner concrete pillars (tactical peeking!)
                WallRect(590f, 360f, 68f, 68f, 1),
                WallRect(742f, 360f, 68f, 68f, 1),
                WallRect(590f, 572f, 68f, 68f, 1),
                WallRect(742f, 572f, 68f, 68f, 1),
                // Outer boundary walls (bottom/right edges strictly clipped to 1400x1000)
                WallRect(0f, 0f, 1400f, 22f, 0),
                WallRect(0f, 978f, 1400f, 22f, 0),
                WallRect(0f, 0f, 22f, 1000f, 0),
                WallRect(1378f, 0f, 22f, 1000f, 0)
            ),
            chestSpawns = emptyList()
        )
    }
}
