package dev.ftch.colors

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GradientButtonTest {
    /** What lies behind the label has to leave it readable, whatever the pointer does. */
    @Test
    fun labelStaysReadableInEveryState() {
        for ((name, palette) in allPalettes) {
            val text = luminance(palette.contentColor)
            buttonWith(palette, Color.Black) { Spacer(Modifier.size(64.dp, 20.dp)) }.use { scene ->
                fun check(state: String, picture: Picture) {
                    val least = picture.behindLabel().minOf { contrast(luminance(it), text) }
                    assertTrue(least >= 4.5f, "$name, $state: $least")
                }
                check("rest", scene.run(1f))
                scene.send(PointerEventType.Move, 75f, 38f)
                check("arriving", scene.run(0.1f))
                scene.send(PointerEventType.Move, 95f, 40f)
                check("moving", scene.run(0.1f))
                check("hover", scene.run(0.6f))
                scene.send(PointerEventType.Press, 95f, 40f)
                repeat(6) { check("pressed", scene.run(0.05f)) }
                scene.send(PointerEventType.Release, 95f, 40f)
                repeat(6) { check("released", scene.run(0.05f)) }
            }
        }
    }

    /** Label and surface both fade into the page, so the page counts. */
    @Test
    fun labelOfADisabledButtonStaysReadable() {
        for (page in listOf(Color.Black, Color.White)) for ((name, palette) in allPalettes) {
            val surface = buttonWith(palette, page, enabled = false) { Spacer(Modifier.size(64.dp, 20.dp)) }
                .use { it.run(1f).behindLabel() }
            val text = buttonWith(palette, page, enabled = false) {
                Box(Modifier.size(64.dp, 20.dp).background(contentColor))
            }.use { it.run(1f).at(100f, 42f) }
            val least = surface.minOf { contrast(luminance(it), luminance(text)) }
            assertTrue(least >= 4.5f, "$name on $page: $least")
        }
    }

    private fun buttonWith(
        palette: Palette,
        page: Color,
        enabled: Boolean = true,
        content: @Composable GradientButtonScope.() -> Unit,
    ) = Scene(200, 84) {
        Box(Modifier.fillMaxSize().background(page).padding(20.dp)) {
            GradientButton({}, Modifier.size(160.dp, 44.dp), enabled, palette, content = content)
        }
    }

    /** One pixel less on each side, where a pressed button has already ended. */
    private fun Picture.behindLabel() = area(69f, 33f, 131f, 51f)

    @Test
    fun movesWithoutComposingAgain() {
        var compositions = 0
        Scene(200, 84) {
            GradientButton({}) {
                compositions++
                Text("Continue")
            }
        }.use { scene ->
            val before = scene.run(0.5f)
            val composed = compositions
            scene.send(PointerEventType.Move, 20f, 20f)
            val after = scene.run(1f)
            assertFalse(after.sameAs(before), "It doesn't move")
            assertEquals(composed, compositions)
        }
    }

    @Test
    fun restsWhileItCannotBeSeen() {
        val scroll = ScrollState(0)
        var draws = 0
        Scene(200, 100) {
            Column(Modifier.verticalScroll(scroll)) {
                Box(Modifier.drawBehind { draws++ }.size(120.dp, 60.dp).gradient())
                Spacer(Modifier.height(400.dp))
            }
        }.use { scene ->
            scene.run(0.5f)
            val seen = scene.drawsWithin(1f) { draws }
            assertTrue(seen in 15..45, "It draws $seen times a second at rest")
            scroll.scrollBy(300)
            scene.run(0.5f)
            assertEquals(0, scene.drawsWithin(1f) { draws }, "It goes on out of sight")
            scroll.scrollBy(-300)
            scene.run(0.5f)
            assertTrue(scene.drawsWithin(1f) { draws } > 15, "It doesn't wake up")
        }
    }

    private fun ScrollState.scrollBy(pixels: Int) = runBlocking {
        Snapshot.withMutableSnapshot { dispatchRawDelta(pixels.toFloat()) }
    }

    private fun Scene.drawsWithin(seconds: Float, draws: () -> Int): Int {
        val before = draws()
        run(seconds)
        return draws() - before
    }

    @Test
    fun standsStillIfTheSystemAsksForLessMotion() {
        val lessMotion = object : MotionDurationScale {
            override val scaleFactor = 0f
        }
        var palette by mutableStateOf(Palette.Lagoon)
        Scene(200, 84, lessMotion) {
            GradientButton({}, palette = palette) { Text("Continue") }
        }.use { scene ->
            val before = scene.run(0.5f)
            assertTrue(before.sameAs(scene.run(1f)), "It moves")
            assertFalse(scene.isBusy, "It asks for frames")
            // Every answer stays, without a way to it.
            scene.send(PointerEventType.Move, 20f, 20f)
            val hovered = scene.run(0.05f)
            assertFalse(before.sameAs(hovered), "It ignores the pointer")
            assertTrue(hovered.sameAs(scene.run(0.5f)), "It moves under the pointer")
            palette = Palette.Ember
            val warm = scene.run(0.1f)
            assertTrue(warm.at(4f, 22f).red > warm.at(4f, 22f).blue, "It keeps the old palette")
            assertTrue(warm.sameAs(scene.run(0.5f)), "It fades to the new palette")
        }
    }

    @Test
    fun answersClicksAndKeysOnlyWhileEnabled() {
        var clicks = 0
        var enabled by mutableStateOf(true)
        Scene(200, 84) {
            GradientButton({ clicks++ }, enabled = enabled) { Text("Continue") }
        }.use { scene ->
            fun click() {
                scene.send(PointerEventType.Press, 30f, 20f)
                scene.run(0.1f)
                scene.send(PointerEventType.Release, 30f, 20f)
                scene.run(0.1f)
            }
            scene.run(0.1f)
            click()
            assertEquals(1, clicks)
            scene.key(Key.Enter)
            scene.run(0.1f)
            assertEquals(2, clicks)
            enabled = false
            scene.run(2f)
            click()
            assertEquals(2, clicks)
            assertFalse(scene.isBusy, "A disabled button asks for frames")
        }
    }

    @Test
    fun onlyTheKeyboardShowsTheRing() {
        Scene(200, 84) {
            Column(Modifier.fillMaxSize().background(Color.Black).padding(20.dp)) {
                GradientButton({}, Modifier.size(100.dp, 44.dp)) { Text("One") }
            }
        }.use { scene ->
            // Above the button, where only the ring is drawn.
            fun ring() = luminance(scene.run(0.8f).at(70f, 17f)) > 0.1f
            assertFalse(ring())
            scene.send(PointerEventType.Press, 40f, 40f)
            scene.send(PointerEventType.Release, 40f, 40f)
            assertFalse(ring(), "A click leaves a ring")
            scene.key(Key.Tab)
            assertTrue(ring(), "The keyboard shows no ring")
        }
    }

    @Test
    fun fillsAnyShapeAndSize() {
        val drop = GenericShape { size, _ ->
            moveTo(size.width / 2, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        for (shape in listOf(RectangleShape, CircleShape, CutCornerShape(12.dp), drop)) {
            for (size in listOf(0, 1, 7, 60)) {
                Scene(80, 80) { Box(Modifier.size(size.dp).gradient(shape = shape)) }.use { scene ->
                    scene.run(0.1f)
                    scene.send(PointerEventType.Move, size / 2f, size / 2f)
                    val picture = scene.run(0.3f)
                    if (size < 60) return@use
                    assertTrue(picture.at(30f, 45f).alpha > 0.9f, "$shape")
                    if (shape !== RectangleShape) assertEquals(0f, picture.at(0.2f, 0.2f).alpha, "$shape")
                }
            }
        }
    }
}
