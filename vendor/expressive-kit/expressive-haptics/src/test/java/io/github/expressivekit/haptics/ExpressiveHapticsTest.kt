package io.github.expressivekit.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveHapticsTest {

    @Test
    fun allHapticKindsHaveValidWaveformsAndAmplitudes() {
        HapticFeedbackKind.entries.forEach { kind ->
            val (timings, amplitudes) = AndroidExpressiveHaptics.WAVEFORMS.getValue(kind)
            assertEquals("Timings and amplitudes must match for $kind", timings.size, amplitudes.size)
            assertTrue("Timings must be non-empty for $kind", timings.size >= 2)
            assertTrue("All amplitudes in 0..255 for $kind", amplitudes.all { it in 0..255 })
        }
    }
}
