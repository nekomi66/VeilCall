package com.nekomi66.veilcall.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.Random
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 100% offline procedural ambient noise synthesizer backed by [AudioTrack]
 * (16 kHz, mono, 16-bit PCM) running on a background daemon thread.
 */
class AmbientNoiseEngine {

    private val running = AtomicBoolean(false)
    private val stateLock = Any()

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var workerThread: Thread? = null

    val isRunning: Boolean
        get() = running.get()

    fun start(
        preset: AmbientSoundPreset,
        volume: Float,
        forCallVoice: Boolean = true
    ) {
        stop()
        if (preset == AmbientSoundPreset.OFF) return

        val clampedVolume = volume.coerceIn(0f, 1f)
        if (clampedVolume <= 0f) return

        synchronized(stateLock) {
            running.set(true)
            val thread = Thread(
                { runPlaybackLoop(preset, clampedVolume, forCallVoice) },
                "VeilCall-AmbientNoise-${preset.key}"
            ).apply {
                isDaemon = true
            }
            workerThread = thread
            thread.start()
        }
    }

    fun stop() {
        val trackToStop: AudioTrack?
        val threadToJoin: Thread?

        synchronized(stateLock) {
            running.set(false)
            trackToStop = activeTrack
            threadToJoin = workerThread
            activeTrack = null
            workerThread = null
        }

        // Unblock any AudioTrack.write call promptly.
        if (trackToStop != null) {
            runCatching {
                if (trackToStop.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    trackToStop.pause()
                }
                trackToStop.flush()
                trackToStop.stop()
            }
        }

        if (threadToJoin != null && threadToJoin !== Thread.currentThread()) {
            runCatching { threadToJoin.interrupt() }
            runCatching { threadToJoin.join(350L) }
        }

        if (trackToStop != null) {
            runCatching { trackToStop.release() }
        }
    }

