package com.example.game.engine

import com.example.game.math.Vec3

object GameConstants {
    const val ARENA_RADIUS = 24.0f
    const val VOID_DEATH_Y = -6.5f
    const val PLAYER_EYE_HEIGHT = 2.0f
    const val PLAYER_HIT_RADIUS = 0.72f

    // Pre-allocated pool sizes (strictly exceeding prompt minimums: 220/160/120)
    const val MAX_DAGGERS = 260
    const val MAX_SPARKS = 200
    const val MAX_GEMS = 140
    const val MAX_SQUIDS = 8
    const val MAX_SKULL1 = 80
    const val MAX_SKULL2 = 40
    const val MAX_CENTIPEDES = 8
    const val CENTIPEDE_SEGMENTS = 20
    const val CENTIPEDE_HISTORY_LEN = 260
    const val MAX_SPIDERS = 26
    const val MAX_EGGS = 16
    const val MAX_TELEGRAPHS = 24
    const val MAX_ABYSS_EMBERS = 48
    const val MAX_CULTISTS = 12
    const val MAX_ABOMINATIONS = 4
    const val MAX_TENDRILS = 10
    const val MAX_ENEMY_BOLTS = 48
    const val MAX_POWERUPS = 10

    // Exact 4-tier progression thresholds
    const val TIER2_GEMS = 10
    const val TIER3_GEMS = 70
    const val TIER4_HOMING_UNSPENT = 150

    // Symmetrical low obsidian cover pillars (blocks EnemyBolts & daggers, standable on top)
    val ARENA_PILLARS: Array<ArenaPillar> = arrayOf(
        ArenaPillar(x =  8.2f, z =  8.2f, radius = 1.25f, height = 1.65f),
        ArenaPillar(x = -8.2f, z =  8.2f, radius = 1.25f, height = 1.65f),
        ArenaPillar(x =  8.2f, z = -8.2f, radius = 1.25f, height = 1.65f),
        ArenaPillar(x = -8.2f, z = -8.2f, radius = 1.25f, height = 1.65f)
    )
}

data class ArenaPillar(
    val x: Float,
    val z: Float,
    val radius: Float,
    val height: Float
)

enum class WeaponSkin(
    val displayName: String,
    val requirementLabel: String,
    val r: Float,
    val g: Float,
    val b: Float
) {
    EMBER("EMBER", "DEFAULT", 1.00f, 0.42f, 0.10f),
    BLOODMOON("CRIMSON", "60s RUN", 1.00f, 0.12f, 0.22f),
    AMETHYST("AMETHYST", "COMBO x10", 0.78f, 0.24f, 1.00f),
    VERDANT("ABYSSAL", "ELDER EYE", 0.18f, 1.00f, 0.56f),
    SOLARIS("SOLARIS", "GIGAPEDE", 1.00f, 0.90f, 0.42f)
}

enum class WeaponMode(val label: String) {
    DAGGERS("DAGGERS"),
    VOID_LANCE("LANCE"),
    REAPER_SCYTHE("SCYTHE")
}

enum class PerkType(val title: String, val desc: String) {
    BLOOD_MAGNET("BLOOD MAGNET", "+55% gem pull radius & faster snap"),
    STRAFE_PHANTOM("STRAFE PHANTOM", "+22% move speed & stronger jumps"),
    PIERCING_SIGIL("PIERCING SIGIL", "+35% weapon damage & sharper strikes"),
    ELDRITCH_CAPACITOR("CAPACITOR", "Homing kills refund charges"),
    QUICKFIRE_SIGIL("QUICKFIRE", "+30% faster fire rate on all weapons"),
    ABYSSAL_WARD("ABYSSAL WARD", "Gain +1 spectral shield charge")
}

enum class PowerUpType(val label: String) {
    OVERDRIVE("OVERDRIVE"),
    TIME_RIFT("TIME RIFT"),
    VOID_NOVA("VOID NOVA"),
    WARD_ORB("WARD +1")
}

enum class DeathCause(val displayName: String) {
    NONE(""),
    VOID("FELL INTO VOID"),
    SQUID("SQUID SPAWNER"),
    SKULL1("SKULL I SWARM"),
    SKULL2("SKULL II HUNTER"),
    CENTIPEDE("CENTIPEDE"),
    GIGAPEDE("GIGAPEDE"),
    SPIDER("SPIDER THIEF"),
    SPIDER_MINI("HATCHLING SPIDER"),
    CULTIST("ELDRITCH ACOLYTE"),
    ABOMINATION("ELDER EYE ABOMINATION"),
    TENDRIL("VOID TENDRIL"),
    ELDRITCH_BOLT("ELDRITCH BOLT")
}

class AmbientEmberEntity {
    var x = 0f
    var y = 0f
    var z = 0f
    var riseSpeed = 1.5f
    var driftPhase = 0f
    var scale = 0.12f
    var r = 1f
    var g = 0.35f
    var b = 0.08f
}

