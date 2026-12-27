package io.github.expressivekit.motion

import androidx.compose.animation.core.SnapSpec
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class ExpressiveMotionConfigTest {

    @Test
    fun reducedAndSystemReducedMotionProduceInstantScheme() {
        val reduced = ExpressiveMotionConfig(profile = ExpressiveMotionProfile.REDUCED)
        assertTrue(reduced.isCalm)
        assertTrue(reduced.isInstant)
        assertTrue(reduced.toMotionScheme().defaultSpatialSpec<Float>() is SnapSpec)

        val sysReduced = ExpressiveMotionConfig(
            profile = ExpressiveMotionProfile.EXPRESSIVE,
            systemReducedMotion = true,
        )
        assertTrue(sysReduced.isCalm)
        assertTrue(sysReduced.isInstant)
        assertTrue(sysReduced.toMotionScheme().fastEffectsSpec<Float>() is SnapSpec)
    }

    @Test
    fun liteProfileIsCalmButNotInstant() {
        val lite = ExpressiveMotionConfig(profile = ExpressiveMotionProfile.LITE)
        assertTrue(lite.isCalm)
        assertFalse(lite.isInstant)
    }

    @Test
    fun timeScaledMotionSchemeWrapsDelegateWhenSlowedDown() {
        val slowed = ExpressiveMotionConfig(
            profile = ExpressiveMotionProfile.EXPRESSIVE,
            timeScale = 0.25f,
        )
        assertTrue(slowed.toMotionScheme() is TimeScaledMotionScheme)
    }
}
