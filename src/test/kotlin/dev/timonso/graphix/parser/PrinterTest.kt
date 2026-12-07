package dev.timonso.graphix.parser

import kotlin.test.Test
import kotlin.test.assertEquals

class PrinterTest {
    private fun roundTrip(input: String) = parseExpression(input).toText()

    @Test
    fun `einfache Ausdruecke`() {
        assertEquals("2x + 1", roundTrip("2*x+1"))
        assertEquals("3x^2 - 4", roundTrip("3*x^2-4"))
        assertEquals("sqrt(x)", roundTrip("sqrt(x)"))
    }

    @Test
    fun `noetige Klammern bleiben erhalten`() {
        assertEquals("(x + 1)*(x - 1)", roundTrip("(x+1)*(x-1)"))
        assertEquals("x - (x + 1)", roundTrip("x-(x+1)"))
        assertEquals("(x + 1)^2", roundTrip("(x+1)^2"))
        assertEquals("-(x + 1)", roundTrip("-(x+1)"))
    }

    @Test
    fun `Ausgabe ist wieder lesbar`() {
        for (input in listOf("2x^3 - x/2 + 1", "(x-2)^2*(x+1)", "1/(x^2+1)", "-x^2 + 2^-x", "sqrt(abs(x))*2")) {
            val first = parseExpression(input)
            val again = parseExpression(first.toText())
            for (x in listOf(-2.5, -1.0, 0.5, 3.0)) {
                assertEquals(first.eval(x), again.eval(x), 1e-12, "$input bei x=$x")
            }
        }
    }
}
