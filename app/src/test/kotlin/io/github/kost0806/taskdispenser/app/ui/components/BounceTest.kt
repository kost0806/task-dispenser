package io.github.kost0806.taskdispenser.app.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BounceTest {
    private val frames = 0 until Bounce.FRAMES

    @Test
    fun `the last picture leads back into the first so the loop has no jump`() {
        for (i in 0 until 11) for (f in frames) {
            assertEquals(Bounce.frame(i, f), Bounce.frame(i, f + Bounce.FRAMES))
        }
    }

    @Test
    fun `every capsule lands once a loop and rises to its own height`() {
        for (i in 0 until 11) {
            val hops = frames.map { Bounce.frame(i, it).hop }
            assertEquals(0f, hops.min())
            assertEquals(Bounce.amplitude(i), hops.max(), 1e-6f)
            assertTrue(Bounce.amplitude(i) in 0.45f..0.95f)
        }
    }

    @Test
    fun `capsules start at different pictures so they do not jump together`() {
        assertEquals(Bounce.FRAMES, (0 until Bounce.FRAMES).map { Bounce.start(it) }.toSet().size)
    }

    @Test
    fun `the app's smooth motion passes through every widget picture`() {
        for (i in 0 until 11) for (f in frames) {
            assertEquals(Bounce.frame(i, f), Bounce.at(i, f.toFloat() / Bounce.FRAMES))
            // 두 바퀴째도 같은 자리
            assertEquals(Bounce.frame(i, f), Bounce.at(i, 2f + f.toFloat() / Bounce.FRAMES))
        }
    }

    @Test
    fun `the one-row cluster stays inside its 16dp headroom`() {
        // 후보 캡슐은 지름 22, 위로 튈 자리는 최대 16
        for (i in 0 until 3) for (f in frames) {
            val pose = Bounce.frame(i + Bounce.CLUSTER_OFFSET, f, Bounce.CLUSTER_SCALE)
            assertTrue(pose.hop * 22f <= 16f, "캡슐 $i 그림 $f: ${pose.hop * 22f}dp")
        }
    }
}
