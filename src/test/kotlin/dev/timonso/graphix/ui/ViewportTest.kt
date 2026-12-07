package dev.timonso.graphix.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class ViewportTest {
    private val vp = Viewport(-10.0, 10.0, -5.0, 5.0)

    @Test
    fun `Umrechnung Welt und Bildschirm`() {
        assertEquals(0f, vp.toScreenX(-10.0, 200f))
        assertEquals(100f, vp.toScreenX(0.0, 200f))
        assertEquals(0f, vp.toScreenY(5.0, 100f))
        assertEquals(100f, vp.toScreenY(-5.0, 100f))
        assertEquals(0.0, vp.toWorldX(100f, 200f), 1e-9)
        assertEquals(0.0, vp.toWorldY(50f, 100f), 1e-9)
    }

    @Test
    fun `Zoom haelt den Ankerpunkt fest`() {
        val zoomed = vp.zoom(0.5, 4.0, 2.0)
        assertEquals(10.0, zoomed.width, 1e-9)
        assertEquals(vp.toScreenX(4.0, 200f), zoomed.toScreenX(4.0, 200f), 1e-3f)
        assertEquals(vp.toScreenY(2.0, 100f), zoomed.toScreenY(2.0, 100f), 1e-3f)
    }

    @Test
    fun `Verschieben`() {
        val moved = vp.panByPixels(20f, 10f, 200f, 100f)
        assertEquals(-12.0, moved.xMin, 1e-9)
        assertEquals(-4.0, moved.yMin, 1e-9)
    }

    @Test
    fun `Gitterabstaende sind schoen`() {
        assertEquals(1.0, Viewport.gridStep(20.0, 1800f))
        assertEquals(2.0, Viewport.gridStep(20.0, 900f))
        assertEquals(0.5, Viewport.gridStep(5.0, 900f))
    }
}
