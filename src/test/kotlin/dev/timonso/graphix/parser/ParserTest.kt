package dev.timonso.graphix.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ParserTest {
    private fun value(input: String, x: Double = 0.0) = parseExpression(input).eval(x)

    @Test
    fun `Punkt vor Strich`() {
        assertEquals(BinOp(Op.ADD, Num(2.0), BinOp(Op.MUL, Num(3.0), Num(4.0))), parseExpression("2+3*4"))
        assertEquals(14.0, value("2+3*4"))
    }

    @Test
    fun `Klammern`() {
        assertEquals(20.0, value("(2+3)*4"))
    }

    @Test
    fun `Potenz ist rechtsassoziativ`() {
        assertEquals(512.0, value("2^3^2"))
    }

    @Test
    fun `unaeres Minus bindet schwaecher als Potenz`() {
        assertEquals(-9.0, value("-x^2", 3.0))
        assertEquals(9.0, value("(-x)^2", 3.0))
        assertEquals(0.5, value("2^-1"))
    }

    @Test
    fun `implizite Multiplikation`() {
        assertEquals(7.0, value("2x + 1", 3.0))
        assertEquals(18.0, value("2x^2", 3.0))
        assertEquals(12.0, value("3(x+1)", 3.0))
        assertEquals(6.0, value("x(x-1)", 3.0))
    }

    @Test
    fun `Funktionen und Konstanten`() {
        assertEquals(3.0, value("sqrt(x)", 9.0))
        assertEquals(4.0, value("abs(x)", -4.0))
        assertEquals(Math.PI, value("pi"))
        assertEquals(2 * Math.PI, value("2pi"))
    }

    @Test
    fun `nicht definierte Werte liefern NaN`() {
        assertTrue(value("1/x", 0.0).isNaN())
        assertTrue(value("sqrt(x)", -1.0).isNaN())
    }

    @Test
    fun `Fehler Klammer nicht geschlossen`() {
        val e = assertFailsWith<ParseException> { parseExpression("2*(x+1") }
        assertEquals("Klammer nicht geschlossen", e.message)
        assertEquals(6, e.position)
    }

    @Test
    fun `Fehler unbekannter Name`() {
        val e = assertFailsWith<ParseException> { parseExpression("2 + foo") }
        assertEquals(4, e.position)
    }

    @Test
    fun `Fehler Funktion ohne Klammer`() {
        assertFailsWith<ParseException> { parseExpression("sqrt x") }
    }

    @Test
    fun `Fehler ueberzaehlige Klammer`() {
        assertFailsWith<ParseException> { parseExpression("x+1)") }
    }

    @Test
    fun `Fehler unvollstaendig`() {
        assertFailsWith<ParseException> { parseExpression("2 *") }
    }

    @Test
    fun `tryParse wirft nie`() {
        assertIs<ParseResult.Empty>(tryParse("   "))
        assertIs<ParseResult.Success>(tryParse("x^2"))
        assertIs<ParseResult.Failure>(tryParse("x^"))
        assertIs<ParseResult.Success>(tryParse("y = x^2"))
    }
}
