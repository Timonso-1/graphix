package dev.timonso.graphix.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class EquationTest {
    @Test
    fun `ohne Gleichheitszeichen ist es eine Funktion von x`() {
        val eq = assertIs<Equation.OfX>(parseEquation("x^2 - 4"))
        assertEquals(5.0, eq.expr.eval(3.0))
        assertEquals("Funktion", eq.kind)
    }

    @Test
    fun `y = und f(x) =`() {
        assertEquals(5.0, assertIs<Equation.OfX>(parseEquation("y = x + 2")).expr.eval(3.0))
        assertEquals(5.0, assertIs<Equation.OfX>(parseEquation("f(x) = x + 2")).expr.eval(3.0))
        assertEquals(5.0, assertIs<Equation.OfX>(parseEquation("x + 2 = y")).expr.eval(3.0))
        assertEquals("Waagerechte", parseEquation("y = 3").kind)
    }

    @Test
    fun `x = ist eine Funktion von y`() {
        val vertical = assertIs<Equation.OfY>(parseEquation("x = 3"))
        assertEquals(3.0, vertical.expr.eval(0.0, 7.0))
        assertEquals("Senkrechte", vertical.kind)

        val sideways = assertIs<Equation.OfY>(parseEquation("x = y^2"))
        assertEquals(4.0, sideways.expr.eval(0.0, 2.0))
        assertEquals("Kurve", sideways.kind)
    }

    @Test
    fun `Kreis ist eine implizite Gleichung`() {
        val circle = assertIs<Equation.Implicit>(parseEquation("x^2 + y^2 = 25"))
        assertEquals(0.0, circle.difference(3.0, 4.0))
        assertEquals("Gleichung", circle.kind)
    }

    @Test
    fun `Ungleichungen`() {
        val above = assertIs<Equation.OfX>(parseEquation("y > 2x"))
        assertEquals(Relation.GREATER, above.relation)
        assertTrue(above.relation.isStrict)

        assertEquals(Relation.GREATER, parseEquation("2x < y").relation)
        assertEquals(Relation.LESS_EQUAL, parseEquation("y <= x^2").relation)
        assertEquals(Relation.GREATER_EQUAL, parseEquation("x ≥ 2").relation)
        assertIs<Equation.Implicit>(parseEquation("x^2 + y^2 < 9"))
        assertEquals("Ungleichung", parseEquation("y > 1").kind)
    }

    @Test
    fun `Fehler`() {
        assertFailsWith<ParseException> { parseEquation("x^2 + y^2") }
        assertFailsWith<ParseException> { parseEquation("y = x = 2") }
        assertFailsWith<ParseException> { parseEquation("= x") }
        assertFailsWith<ParseException> { parseEquation("y =") }
        assertFailsWith<ParseException> { parseEquation("2 = 3") }
        assertFailsWith<ParseException> { parseEquation("f(x) = y") }
    }
}
