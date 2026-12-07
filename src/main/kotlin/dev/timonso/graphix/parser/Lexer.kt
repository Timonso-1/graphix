package dev.timonso.graphix.parser

class Lexer(private val input: String, private val offset: Int = 0) {
    private var pos = 0
    private val tokens = mutableListOf<Token>()

    fun tokenize(): List<Token> {
        while (pos < input.length) {
            val c = input[pos]
            when {
                c.isWhitespace() -> pos++
                c.isDigit() || (isDecimalSeparator(c) && peekIsDigit(1)) -> readNumber()
                c.isLetter() -> readIdentifier()
                c == '+' -> single(TokenType.PLUS)
                c == '-' || c == '−' -> single(TokenType.MINUS)
                c == '*' || c == '·' || c == '×' -> single(TokenType.STAR)
                c == '/' || c == ':' || c == '÷' -> single(TokenType.SLASH)
                c == '^' -> single(TokenType.CARET)
                c == '(' -> single(TokenType.LPAREN)
                c == ')' -> single(TokenType.RPAREN)
                c == '²' || c == '³' -> readSuperscript(c)
                c == '=' -> single(TokenType.EQUALS)
                c == '≤' -> single(TokenType.LESS_EQUAL)
                c == '≥' -> single(TokenType.GREATER_EQUAL)
                c == '<' -> comparison(TokenType.LESS, TokenType.LESS_EQUAL)
                c == '>' -> comparison(TokenType.GREATER, TokenType.GREATER_EQUAL)
                else -> throw ParseException("Unbekanntes Zeichen '$c'", offset + pos)
            }
        }
        tokens += Token(TokenType.EOF, "", offset + input.length)
        return tokens
    }

    private fun single(type: TokenType) {
        tokens += Token(type, input[pos].toString(), offset + pos)
        pos++
    }

    private fun comparison(plain: TokenType, withEquals: TokenType) {
        if (pos + 1 < input.length && input[pos + 1] == '=') {
            tokens += Token(withEquals, input.substring(pos, pos + 2), offset + pos)
            pos += 2
        } else {
            single(plain)
        }
    }

    private fun readNumber() {
        val start = pos
        while (pos < input.length && input[pos].isDigit()) pos++
        if (pos < input.length && isDecimalSeparator(input[pos]) && peekIsDigit(1)) {
            pos++
            while (pos < input.length && input[pos].isDigit()) pos++
        }
        val text = input.substring(start, pos)
        val value = text.replace(',', '.').toDouble()
        tokens += Token(TokenType.NUMBER, text, offset + start, value)
    }

    private fun readIdentifier() {
        val start = pos
        while (pos < input.length && input[pos].isLetter()) pos++
        val word = input.substring(start, pos)

        val parts = splitIntoKnownNames(word)
        if (parts == null) {
            tokens += Token(TokenType.IDENT, word, offset + start)
            return
        }
        var partStart = start
        for (part in parts) {
            tokens += Token(TokenType.IDENT, part, offset + partStart)
            partStart += part.length
        }
    }

    private fun splitIntoKnownNames(word: String): List<String>? {
        val parts = mutableListOf<String>()
        var i = 0
        while (i < word.length) {
            val match = knownNames.firstOrNull { word.startsWith(it, i, ignoreCase = true) } ?: return null
            parts += word.substring(i, i + match.length)
            i += match.length
        }
        return parts
    }

    private companion object {
        val knownNames: List<String> =
            (Func.entries.map { it.id } + Constant.entries.map { it.id } + listOf("π", "x", "y"))
                .sortedByDescending { it.length }
    }

    private fun readSuperscript(c: Char) {
        val exponent = if (c == '²') 2.0 else 3.0
        tokens += Token(TokenType.CARET, "^", offset + pos)
        tokens += Token(TokenType.NUMBER, exponent.toInt().toString(), offset + pos, exponent)
        pos++
    }

    private fun isDecimalSeparator(c: Char) = c == '.' || c == ','

    private fun peekIsDigit(ahead: Int): Boolean =
        pos + ahead < input.length && input[pos + ahead].isDigit()
}
