package com.example.game

enum class PickupKind {
    COINS,
    MEDKIT,
    SHIELD,
    TURBO,
    MAGNET
}

data class GroundPickup(
    val id: Int,
    val kind: PickupKind,
    var x: Float,
    var y: Float,
    val value: Int,
    var life: Float = 16f,
    val maxLife: Float = 16f,
    val bobPhase: Float = 0f
)

data class ExplosiveBarrel(
    val id: Int,
    val x: Float,
    val y: Float,
    var hp: Int = 36,
    val maxHp: Int = 36,
    val blastRadius: Float = 155f,
    var hitFlash: Float = 0f,
    var exploded: Boolean = false
)

data class ActiveGrenade(
    val id: Int,
    val startX: Float,
    val startY: Float,
    val targetX: Float,
    val targetY: Float,
    var elapsed: Float = 0f,
    val flightSec: Float = 0.50f,
    val fuseSec: Float = 1.05f,
    val blastRadius: Float = 175f,
    val damage: Int = 180
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    var radius: Float = 12f,
    val maxRadius: Float = 160f,
    val color: Long = 0xFFFF6D00L,
    var life: Float = 0.36f,
    val maxLife: Float = 0.36f
)

enum class ArenaEventKind(val title: String, val accentHex: Long) {
    NONE("", 0xFF00E5FFL),
    HORDE("КРОВАВАЯ ОРДА • ×1.5 монет", 0xFFFF3B5CL),
    AIRDROP("СБРОС СНАБЖЕНИЯ • Ищи сундук!", 0xFFFFB800L),
    OVERCHARGE("ПЕРЕГРУЗКА • Огонь и криты ×2!", 0xFF00E5FFL)
}