class DaggerEntity {
    var active = false
    var isHoming = false
    var emitLight = false
    var weaponKind = WeaponMode.DAGGERS
    var pierceLeft = 0
    var pos = Vec3()
    var prevPos = Vec3()
    var vel = Vec3()
    var damage = 1f
    var hitRadius = 0.35f
    var life = 0f
    var yaw = 0f
    var pitch = 0f
    var styleSlot = WeaponStyleSlot.DAGGER_T1
    var trailAccum = 0f
}

class EnemyBoltEntity {
    var active = false
    var pos = Vec3()
    var vel = Vec3()
    var life = 0f
    var radius = 0.42f
}

class CultistEntity : EnemyBase() {
    var orbitAngle = 0f
    var orbitRadius = 14.5f
    var castTimer = 2.6f
    var bobPhase = 0f
}

class AbominationEntity : EnemyBase() {
    var orbitAngle = 0f
    var spinAngle = 0f
    var eyePulse = 0f
    var volleyTimer = 3.8f
    var enraged = false
}

class TendrilEntity {
    var active = false
    var x = 0f
    var z = 0f
    var age = 0f
    var duration = 2.6f
    var height = 0f
    var hp = 4f
    var hitFlash = 0f
}

class PowerUpEntity {
    var active = false
    var type = PowerUpType.OVERDRIVE
    var pos = Vec3()
    var spin = 0f
    var life = 16f
}

class SparkEntity {
    var active = false
    var pos = Vec3()
    var vel = Vec3()
    var r = 1f
    var g = 0.5f
    var b = 0.1f
    var scale = 0.14f
    var life = 0f
    var maxLife = 0.4f
    var style = TrailStyle.EMBERS
    var dirX = 0f
    var dirY = 0f
    var dirZ = 1f
    var spinPhase = 0f
}

class GemEntity {
    var active = false
    var pos = Vec3()
    var vel = Vec3()
    var spin = 0f
    var grounded = false
    var isMagnetizing = false
    var age = 0f
    var claimedBySpiderIndex = -1
}

class TelegraphEntity {
    var active = false
    var x = 0f
    var z = 0f
    var r = 1f
    var g = 0.2f
    var b = 0.1f
    var timer = 0f
    var duration = 0.7f
}

enum class EnemyKind {
    SQUID,
    SKULL1,
    SKULL2,
    CENTIPEDE,
    GIGAPEDE,
    SPIDER,
    SPIDER_EGG,
    CULTIST,
    ABOMINATION,
    TENDRIL
}

open class EnemyBase {
    var active = false
    var pos = Vec3()
    var vel = Vec3()
    var yaw = 0f
    var hp = 1f
    var maxHp = 1f
    var radius = 0.7f
    var telegraphTimer = 0f
    var hitFlash = 0f
    var age = 0f

    val isLethal: Boolean
        get() = active && telegraphTimer <= 0f
}

class SquidEntity : EnemyBase() {
    var orbitAngle = 0f
    var orbitDir = 1f
    var spinAngle = 0f
    var spawnTimer = 11.5f
    var crystalWorld = Vec3()
    var crystalRadius = 0.85f
    var bodyRadius = 1.42f
}

class SkullEntity : EnemyBase() {
    var isTier2 = false
    var bobPhase = 0f
    var dodgeCooldown = 0f
    var dodgeDirX = 0f
    var dodgeDirZ = 0f
}

class CentipedeSegment {
    var active = false
    var hasGem = true
    var hp = 2f
    var maxHp = 2f
    var hitFlash = 0f
    var pos = Vec3()
    var yaw = 0f
    var pitch = 0f
}

class CentipedeEntity : EnemyBase() {
    val segments = Array(GameConstants.CENTIPEDE_SEGMENTS) { CentipedeSegment() }
    val historyX = FloatArray(GameConstants.CENTIPEDE_HISTORY_LEN)
    val historyY = FloatArray(GameConstants.CENTIPEDE_HISTORY_LEN)
    val historyZ = FloatArray(GameConstants.CENTIPEDE_HISTORY_LEN)
    var historyHead = 0
    var slitherPhase = 0f
    var diveTimer = 0f
    var livingSegments = 0
    var segmentCount = 14
    var initialTotalHp = 36f
    var isGigapede = false
    var isFragment = false
    var enraged = false
    var knockX = 0f
    var knockZ = 0f
    var dirX = 0f
    var dirZ = 1f
}

class SpiderEntity : EnemyBase() {
    var isMini = false
    var carriedGems = 0
    var hopTimer = 0.5f
    var targetGemIndex = -1
    var eggLayTimer = 2.8f
}

class SpiderEggEntity : EnemyBase() {
    var hatchTimer = 5.2f
    var pulsePhase = 0f
    var storedGems = 1
}
