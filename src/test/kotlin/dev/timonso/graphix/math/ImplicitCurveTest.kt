package dev.timonso.graphix.math

import dev.timonso.graphix.parser.Equation
import dev.timonso.graphix.parser.parseEquation
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertTrue

class ImplicitCurveTest {
    private fun trace(input: String) = (parseEquation(input) as Equation.Implicit).let { eq ->
        ImplicitCurve.trace(eq::difference, -10.0, 10.0, -10.0, 10.0, 200, 200)
    }

    @Test
    fun `Kreis mit Radius 5`() {
        val segments = trace("x^2 + y^2 = 25")
        assertTrue(segments.size > 50)
        for (s in segments) {
            assertTrue(kotlin.math.abs(hypot(s.x1, s.y1) - 5.0) < 0.05, "Punkt liegt nicht auf dem Kreis: $s")
        }
    }

    @Test
    fun `keine Linien an Polstellen`() {
        val segments = trace("x*y = 1")
        assertTrue(segments.isNotEmpty())
        for (s in segments) {
            assertTrue(kotlin.math.abs(s.x1 * s.y1 - 1.0) < 0.1, "Punkt liegt nicht auf der Hyperbel: $s")
        }
        val pole = trace("1/(x^2 + y^2 - 1) = 0")
        assertTrue(pole.isEmpty(), "Polstelle wurde als Kurve erkannt")
    }

    @Test
    fun `leere Kurve`() {
        assertTrue(trace("x^2 + y^2 = -1").isEmpty())
    }
}
