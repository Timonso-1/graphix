package dev.timonso.graphix.math

import dev.timonso.graphix.parser.eval
import dev.timonso.graphix.parser.parseExpression
import dev.timonso.graphix.parser.toText
import kotlin.test.Test
import kotlin.test.assertEquals

class DerivativeTest {
    private fun derive(input: String) = parseExpression(input).derivative().toText()

    @Test
    fun `einfache Ableitungen werden schoen vereinfacht`() {
        assertEquals("0", derive("5"))
        assertEquals("1", derive("x"))
        assertEquals("2x", derive("x^2"))
        assertEquals("3x^2", derive("x^3"))
        assertEquals("2x + 3", derive("x^2 + 3x"))
        assertEquals("6x - 4", derive("3x^2 - 4x + 7"))
    }

    @Test
    fun `Ableitung stimmt numerisch`() {
        val inputs = listOf(
            "x^4 - 2x^2 + x", "1/x", "(x+1)/(x-2)", "sqrt(x)", "x*sqrt(x)",
            "2^x", "x^x", "sin(x)*x", "cos(2x)", "tan(x)", "ln(x)", "log(x)", "exp(x^2)", "abs(x-1)",
        )
        for (input in inputs) {
            val f = parseExpression(input)
            val df = f.derivative()
            for (x in listOf(0.3, 1.7, 2.9)) {
                val h = 1e-6
                val numeric = (f.eval(x + h) - f.eval(x - h)) / (2 * h)
                val symbolic = df.eval(x)
                assertEquals(numeric, symbolic, 1e-4 * maxOf(1.0, kotlin.math.abs(numeric)), "$input bei x=$x")
            }
        }
    }
}
