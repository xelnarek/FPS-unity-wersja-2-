package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin real-time stereo PCM synthesizer with 3D spatial panning and
 * inverse-distance attenuation. Zero external MP3/WAV files.
 */
class ProceduralAudioEngine {
    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHUNK_FRAMES = 512
        private const val MAX_VOICES = 28
        private const val TWO_PI = (2.0 * PI).toFloat()
    }

    private enum class VoiceKind {
        NONE,
        SPRAY_SHOT,
        SHOTGUN_SHOT,
        HOMING_SHOT,
        GEM_CHIME,
        SPAWN_BASS,
        ENEMY_HIT,
        ENEMY_DEFLECT,
        ENEMY_DEATH,
        HIT_TICK,
        LEVEL_UP_CHORD,
        PLAYER_DEATH,
        SPIDER_HOP,
        ARMOR_CRUNCH,
        GEM_SHATTER,
        CENTIPEDE_SPLIT
    }

    private class Voice {
        @Volatile var active = false
        var kind = VoiceKind.NONE
        var age = 0f
        var duration = 0.1f
        var phase = 0f
        var phase2 = 0f
        var phase3 = 0f
        var baseFreq = 440f
        var gain = 1f
        var pan = 0f
        var lpState = 0f
    }

    private val voices = Array(MAX_VOICES) { Voice() }
    private var voiceCursor = 0
    private val rng = Random(991)

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile var masterVolume = 0.8f
    @Volatile var isMuted = false

    // Spatialized continuous threat loops
    @Volatile private var skullLoopGain = 0f
    @Volatile private var skullLoopPan = 0f
    @Volatile private var squidLoopGain = 0f
    @Volatile private var squidLoopPan = 0f
    @Volatile private var centipedeLoopGain = 0f
    @Volatile private var centipedeLoopPan = 0f

    private var skullPhase = 0f
    private var squidPhase = 0f
    private var centipedePhase = 0f
    private var centipedeMod = 0f

    // Listener snapshot updated once per simulation frame (zero allocations)
    @Volatile private var listenerX = 0f
    @Volatile private var listenerY = 2f
    @Volatile private var listenerZ = 0f
    @Volatile private var listenerRightX = 1f
    @Volatile private var listenerRightZ = 0f

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun start() {
        if (running) return
        running = true
        audioThread = Thread({ mixLoop() }, "InfernalAudioThread").apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        try {
            audioThread?.join(300)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        audioThread = null
        releaseTrack()
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun updateListener(x: Float, y: Float, z: Float, rightX: Float, rightZ: Float) {
        listenerX = x
        listenerY = y
        listenerZ = z
        listenerRightX = rightX
        listenerRightZ = rightZ
    }

    fun updateThreatLoops(
        skullGain: Float, skullPan: Float,
        squidGain: Float, squidPan: Float,
        centipedeGain: Float, centipedePan: Float
    ) {
        skullLoopGain = skullGain.coerceIn(0f, 1f)
        skullLoopPan = skullPan.coerceIn(-1f, 1f)
        squidLoopGain = squidGain.coerceIn(0f, 1f)
        squidLoopPan = squidPan.coerceIn(-1f, 1f)
        centipedeLoopGain = centipedeGain.coerceIn(0f, 1f)
        centipedeLoopPan = centipedePan.coerceIn(-1f, 1f)
    }

    fun computePanAndAtten(wx: Float, wy: Float, wz: Float, outPanAtten: FloatArray) {
        val dx = wx - listenerX
        val dy = wy - listenerY
        val dz = wz - listenerZ
        val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.8f)
        // Inverse-distance falloff tuned for 24m radius arena
        val atten = (3.4f / (3.4f + dist * 0.62f)).coerceIn(0.03f, 1f)
        val dotRight = (dx * listenerRightX + dz * listenerRightZ) / dist
        outPanAtten[0] = dotRight.coerceIn(-0.92f, 0.92f)
        outPanAtten[1] = atten
    }

    fun playSprayShot(tier: Int) {
        spawnVoice(
            kind = VoiceKind.SPRAY_SHOT,
            duration = 0.055f,
            freq = 660f + tier * 110f + rng.nextFloat() * 140f,
            gain = 0.22f,
            pan = 0.14f
        )
    }

    fun playShotgunShot(tier: Int) {
        spawnVoice(
            kind = VoiceKind.SHOTGUN_SHOT,
            duration = 0.22f,
            freq = 165f + tier * 18f,
            gain = 0.56f,
            pan = 0.08f
        )
    }

    fun playHomingShot() {
        spawnVoice(
            kind = VoiceKind.HOMING_SHOT,
            duration = 0.18f,
            freq = 920f + rng.nextFloat() * 120f,
            gain = 0.34f,
            pan = 0.12f
        )
    }

    fun playGemChime(combo: Int) {
        val semitone = (combo.coerceAtMost(12))
        val pitch = 587.33f * (1f + semitone * 0.055f)
        spawnVoice(
            kind = VoiceKind.GEM_CHIME,
            duration = 0.26f,
            freq = pitch,
            gain = 0.32f,
            pan = 0f
        )
    }

    fun playSpawnBass(wx: Float, wy: Float, wz: Float) {
        val p = panOf(wx, wz)
        val g = attenOf(wx, wy, wz) * 0.65f
        spawnVoice(VoiceKind.SPAWN_BASS, 0.58f, 62f, g, p)
    }

    fun playEnemyHit(wx: Float, wy: Float, wz: Float) {
        spawnVoice(
            kind = VoiceKind.ENEMY_HIT,
            duration = 0.07f,
            freq = 260f + rng.nextFloat() * 90f,
            gain = attenOf(wx, wy, wz) * 0.28f,
            pan = panOf(wx, wz)
        )
    }

    fun playHitTick(streak: Int) {
        val f = 980f + streak.coerceAtMost(18) * 65f
        spawnVoice(VoiceKind.HIT_TICK, 0.042f, f, 0.22f, 0f)
    }

    fun playEnemyDeflect(wx: Float, wy: Float, wz: Float) {
        spawnVoice(
            kind = VoiceKind.ENEMY_DEFLECT,
            duration = 0.14f,
            freq = 1480f + rng.nextFloat() * 240f,
            gain = attenOf(wx, wy, wz) * 0.40f,
            pan = panOf(wx, wz)
        )
    }

    fun playEnemyDeath(wx: Float, wy: Float, wz: Float, heavy: Boolean) {
        spawnVoice(
            kind = VoiceKind.ENEMY_DEATH,
            duration = if (heavy) 0.55f else 0.24f,
            freq = if (heavy) 95f else 185f,
            gain = attenOf(wx, wy, wz) * (if (heavy) 0.72f else 0.44f),
            pan = panOf(wx, wz)
        )
    }

    fun playSpiderHop(wx: Float, wy: Float, wz: Float) {
        spawnVoice(
            kind = VoiceKind.SPIDER_HOP,
            duration = 0.09f,
            freq = 150f + rng.nextFloat() * 40f,
            gain = attenOf(wx, wy, wz) * 0.30f,
            pan = panOf(wx, wz)
        )
    }

    fun playArmorCrunch(wx: Float, wy: Float, wz: Float, heavy: Boolean) {
        spawnVoice(
            kind = VoiceKind.ARMOR_CRUNCH,
            duration = if (heavy) 0.14f else 0.09f,
            freq = (if (heavy) 115f else 175f) + rng.nextFloat() * 45f,
            gain = attenOf(wx, wy, wz) * (if (heavy) 0.52f else 0.36f),
            pan = panOf(wx, wz)
        )
    }

    fun playGemShatter(wx: Float, wy: Float, wz: Float) {
        spawnVoice(
            kind = VoiceKind.GEM_SHATTER,
            duration = 0.24f,
            freq = 1320f + rng.nextFloat() * 420f,
            gain = attenOf(wx, wy, wz) * 0.48f,
            pan = panOf(wx, wz)
        )
    }

    fun playCentipedeSplit(wx: Float, wy: Float, wz: Float) {
        spawnVoice(
            kind = VoiceKind.CENTIPEDE_SPLIT,
            duration = 0.46f,
            freq = 84f,
            gain = attenOf(wx, wy, wz) * 0.78f,
            pan = panOf(wx, wz)
        )
    }

    fun playLevelUpChord(tier: Int) {
        val root = when (tier) {
            2 -> 220f
            3 -> 293.66f
            else -> 392f
        }
        spawnVoice(VoiceKind.LEVEL_UP_CHORD, 0.85f, root, 0.58f, 0f)
    }

    fun playPlayerDeath(isVoid: Boolean) {
        spawnVoice(
            kind = VoiceKind.PLAYER_DEATH,
            duration = 1.05f,
            freq = if (isVoid) 78f else 110f,
            gain = 0.78f,
            pan = 0f
        )
    }

    private fun panOf(wx: Float, wz: Float): Float {
        val dx = wx - listenerX
        val dz = wz - listenerZ
        val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.8f)
        return ((dx * listenerRightX + dz * listenerRightZ) / dist).coerceIn(-0.92f, 0.92f)
    }

    private fun attenOf(wx: Float, wy: Float, wz: Float): Float {
        val dx = wx - listenerX
        val dy = wy - listenerY
        val dz = wz - listenerZ
        val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.8f)
        return (4.0f / (4.0f + dist * 0.52f)).coerceIn(0.08f, 1f)
    }

    private fun spawnVoice(kind: VoiceKind, duration: Float, freq: Float, gain: Float, pan: Float) {
        if (gain < 0.02f) return
        val idx = voiceCursor
        voiceCursor = (voiceCursor + 1) % MAX_VOICES
        val v = voices[idx]
        v.active = false
        v.kind = kind
        v.age = 0f
        v.duration = duration
        v.phase = 0f
        v.phase2 = 0f
        v.phase3 = 0f
        v.baseFreq = freq
        v.gain = gain
        v.pan = pan
        v.lpState = 0f
        v.active = true
    }

    private fun mixLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(CHUNK_FRAMES * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormatBuilderCompat.build(SAMPLE_RATE)
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            running = false
            return
        }

        audioTrack = track
        try {
            track.play()
        } catch (_: Exception) {
            releaseTrack()
            running = false
            return
        }

        val pcm = ShortArray(CHUNK_FRAMES * 2)
        val dt = 1f / SAMPLE_RATE

        while (running) {
            val vol = if (isMuted || paused) 0f else masterVolume
            val localSkullG = skullLoopGain * 0.14f
            val localSquidG = squidLoopGain * 0.18f
            val localCentG = centipedeLoopGain * 0.20f

            for (i in 0 until CHUNK_FRAMES) {
                var left = 0f
                var right = 0f

                if (vol > 0.001f) {
                    // Spatial continuous threat loops
                    if (localSkullG > 0.005f) {
                        skullPhase += TWO_PI * 76f * dt
                        if (skullPhase > TWO_PI) skullPhase -= TWO_PI
                        val s = (sin(skullPhase) * 0.65f + if (skullPhase < PI.toFloat()) 0.35f else -0.35f) * localSkullG
                        val lPan = cos((skullLoopPan + 1f) * 0.785398f)
                        val rPan = sin((skullLoopPan + 1f) * 0.785398f)
                        left += s * lPan
                        right += s * rPan
                    }
                    if (localSquidG > 0.005f) {
                        squidPhase += TWO_PI * 46f * dt
                        if (squidPhase > TWO_PI) squidPhase -= TWO_PI
                        val wobble = 0.7f + 0.3f * sin(squidPhase * 0.5f)
                        val s = sin(squidPhase + sin(squidPhase * 2f) * 0.8f) * localSquidG * wobble
                        val lPan = cos((squidLoopPan + 1f) * 0.785398f)
                        val rPan = sin((squidLoopPan + 1f) * 0.785398f)
                        left += s * lPan
                        right += s * rPan
                    }
                    if (localCentG > 0.005f) {
                        centipedeMod += TWO_PI * 9.5f * dt
                        if (centipedeMod > TWO_PI) centipedeMod -= TWO_PI
                        centipedePhase += TWO_PI * (120f + 35f * sin(centipedeMod)) * dt
                        if (centipedePhase > TWO_PI) centipedePhase -= TWO_PI
                        val s = (if (centipedePhase < PI.toFloat()) 0.5f else -0.5f) *
                            (0.6f + 0.4f * sin(centipedeMod)) * localCentG
                        val lPan = cos((centipedeLoopPan + 1f) * 0.785398f)
                        val rPan = sin((centipedeLoopPan + 1f) * 0.785398f)
                        left += s * lPan
                        right += s * rPan
                    }

                    // Active one-shot voices
                    for (vi in 0 until MAX_VOICES) {
                        val v = voices[vi]
                        if (!v.active) continue
                        val sample = renderVoiceSample(v, dt)
                        val p = (v.pan + 1f) * 0.785398f
                        left += sample * cos(p)
                        right += sample * sin(p)
                        v.age += dt
                        if (v.age >= v.duration) {
                            v.active = false
                        }
                    }

                    // Soft saturation clipper for gritty retro warmth
                    left = softClip(left * vol)
                    right = softClip(right * vol)
                }

                val base = i * 2
                pcm[base] = (left * 32000f).toInt().coerceIn(-32767, 32767).toShort()
                pcm[base + 1] = (right * 32000f).toInt().coerceIn(-32767, 32767).toShort()
            }

            try {
                track.write(pcm, 0, pcm.size)
            } catch (_: Exception) {
                break
            }
        }
        releaseTrack()
    }

    private fun renderVoiceSample(v: Voice, dt: Float): Float {
        val t = (v.age / v.duration).coerceIn(0f, 1f)
        val env = exp(-t * 4.8f)
        return when (v.kind) {
            VoiceKind.SPRAY_SHOT -> {
                val freq = v.baseFreq * (1f - t * 0.62f)
                v.phase += TWO_PI * freq * dt
                val noise = (rng.nextFloat() * 2f - 1f) * 0.38f
                (sin(v.phase) * 0.62f + noise) * env * v.gain
            }
            VoiceKind.SHOTGUN_SHOT -> {
                val freq = v.baseFreq * exp(-t * 3.8f)
                v.phase += TWO_PI * freq * dt
                val rawNoise = rng.nextFloat() * 2f - 1f
                v.lpState += (rawNoise - v.lpState) * (0.45f - t * 0.30f)
                val punch = sin(v.phase) * 0.72f + v.lpState * 0.85f
                punch * exp(-t * 4.2f) * v.gain
            }
            VoiceKind.HOMING_SHOT -> {
                val freq = v.baseFreq * (1f + t * 0.35f)
                v.phase += TWO_PI * freq * dt
                v.phase2 += TWO_PI * (freq * 1.49f) * dt
                (sin(v.phase) * 0.5f + sin(v.phase2) * 0.5f) * env * v.gain
            }
            VoiceKind.GEM_CHIME -> {
                v.phase += TWO_PI * v.baseFreq * dt
                v.phase2 += TWO_PI * (v.baseFreq * 2.0f) * dt
                (sin(v.phase) * 0.7f + sin(v.phase2) * 0.3f) * exp(-t * 5.2f) * v.gain
            }
            VoiceKind.SPAWN_BASS -> {
                val freq = v.baseFreq * (0.72f + 0.55f * (1f - t))
                v.phase += TWO_PI * freq * dt
                val sub = sin(v.phase)
                val growl = if (v.phase % TWO_PI < PI.toFloat()) 0.35f else -0.35f
                (sub * 0.7f + growl * 0.3f) * sin(t * PI.toFloat()) * v.gain
            }
            VoiceKind.ENEMY_HIT -> {
                val freq = v.baseFreq * (1f - t * 0.35f)
                v.phase += TWO_PI * freq * dt
                val grit = (rng.nextFloat() * 2f - 1f) * 0.28f
                (sin(v.phase) * 0.72f + grit) * env * v.gain
            }
            VoiceKind.ENEMY_DEFLECT -> {
                v.phase += TWO_PI * v.baseFreq * dt
                v.phase2 += TWO_PI * (v.baseFreq * 1.71f) * dt
                (sin(v.phase) * 0.55f + sin(v.phase2) * 0.45f) * exp(-t * 6.5f) * v.gain
            }
            VoiceKind.ENEMY_DEATH -> {
                val freq = v.baseFreq * exp(-t * 2.5f)
                v.phase += TWO_PI * freq * dt
                val noise = rng.nextFloat() * 2f - 1f
                v.lpState += (noise - v.lpState) * 0.28f
                (sin(v.phase) * 0.65f + v.lpState * 0.75f) * exp(-t * 3.2f) * v.gain
            }
            VoiceKind.HIT_TICK -> {
                v.phase += TWO_PI * v.baseFreq * dt
                (if ((v.phase % TWO_PI) < PI.toFloat()) 0.55f else -0.55f) * exp(-t * 9f) * v.gain
            }
            VoiceKind.LEVEL_UP_CHORD -> {
                v.phase += TWO_PI * v.baseFreq * dt
                v.phase2 += TWO_PI * (v.baseFreq * 1.25f) * dt
                v.phase3 += TWO_PI * (v.baseFreq * 1.5f) * dt
                val chord = (sin(v.phase) + sin(v.phase2) * 0.85f + sin(v.phase3) * 0.8f) * 0.45f
                chord * exp(-t * 2.4f) * v.gain
            }
            VoiceKind.PLAYER_DEATH -> {
                val freq = v.baseFreq * exp(-t * 2.2f)
                v.phase += TWO_PI * freq * dt
                v.phase2 += TWO_PI * (freq * 1.414f) * dt
                val noise = (rng.nextFloat() * 2f - 1f) * 0.45f
                (sin(v.phase) * 0.55f + sin(v.phase2) * 0.4f + noise) * exp(-t * 2.0f) * v.gain
            }
            VoiceKind.SPIDER_HOP -> {
                val freq = v.baseFreq * (1f + t * 0.9f)
                v.phase += TWO_PI * freq * dt
                sin(v.phase) * exp(-t * 6.5f) * v.gain
            }
            VoiceKind.ARMOR_CRUNCH -> {
                // Deep chitin crack: pitch-dropping sub thud + filtered gritty burst
                val freq = v.baseFreq * exp(-t * 4.5f)
                v.phase += TWO_PI * freq * dt
                val noise = rng.nextFloat() * 2f - 1f
                v.lpState += (noise - v.lpState) * (0.58f - t * 0.35f)
                val crack = if (t < 0.16f) noise * 0.65f else 0f
                (sin(v.phase) * 0.58f + v.lpState * 0.72f + crack) * exp(-t * 5.2f) * v.gain
            }
            VoiceKind.GEM_SHATTER -> {
                // Crystalline glass/gem snap with shimmering inharmonic overtones
                v.phase += TWO_PI * (v.baseFreq * (1f - t * 0.18f)) * dt
                v.phase2 += TWO_PI * (v.baseFreq * 1.618f * (1f + t * 0.12f)) * dt
                v.phase3 += TWO_PI * (v.baseFreq * 2.41f) * dt
                val sparkle = (rng.nextFloat() * 2f - 1f) * (if (t < 0.12f) 0.55f else 0.12f)
                val bell = sin(v.phase) * 0.45f + sin(v.phase2) * 0.32f + sin(v.phase3) * 0.28f
                (bell + sparkle) * exp(-t * 5.8f) * v.gain
            }
            VoiceKind.CENTIPEDE_SPLIT -> {
                // Heavy tearing rip + deep resonance when segment snaps in two
                val freq = v.baseFreq * exp(-t * 2.1f)
                v.phase += TWO_PI * freq * dt
                v.phase2 += TWO_PI * (freq * 2.8f + sin(t * 28f) * 18f) * dt
                val noise = rng.nextFloat() * 2f - 1f
                v.lpState += (noise - v.lpState) * 0.36f
                (sin(v.phase) * 0.68f + sin(v.phase2) * 0.28f + v.lpState * 0.85f) * exp(-t * 2.8f) * v.gain
            }
            VoiceKind.NONE -> 0f
        }
    }

    private fun softClip(x: Float): Float {
        return when {
            x > 1f -> 1f - 1f / (1f + (x - 1f) * 2f) * 0.2f
            x < -1f -> -1f + 1f / (1f + (-x - 1f) * 2f) * 0.2f
            else -> x - (x * x * x) * 0.16f
        }
    }

    private fun releaseTrack() {
        val t = audioTrack
        audioTrack = null
        if (t != null) {
            try {
                t.pause()
                t.flush()
                t.release()
            } catch (_: Exception) {
            }
        }
    }

    private object AudioFormatBuilderCompat {
        fun build(sampleRate: Int): AudioFormat {
            return AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build()
        }
    }
}
