package io.github.expressivekit.tokens

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveTokensTest {

    @Test
    fun windowWidthClassBreakpointsMatchMaterial3Spec() {
        assertEquals(WindowWidthClass.COMPACT, windowWidthClassFor(360.dp))
        assertEquals(WindowWidthClass.COMPACT, windowWidthClassFor(599.dp))
        assertFalse(windowWidthClassFor(599.dp).isWide)

        assertEquals(WindowWidthClass.MEDIUM, windowWidthClassFor(600.dp))
        assertEquals(WindowWidthClass.MEDIUM, windowWidthClassFor(839.dp))
        assertTrue(windowWidthClassFor(600.dp).isWide)

        assertEquals(WindowWidthClass.EXPANDED, windowWidthClassFor(840.dp))
        assertEquals(WindowWidthClass.EXPANDED, windowWidthClassFor(1280.dp))
        assertTrue(windowWidthClassFor(1280.dp).isWide)
    }

    @Test
    fun segmentedVerticalShapesHandleSingleAndMultiItemGroups() {
        val single = ExpressiveShapes.segmentedVertical(0, 1)
        assertEquals(single.topStart, single.bottomStart)

        val top = ExpressiveShapes.segmentedVertical(0, 3)
        val mid = ExpressiveShapes.segmentedVertical(1, 3)
        val bottom = ExpressiveShapes.segmentedVertical(2, 3)

        assertEquals(top.bottomStart, mid.topStart)
        assertEquals(mid.bottomStart, bottom.topStart)
        assertEquals(top.topStart, bottom.bottomStart)
    }
}
