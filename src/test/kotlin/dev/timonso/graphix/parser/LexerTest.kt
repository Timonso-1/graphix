package dev.timonso.graphix.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LexerTest {
    private fun types(input: String) = Lexer(input).tokenize().map { it.type }

    @Test
    fun `einfacher Ausdruck mit Klammern`() {
        assertEquals(
            listOf(
                TokenType.NUMBER, TokenType.STAR, TokenType.LPAREN, TokenType.IDENT,
                TokenType.PLUS, TokenType.NUMBER, TokenType.RPAREN, TokenType.EOF,
            ),
            types("3*(x+2)"),
        )
    }

    @Test
    fun `Dezimalzahlen mit Punkt und Komma`() {
        val tokens = Lexer("1.5 + 2,25 + .5").tokenize()
        assertEquals(listOf(1.5, 2.25, 0.5), tokens.filter { it.type == TokenType.NUMBER }.map { it.value })
    }

    @Test
    fun `hochgestellte Zahlen werden zu Potenzen`() {
        assertEquals(listOf(TokenType.IDENT, TokenType.CARET, TokenType.NUMBER, TokenType.EOF), types("x²"))
    }

    @Test
    fun `zusammengeschriebene Namen werden aufgeteilt`() {
        val names = Lexer("xsqrt").tokenize().filter { it.type == TokenType.IDENT }.map { it.text }
        assertEquals(listOf("x", "sqrt"), names)
    }

    @Test
    fun `Positionen stimmen`() {
        val tokens = Lexer("2 + x").tokenize()
        assertEquals(listOf(0, 2, 4, 5), tokens.map { it.position })
    }

    @Test
    fun `unbekanntes Zeichen`() {
        val e = assertFailsWith<ParseException> { Lexer("2 # x").tokenize() }
        assertEquals(2, e.position)
    }
}
