package com.example.game.engine

/**
 * Deterministic ~2-minute escalating timeline followed by a repeating endless wave loop.
 */
class SpawnDirector {
    data class SpawnEvent(
        val timeSec: Float,
        val kind: EnemyKind,
        val angleRad: Float,
        val distance: Float,
        val count: Int = 1
    )

    private val timeline: Array<SpawnEvent> = arrayOf(
        // Opening wave: lone Squid spawner & flanking skulls
        SpawnEvent(1.2f, EnemyKind.SQUID, 0.0f, 18.5f, 1),
        SpawnEvent(4.0f, EnemyKind.SKULL1, 1.5f, 17.5f, 3),
        SpawnEvent(8.5f, EnemyKind.CULTIST, -1.6f, 14.5f, 1),
        SpawnEvent(13.0f, EnemyKind.SQUID, 2.2f, 18.5f, 1),
        SpawnEvent(17.5f, EnemyKind.SKULL2, 0.9f, 19.0f, 2),

        // Early escalation: Spider gem thief, Void Tendril & Centipede rise
        SpawnEvent(22.0f, EnemyKind.SPIDER, -2.4f, 16.5f, 1),
        SpawnEvent(26.0f, EnemyKind.TENDRIL, 0.4f, 7.5f, 2),
        SpawnEvent(32.0f, EnemyKind.CENTIPEDE, 0.6f, 17.0f, 1),
        SpawnEvent(38.0f, EnemyKind.CULTIST, -1.2f, 15.0f, 2),
        SpawnEvent(44.0f, EnemyKind.SKULL2, 2.0f, 19.0f, 3),

        // Mid-run climax: Lovecraftian Elder Eye Abomination descends!
        SpawnEvent(49.0f, EnemyKind.ABOMINATION, 0.0f, 16.5f, 1),
        SpawnEvent(56.0f, EnemyKind.SKULL1, -0.5f, 19.0f, 7),
        SpawnEvent(62.0f, EnemyKind.TENDRIL, 2.2f, 8.5f, 3),
        SpawnEvent(69.0f, EnemyKind.SKULL2, -2.2f, 19.0f, 4),
        SpawnEvent(75.0f, EnemyKind.GIGAPEDE, -1.8f, 16.5f, 1),

        // Late-minute cosmic horror escalation
        SpawnEvent(84.0f, EnemyKind.SQUID, 0.8f, 18.5f, 1),
        SpawnEvent(88.0f, EnemyKind.CULTIST, 2.9f, 14.5f, 2),
        SpawnEvent(94.0f, EnemyKind.ABOMINATION, 3.1f, 16.5f, 1),
        SpawnEvent(104.0f, EnemyKind.SKULL2, -1.3f, 19.0f, 5),
        SpawnEvent(112.0f, EnemyKind.TENDRIL, -0.6f, 8.0f, 3),
        SpawnEvent(118.0f, EnemyKind.GIGAPEDE, 1.9f, 16.5f, 1)
    )

    private var nextEventIndex = 0
    private var endlessCycle = 0
    private var nextEndlessTime = 126.0f
    var currentWave: Int = 1
        private set

    fun reset() {
        nextEventIndex = 0
        endlessCycle = 0
        nextEndlessTime = 126.0f
        currentWave = 1
    }

    fun update(elapsedSec: Float, onSpawn: (EnemyKind, Float, Float, Int) -> Unit) {
        while (nextEventIndex < timeline.size && elapsedSec >= timeline[nextEventIndex].timeSec) {
            val ev = timeline[nextEventIndex]
            nextEventIndex++
            // 1-based wave number grouped by major escalation beats
            currentWave = 1 + (nextEventIndex / 4)
            onSpawn(ev.kind, ev.angleRad, ev.distance, ev.count)
        }

        // Repeating endless wave escalation after 2 minutes
        if (nextEventIndex >= timeline.size && elapsedSec >= nextEndlessTime) {
            val cycle = endlessCycle++
            currentWave = 7 + cycle
            val baseAngle = (cycle * 1.618f) % 6.28318f
            when (cycle % 4) {
                0 -> {
                    onSpawn(EnemyKind.ABOMINATION, baseAngle, 16.5f, 1)
                    onSpawn(EnemyKind.CULTIST, baseAngle + 1.8f, 14.5f, 2)
                }
                1 -> {
                    onSpawn(EnemyKind.SKULL2, baseAngle, 19.0f, 3 + (cycle / 3).coerceAtMost(6))
                    onSpawn(EnemyKind.TENDRIL, baseAngle - 1.2f, 8.0f, 3)
                }
                2 -> {
                    onSpawn(if (cycle >= 4) EnemyKind.GIGAPEDE else EnemyKind.CENTIPEDE, baseAngle, 16.5f, 1)
                    onSpawn(EnemyKind.SPIDER, baseAngle + 2.5f, 16.0f, 2)
                }
                else -> {
                    onSpawn(EnemyKind.SQUID, baseAngle, 18.5f, 1)
                    onSpawn(EnemyKind.ABOMINATION, baseAngle + 3.14f, 16.5f, 1)
                    onSpawn(EnemyKind.SKULL2, baseAngle + 1.5f, 19.0f, 4)
                }
            }
            val spacing = (9.0f - cycle * 0.25f).coerceAtLeast(4.2f)
            nextEndlessTime = elapsedSec + spacing
        }
    }

    /**
     * Returns a short telegraph label if a major boss or intense wave arrives within [lookaheadSec].
     */
    fun peekUpcoming(elapsedSec: Float, lookaheadSec: Float = 2.6f): String {
        if (nextEventIndex < timeline.size) {
            val ev = timeline[nextEventIndex]
            val delta = ev.timeSec - elapsedSec
            if (delta in 0f..lookaheadSec) {
                return when (ev.kind) {
                    EnemyKind.GIGAPEDE -> "NADCHODZI: GIGAPED"
                    EnemyKind.CENTIPEDE -> "NADCHODZI: STONOGA"
                    EnemyKind.ABOMINATION -> "NADCHODZI: PRADAWNE OKO"
                    EnemyKind.SKULL2 -> if (ev.count >= 4) "NADCHODZI: RÓJ ŁOWCÓW" else ""
                    else -> ""
                }
            }
        } else {
            val delta = nextEndlessTime - elapsedSec
            if (delta in 0f..lookaheadSec) {
                return when (endlessCycle % 4) {
                    0 -> "NADCHODZI: PRADAWNE OKO"
                    2 -> if (endlessCycle >= 4) "NADCHODZI: GIGAPED" else "NADCHODZI: STONOGA"
                    3 -> "NADCHODZI: HORDA OTCHŁANI"
                    else -> "NADCHODZI: FALA ${7 + endlessCycle}"
                }
            }
        }
        return ""
    }
}