    private fun runPlaybackLoop(
        preset: AmbientSoundPreset,
        volume: Float,
        forCallVoice: Boolean
    ) {
        val track = createAudioTrack(forCallVoice) ?: run {
            running.set(false)
            return
        }

        synchronized(stateLock) {
            if (!running.get()) {
                runCatching { track.release() }
                return
            }
            activeTrack = track
        }

        val generator = SoundscapeGenerator(preset)
        val buffer = ShortArray(CHUNK_SAMPLES)
        var totalSamplesWritten = 0L

        try {
            val started = runCatching { track.play() }.isSuccess
            if (!started) return

            while (running.get() && !Thread.currentThread().isInterrupted) {
                for (i in 0 until CHUNK_SAMPLES) {
                    val fadeIn = if (totalSamplesWritten < FADE_IN_SAMPLES) {
                        totalSamplesWritten.toFloat() / FADE_IN_SAMPLES.toFloat()
                    } else {
                        1f
                    }
                    totalSamplesWritten++

                    val raw = generator.nextSample() * volume * fadeIn
                    val softLimited = tanh(raw.toDouble()).toFloat()
                    val pcm = (softLimited * PCM_PEAK).toInt().coerceIn(-32767, 32767)
                    buffer[i] = pcm.toShort()
                }

                val writeResult = runCatching {
                    track.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING)
                }
                if (writeResult.isFailure || (writeResult.getOrNull() ?: -1) < 0) {
                    break
                }
            }
        } finally {
            var shouldReleaseHere = false
            synchronized(stateLock) {
                if (activeTrack === track) {
                    activeTrack = null
                    shouldReleaseHere = true
                }
                if (workerThread === Thread.currentThread()) {
                    workerThread = null
                }
            }
            if (shouldReleaseHere) {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.pause()
                    }
                    track.flush()
                    track.stop()
                }
                runCatching { track.release() }
            }
        }
    }

    private fun createAudioTrack(forCallVoice: Boolean): AudioTrack? {
        return runCatching {
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val fallbackBytes = CHUNK_SAMPLES * 2 * 4
            val bufferSizeBytes = if (minBufBytes > 0) {
                maxOf(minBufBytes * 2, CHUNK_SAMPLES * 2 * 2)
            } else {
                fallbackBytes
            }

            val attributes = AudioAttributes.Builder()
                .setUsage(
                    if (forCallVoice) {
                        AudioAttributes.USAGE_VOICE_COMMUNICATION
                    } else {
                        AudioAttributes.USAGE_MEDIA
                    }
                )
                .setContentType(
                    if (forCallVoice) {
                        AudioAttributes.CONTENT_TYPE_SPEECH
                    } else {
                        AudioAttributes.CONTENT_TYPE_MUSIC
                    }
                )
                .build()

            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                null
            } else {
                track
            }
        }.getOrNull()
    }

    private class SoundscapeGenerator(private val preset: AmbientSoundPreset) {
        private val rng = Random()
        private var sampleIndex = 0L

        // Shared filter state
        private var brown = 0f
        private var lp1 = 0f
        private var lp2 = 0f
        private var hpPrevIn = 0f
        private var hpPrevOut = 0f

        // Paul Kellet pink noise filter state
        private var pinkB0 = 0f
        private var pinkB1 = 0f
        private var pinkB2 = 0f
        private var pinkB3 = 0f
        private var pinkB4 = 0f
        private var pinkB5 = 0f
        private var pinkB6 = 0f

        // Office keyboard click state
        private var keyClickEnv = 0f
        private var keyClickLp = 0f
        private var samplesUntilNextKey = rng.nextInt(SAMPLE_RATE * 2) + SAMPLE_RATE / 2
        private var keysRemainingInBurst = 0

        // Traffic passing-car swell state
        private var carSwellPhase = 0f
        private var carSwellDuration = SAMPLE_RATE * 3
        private var samplesUntilNextCar = SAMPLE_RATE

        // Cafe murmur modulation state
        private var murmurLp = 0f
        private var murmurEnv1 = 0.5f
        private var murmurEnv2 = 0.5f
        private var murmurTarget1 = 0.5f
        private var murmurTarget2 = 0.5f
        private var murmurCounter1 = 0
        private var murmurCounter2 = 0

        // Rain droplet plink state
        private var dropEnv = 0f
        private var dropPhase = 0.0
        private var dropFreq = 1200.0
        private var samplesUntilNextDrop = SAMPLE_RATE / 3

        // Weak-signal interference state
        private var samplesUntilBurst = randomRange(19200, 40000) // ~1.2s - 2.5s
        private var burstSamplesLeft = 0
        private var burstTotalSamples = 1
        private var burstGatePhase = 0.0
        private var burstGateHz = 24.0
        private var weakHpIn = 0f
        private var weakHpOut = 0f

        fun nextSample(): Float {
            val s = when (preset) {
                AmbientSoundPreset.OFF -> 0f
                AmbientSoundPreset.OFFICE -> nextOfficeSample()
                AmbientSoundPreset.TRAFFIC -> nextTrafficSample()
                AmbientSoundPreset.CAFE -> nextCafeSample()
                AmbientSoundPreset.RAIN -> nextRainSample()
                AmbientSoundPreset.WEAK_SIGNAL -> nextWeakSignalSample()
            }
            sampleIndex++
            return s
        }

        private fun nextWhite(): Float = rng.nextFloat() * 2f - 1f

        private fun nextPink(): Float {
            val white = nextWhite()
            pinkB0 = 0.99886f * pinkB0 + white * 0.0555179f
            pinkB1 = 0.99332f * pinkB1 + white * 0.0750759f
            pinkB2 = 0.96900f * pinkB2 + white * 0.1538520f
            pinkB3 = 0.86650f * pinkB3 + white * 0.3104856f
            pinkB4 = 0.55000f * pinkB4 + white * 0.5329522f
            pinkB5 = -0.7616f * pinkB5 - white * 0.0168980f
            val pink = (pinkB0 + pinkB1 + pinkB2 + pinkB3 + pinkB4 + pinkB5 + pinkB6 + white * 0.5362f) * 0.11f
            pinkB6 = white * 0.115926f
            return pink
        }

        private fun nextBrown(leak: Float = 0.988f, gain: Float = 0.055f): Float {
            brown = (brown * leak + nextWhite() * gain).coerceIn(-1f, 1f)
            return brown
        }

        private fun nextOfficeSample(): Float {
            // Gentle brown-filtered AC airflow + soft 60Hz/120Hz HVAC room hum
            val b = nextBrown(leak = 0.986f, gain = 0.05f)
            lp1 += 0.08f * (b - lp1)
            val t = sampleIndex.toDouble() / SAMPLE_RATE
            val hum = (sin(2.0 * PI * 60.0 * t) * 0.022 + sin(2.0 * PI * 120.0 * t) * 0.010).toFloat()

            // Sparse soft keyboard taps
            samplesUntilNextKey--
            if (samplesUntilNextKey <= 0) {
                keyClickEnv = 0.16f + rng.nextFloat() * 0.14f
                if (keysRemainingInBurst > 0) {
                    keysRemainingInBurst--
                    samplesUntilNextKey = randomRange(1500, 3800) // ~95-240ms between keys
                } else {
                    keysRemainingInBurst = rng.nextInt(5) // 0..4 more keys in next burst
                    samplesUntilNextKey = randomRange(16000, 56000) // ~1.0-3.5s pause
                }
            }

            var click = 0f
            if (keyClickEnv > 0.0005f) {
                val tapNoise = nextWhite()
                keyClickLp += 0.32f * (tapNoise - keyClickLp)
                click = keyClickLp * keyClickEnv
                keyClickEnv *= 0.972f
            }

            return lp1 * 0.58f + hum + click
        }

        private fun nextTrafficSample(): Float {
            // Deep brown road rumble
            val b = nextBrown(leak = 0.993f, gain = 0.048f)
            lp1 += 0.055f * (b - lp1)

            // Slow background flow + passing car swell envelope
            val t = sampleIndex.toDouble() / SAMPLE_RATE
            val baseFlow = 0.65f + 0.20f * sin(2.0 * PI * 0.085 * t).toFloat() +
                0.10f * sin(2.0 * PI * 0.14 * t + 1.1).toFloat()

            var carBoost = 0f
            if (samplesUntilNextCar > 0) {
                samplesUntilNextCar--
            } else {
                carSwellPhase += 1f / carSwellDuration.toFloat()
                if (carSwellPhase >= 1f) {
                    carSwellPhase = 0f
                    carSwellDuration = randomRange(SAMPLE_RATE * 2, SAMPLE_RATE * 5)
                    samplesUntilNextCar = randomRange(SAMPLE_RATE, SAMPLE_RATE * 4)
                } else {
                    // Smooth raised-sine swell
                    val env = sin(PI * carSwellPhase.toDouble()).toFloat()
                    carBoost = env * env * 0.45f
                }
            }

            // Gentle outdoor wind hiss
            val wind = nextPink()
            lp2 += 0.09f * (wind - lp2)
            val windMod = 0.14f + 0.08f * sin(2.0 * PI * 0.19 * t).toFloat()

            return lp1 * (baseFlow + carBoost) * 0.72f + lp2 * windMod
        }

        private fun nextCafeSample(): Float {
            // Warm band-limited pink ambience
            val pink = nextPink()
            // 1-pole high-pass (~140 Hz) to remove muddiness
            val hp = 0.945f * (hpPrevOut + pink - hpPrevIn)
            hpPrevIn = pink
            hpPrevOut = hp
            // 1-pole low-pass (~2.4 kHz) for cozy warmth
            lp1 += 0.45f * (hp - lp1)

            // Gentle unintelligible indoor murmur modulation
            if (--murmurCounter1 <= 0) {
                murmurTarget1 = 0.35f + rng.nextFloat() * 0.65f
                murmurCounter1 = randomRange(1800, 7500)
            }
            if (--murmurCounter2 <= 0) {
                murmurTarget2 = 0.30f + rng.nextFloat() * 0.70f
                murmurCounter2 = randomRange(2400, 9500)
            }
            murmurEnv1 += 0.0018f * (murmurTarget1 - murmurEnv1)
            murmurEnv2 += 0.0013f * (murmurTarget2 - murmurEnv2)

            murmurLp += 0.18f * (hp - murmurLp)
            val murmur = murmurLp * (murmurEnv1 * 0.55f + murmurEnv2 * 0.45f) * 0.42f

            return lp1 * 0.48f + murmur
        }

        private fun nextRainSample(): Float {
            // Smooth rain bed: pink body + low-passed white hiss
            val pink = nextPink()
            val white = nextWhite()
            lp1 += 0.38f * (white - lp1) // ~2.8 kHz soft rain hiss
            val t = sampleIndex.toDouble() / SAMPLE_RATE
            val rainMod = 0.92f + 0.08f * sin(2.0 * PI * 0.11 * t).toFloat()
            val bed = (pink * 0.46f + lp1 * 0.22f) * rainMod

            // Occasional soft water droplet plink
            samplesUntilNextDrop--
            if (samplesUntilNextDrop <= 0) {
                dropEnv = 0.055f + rng.nextFloat() * 0.055f
                dropFreq = 950.0 + rng.nextDouble() * 1150.0
                dropPhase = 0.0
                samplesUntilNextDrop = randomRange(2800, 9600) // ~0.18-0.60s
            }

            var drop = 0f
            if (dropEnv > 0.0004f) {
                dropPhase += 2.0 * PI * dropFreq / SAMPLE_RATE
                dropFreq *= 1.00035 // subtle upward droplet chirp
                drop = sin(dropPhase).toFloat() * dropEnv
                dropEnv *= 0.992f
            }

            return bed + drop
        }

        private fun nextWeakSignalSample(): Float {
            // Subtle quiet analog line noise floor
            val floor = nextPink() * 0.10f

            // Schedule intermittent static bursts every ~1.2 - 2.5s
            if (burstSamplesLeft <= 0) {
                samplesUntilBurst--
                if (samplesUntilBurst <= 0) {
                    burstTotalSamples = randomRange(2800, 8800) // ~175-550ms
                    burstSamplesLeft = burstTotalSamples
                    burstGateHz = 18.0 + rng.nextDouble() * 18.0
                    burstGatePhase = 0.0
                    samplesUntilBurst = randomRange(19200, 40000) // ~1.2-2.5s
                }
                return floor
            }

            val elapsed = burstTotalSamples - burstSamplesLeft
            burstSamplesLeft--

            // Smooth fade in/out at burst edges to avoid harsh pop
            val edgeSamples = 320f
            val env = when {
                elapsed < edgeSamples -> elapsed / edgeSamples
                burstSamplesLeft < edgeSamples -> burstSamplesLeft / edgeSamples
                else -> 1f
            }

            // Rapid choppy static gate
            burstGatePhase += 2.0 * PI * burstGateHz / SAMPLE_RATE
            val gate = if (sin(burstGatePhase) > -0.25) 1f else 0.18f

            // Band-limited static crackle (high-pass then low-pass)
            val w = nextWhite()
            val hp = 0.80f * (weakHpOut + w - weakHpIn)
            weakHpIn = w
            weakHpOut = hp
            lp1 += 0.48f * (hp - lp1)

            // Faint soft cellular interference hum (~217 Hz)
            val t = sampleIndex.toDouble() / SAMPLE_RATE
            val rfHum = sin(2.0 * PI * 217.0 * t).toFloat() * 0.06f

            val crackleSpike = if (rng.nextFloat() < 0.045f) nextWhite() * 0.30f else 0f
            val burst = (lp1 * 0.42f + rfHum + crackleSpike) * env * gate

            return floor + burst
        }

        private fun randomRange(minInclusive: Int, maxExclusive: Int): Int {
            if (maxExclusive <= minInclusive) return minInclusive
            return minInclusive + rng.nextInt(maxExclusive - minInclusive)
        }
    }

    companion object {
        private const val SAMPLE_RATE = 16000
        private const val CHUNK_SAMPLES = 800 // 50ms per chunk at 16 kHz
        private const val FADE_IN_SAMPLES = 2400 // 150ms fade-in
        private const val PCM_PEAK = 28000f
    }
}
