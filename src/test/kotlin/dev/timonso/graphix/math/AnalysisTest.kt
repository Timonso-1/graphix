package dev.timonso.graphix.math

import dev.timonso.graphix.parser.eval
import dev.timonso.graphix.parser.parseExpression
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnalysisTest {
    private fun roots(input: String, from: Double = -10.0, to: Double = 10.0) =
        parseExpression(input).let { f -> Analysis.roots({ f.eval(it) }, from, to) }

    private fun assertRoots(expected: List<Double>, actual: List<Double>) {
        assertEquals(expected.size, actual.size, "gefunden: $actual")
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 1e-6) }
    }

    @Test
    fun `Nullstellen mit Vorzeichenwechsel`() {
        assertRoots(listOf(-2.0, 2.0), roots("x^2 - 4"))
        assertRoots(listOf(-0.5), roots("2x + 1"))
        assertRoots(listOf(-1.0, 0.0, 1.0), roots("x^3 - x"))
    }

    @Test
    fun `Beruehrstelle ohne Vorzeichenwechsel`() {
        assertRoots(listOf(0.0), roots("x^2"))
        assertRoots(listOf(1.0), roots("(x-1)^2"))
    }

    @Test
    fun `Polstelle ist keine Nullstelle`() {
        assertTrue(roots("1/x").isEmpty())
        assertRoots(listOf(1.0), roots("(x-1)/(x+2)"))
    }

    @Test
    fun `keine Nullstellen`() {
        assertTrue(roots("x^2 + 1").isEmpty())
        assertTrue(roots("0").isEmpty())
    }

    @Test
    fun `Schnittpunkte`() {
        val f = parseExpression("x^2")
        val g = parseExpression("x + 2")
        val points = Analysis.intersections({ f.eval(it) }, { g.eval(it) }, -10.0, 10.0)
        assertEquals(2, points.size)
        assertEquals(-1.0, points[0].first, 1e-6)
        assertEquals(1.0, points[0].second, 1e-6)
        assertEquals(2.0, points[1].first, 1e-6)
        assertEquals(4.0, points[1].second, 1e-6)
    }

    @Test
    fun `gleiche Funktionen haben keine einzelnen Schnittpunkte`() {
        val f = parseExpression("2x")
        assertTrue(Analysis.intersections({ f.eval(it) }, { f.eval(it) }, -10.0, 10.0).isEmpty())
    }

    @Test
    fun `Wertetabelle ohne Rundungsfehler`() {
        assertEquals(listOf(0.0, 0.1, 0.2, 0.3), Analysis.valueTable(0.0, 0.3, 0.1))
        assertEquals(listOf(-1.0, -0.5, 0.0, 0.5, 1.0), Analysis.valueTable(-1.0, 1.0, 0.5))
        assertEquals(5, Analysis.valueTable(0.0, 100.0, 1.0, maxRows = 5).size)
    }

    @Test
    fun `Zahlenformat`() {
        assertEquals("2,5", formatNumber(2.5))
        assertEquals("1", formatNumber(1.0))
        assertEquals("0,3333", formatNumber(1.0 / 3))
        assertEquals("0", formatNumber(-0.0))
        assertEquals("–", formatNumber(Double.NaN))
        assertEquals("(2 | -1,5)", formatPoint(2.0, -1.5))
        assertEquals(1.5, parseNumber("1,5"))
    }
}
