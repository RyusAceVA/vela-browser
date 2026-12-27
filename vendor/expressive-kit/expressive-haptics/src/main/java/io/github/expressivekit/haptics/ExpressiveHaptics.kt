/*
 * Copyright 2026 Expressive Android Kit Contributors
 * Licensed under the Apache License, Version 2.0
 */
package io.github.expressivekit.haptics

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.util.concurrent.Executors

/**
 * Semantic haptic feedback events synchronized with Material 3 Expressive interactions.
 */
enum class HapticFeedbackKind {
    /** Crisp micro-tick for selections, tab switches, filter toggles, and swipe arming. */
    SELECTION,

    /** Soft impact for secondary actions and subtle state changes. */
    LIGHT,

    /** Balanced tactile confirmation for primary actions and drag pickup. */
    MEDIUM,

    /** Pronounced impact for high-commitment actions. */
    HEAVY,

    /** Double-pulse positive confirmation waveform. */
    SUCCESS,

    /** Alerting dual-pulse caution waveform. */
    WARNING,

    /** Sharp rising-intensity error / rejection waveform. */
    ERROR,
}

/**
 * Contract for triggering non-blocking semantic haptics.
 */
@Stable
interface ExpressiveHaptics {
    fun perform(kind: HapticFeedbackKind)
}

/** No-op implementation used in Compose Previews, unit tests, or when haptics are disabled. */
object NoOpExpressiveHaptics : ExpressiveHaptics {
    override fun perform(kind: HapticFeedbackKind) = Unit
}

/**
 * Android haptic engine backed by [VibratorManager] / [Vibrator].
 *
 * All vibration IPC calls are dispatched onto a dedicated single-thread daemon executor so
 * high-frequency UI interactions never stall the main thread. Rapid selection/light ticks are
 * rate-limited with a 40ms cooldown.
 */
@Stable
class AndroidExpressiveHaptics(
    private val context: Context,
    private val enabled: () -> Boolean = { true },
    private val throttleMs: Long = 40L,
) : ExpressiveHaptics {

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
        }.getOrNull()
    }

    @Volatile
    private var lastTickElapsedMs: Long = 0L

    override fun perform(kind: HapticFeedbackKind) {
        if (!enabled()) return
        val vib = vibrator ?: return
        val now = SystemClock.elapsedRealtime()
        if ((kind == HapticFeedbackKind.SELECTION || kind == HapticFeedbackKind.LIGHT) &&
            now - lastTickElapsedMs < throttleMs
        ) {
            return
        }
        lastTickElapsedMs = now

        val task = Runnable { vibrateInternal(vib, kind) }
        if ("robolectric".equals(Build.FINGERPRINT, ignoreCase = true)) {
            task.run()
        } else {
            hapticExecutor.execute(task)
        }
    }

    @SuppressLint("MissingPermission")
    private fun vibrateInternal(vib: Vibrator, kind: HapticFeedbackKind) {
        runCatching {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val (timings, amplitudes) = WAVEFORMS.getValue(kind)
                val effect = if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(LEGACY_DURATIONS.getValue(kind))
            }
        }
    }

    companion object {
        private val hapticExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "expressive-haptics").apply { isDaemon = true }
        }

        internal val WAVEFORMS: Map<HapticFeedbackKind, Pair<LongArray, IntArray>> = mapOf(
            HapticFeedbackKind.SELECTION to (longArrayOf(0, 24) to intArrayOf(0, 115)),
            HapticFeedbackKind.LIGHT to (longArrayOf(0, 36) to intArrayOf(0, 105)),
            HapticFeedbackKind.MEDIUM to (longArrayOf(0, 42) to intArrayOf(0, 180)),
            HapticFeedbackKind.HEAVY to (longArrayOf(0, 56) to intArrayOf(0, 250)),
            HapticFeedbackKind.SUCCESS to (longArrayOf(0, 30, 60, 22) to intArrayOf(0, 235, 0, 175)),
            HapticFeedbackKind.WARNING to (longArrayOf(0, 28, 42, 28) to intArrayOf(0, 240, 0, 240)),
            HapticFeedbackKind.ERROR to (longArrayOf(0, 24, 44, 48) to intArrayOf(0, 125, 0, 250)),
        )

        internal val LEGACY_DURATIONS: Map<HapticFeedbackKind, Long> = mapOf(
            HapticFeedbackKind.SELECTION to 18L,
            HapticFeedbackKind.LIGHT to 25L,
            HapticFeedbackKind.MEDIUM to 35L,
            HapticFeedbackKind.HEAVY to 50L,
            HapticFeedbackKind.SUCCESS to 45L,
            HapticFeedbackKind.WARNING to 55L,
            HapticFeedbackKind.ERROR to 70L,
        )
    }
}

/** CompositionLocal providing [ExpressiveHaptics] throughout the Compose hierarchy. */
val LocalExpressiveHaptics = staticCompositionLocalOf<ExpressiveHaptics> { NoOpExpressiveHaptics }

/**
 * Installs an [AndroidExpressiveHaptics] instance into [LocalExpressiveHaptics].
 */
@Composable
fun ProvideExpressiveHaptics(
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val engine = remember(context, enabled) {
        if (enabled) AndroidExpressiveHaptics(context) else NoOpExpressiveHaptics
    }
    CompositionLocalProvider(LocalExpressiveHaptics provides engine, content = content)
}
