package dev.ftch.colors

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class GradientButtonTest {
    @Test
    fun clicksOnlyWhileEnabled() = runComposeUiTest {
        var clicks = 0
        var enabled by mutableStateOf(true)
        setContent { GradientButton("Continue", onClick = { clicks++ }, enabled = enabled) }

        onNodeWithText("Continue").performClick()
        assertEquals(1, clicks)
        enabled = false
        onNodeWithText("Continue").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun isGreyOnlyWhileDisabled() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        setContent { Box(Modifier.testTag("gradient").size(120.dp, 44.dp).gradient(enabled = enabled)) }
        val before = pixels("gradient")

        enabled = false
        val disabled = pixels("gradient")[60, 22]
        assertEquals(disabled.red, disabled.blue, absoluteTolerance = 0.01f)
        enabled = true
        assertContentEquals(before.buffer, pixels("gradient").buffer)
    }

    @Test
    fun theLightLeavesWithThePointer() = runComposeUiTest {
        setContent {
            Box(Modifier.testTag("page").size(200.dp)) {
                Box(Modifier.testTag("gradient").size(120.dp, 44.dp).gradient())
            }
        }
        val before = pixels("gradient")

        onNodeWithTag("gradient").performTouchInput {
            down(center)
            up()
        }
        assertContentEquals(before.buffer, pixels("gradient").buffer)

        onNodeWithTag("page").performMouseInput {
            moveTo(Offset(60f, 20f))
            press()
        }
        onNodeWithTag("page").performMouseInput { moveTo(Offset(60f, 80f)) }
        onNodeWithTag("page").performMouseInput { moveTo(Offset(60f, 90f)) }
        onNodeWithTag("page").performMouseInput { release() }
        assertContentEquals(before.buffer, pixels("gradient").buffer)
    }

    @Test
    fun aListReusesItWithoutTheLastTouch() {
        fun picturesAfterTouching(position: Offset): List<PixelMap> {
            val pictures = mutableListOf<PixelMap>()
            runComposeUiTest {
                mainClock.autoAdvance = false
                val list = LazyListState()
                setContent {
                    LazyColumn(Modifier.testTag("list").size(180.dp), list) {
                        items(30) { Box(Modifier.size(120.dp, 60.dp).gradient()) }
                    }
                }
                onNodeWithTag("list").performTouchInput { click(position) }
                repeat(20) {
                    runOnIdle { list.dispatchRawDelta(45f) }
                    mainClock.advanceTimeByFrame()
                    if (list.firstVisibleItemIndex > 0) pictures += pixels("list")
                }
            }
            return pictures
        }
        val besideAnItem = picturesAfterTouching(Offset(150f, 30f))
        val onAnItem = picturesAfterTouching(Offset(60f, 30f))
        besideAnItem.zip(onAnItem) { expected, actual -> assertContentEquals(expected.buffer, actual.buffer) }
    }

    @Test
    fun onlyTheKeyboardShowsTheFocusRing() = runComposeUiTest {
        setContent {
            Box(Modifier.testTag("page").background(Color.Black).padding(20.dp)) {
                GradientButton("Continue", onClick = {})
            }
        }
        fun hasRing() = onNodeWithTag("page").captureToImage().toPixelMap()[70, 17] != Color.Black

        onNodeWithText("Continue").performMouseInput { click() }
        assertFalse(hasRing())
        onRoot().performKeyInput { pressKey(Key.Tab) }
        assertTrue(hasRing())
    }

    @Test
    fun movesWithoutRecomposition() = runComposeUiTest {
        mainClock.autoAdvance = false
        var compositions = 0
        setContent {
            Box(Modifier.testTag("gradient").size(120.dp, 44.dp).gradient())
            SideEffect { compositions++ }
        }
        val before = pixels("gradient")
        mainClock.advanceTimeBy(1000)
        assertFalse(before.buffer.contentEquals(pixels("gradient").buffer))
        assertEquals(1, compositions)
    }

    @Test
    fun restsWhileItCannotBeSeen() = runComposeUiTest {
        mainClock.autoAdvance = false
        val scroll = ScrollState(0)
        var draws = 0
        setContent {
            Column(Modifier.size(200.dp).verticalScroll(scroll)) {
                Box(Modifier.size(120.dp, 60.dp).gradient().drawBehind { draws++ })
                Spacer(Modifier.height(400.dp))
            }
        }
        fun drawsInASecond(): Int {
            mainClock.advanceTimeBy(100)
            waitForIdle()
            val before = draws
            repeat(60) {
                mainClock.advanceTimeByFrame()
                waitForIdle()
            }
            return draws - before
        }
        assertTrue(drawsInASecond() > 15)
        runOnIdle { scroll.dispatchRawDelta(200f) }
        assertEquals(0, drawsInASecond())
        runOnIdle { scroll.dispatchRawDelta(-200f) }
        assertTrue(drawsInASecond() > 15)
    }

    @Test
    fun standsStillIfTheSystemAsksForLessMotion() {
        val noMotion = object : MotionDurationScale {
            override val scaleFactor = 0f
        }
        runComposeUiTest(effectContext = noMotion) {
            mainClock.autoAdvance = false
            setContent { Box(Modifier.testTag("gradient").size(120.dp, 44.dp).gradient()) }
            val before = pixels("gradient")
            mainClock.advanceTimeBy(1000)
            assertContentEquals(before.buffer, pixels("gradient").buffer)
        }
    }

    @Test
    fun fillsAnyShapeAndSize() {
        val triangle = GenericShape { size, _ ->
            moveTo(size.width / 2, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        for (shape in listOf(RectangleShape, CircleShape, CutCornerShape(12.dp), triangle)) {
            for (size in listOf(0, 1, 60)) runComposeUiTest {
                setContent {
                    Box(Modifier.testTag("page").background(Color.Black).size(80.dp)) {
                        Box(Modifier.size(size.dp).gradient(shape = shape))
                    }
                }
                val page = pixels("page")
                if (size < 60) return@runComposeUiTest
                assertTrue(page[30, 45] != Color.Black, "$shape")
                assertEquals(shape == RectangleShape, page[0, 0] != Color.Black, "$shape")
            }
        }
    }

    private fun ComposeUiTest.pixels(tag: String): PixelMap = onNodeWithTag(tag).captureToImage().toPixelMap()
}
