package dev.timonso.graphix.parser

class Parser(private val tokens: List<Token>) {
    private var pos = 0
    private val current get() = tokens[pos]

    fun parse(): Expr {
        if (current.type == TokenType.EOF) {
            throw ParseException("Bitte eine Funktion eingeben", current.position)
        }
        val expr = expression()
        if (current.type != TokenType.EOF) {
            throw unexpected(current)
        }
        return expr
    }

    private fun expression(): Expr {
        var left = term()
        while (current.type == TokenType.PLUS || current.type == TokenType.MINUS) {
            val op = if (advance().type == TokenType.PLUS) Op.ADD else Op.SUB
            left = BinOp(op, left, term())
        }
        return left
    }

    private fun term(): Expr {
        var left = unary()
        while (true) {
            left = when {
                current.type == TokenType.STAR -> { advance(); BinOp(Op.MUL, left, unary()) }
                current.type == TokenType.SLASH -> { advance(); BinOp(Op.DIV, left, unary()) }
                startsImplicitFactor() -> BinOp(Op.MUL, left, power())
                else -> return left
            }
        }
    }

    private fun unary(): Expr = when (current.type) {
        TokenType.MINUS -> { advance(); Neg(unary()) }
        TokenType.PLUS -> { advance(); unary() }
        else -> power()
    }

    private fun power(): Expr {
        val base = primary()
        if (current.type == TokenType.CARET) {
            advance()
            return BinOp(Op.POW, base, unary())
        }
        return base
    }

    private fun primary(): Expr {
        val token = current
        return when (token.type) {
            TokenType.NUMBER -> { advance(); Num(token.value) }
            TokenType.IDENT -> identifier(token)
            TokenType.LPAREN -> {
                advance()
                val inner = expression()
                expect(TokenType.RPAREN, "Klammer nicht geschlossen")
                inner
            }
            TokenType.EOF -> throw ParseException("Unerwartetes Ende der Eingabe", token.position)
            else -> throw unexpected(token)
        }
    }

    private fun identifier(token: Token): Expr {
        advance()
        val name = token.text
        when (name.lowercase()) {
            "x" -> return Var
            "y" -> return VarY
        }

        Constant.byName(name)?.let { return Const(it) }

        val func = Func.byName(name)
            ?: throw ParseException("Unbekannter Name '$name'", token.position)
        if (current.type != TokenType.LPAREN) {
            throw ParseException("Nach '$name' wird eine Klammer erwartet, z. B. $name(x)", current.position)
        }
        advance()
        val arg = expression()
        expect(TokenType.RPAREN, "Klammer nicht geschlossen")
        return Call(func, arg)
    }

    private fun startsImplicitFactor() =
        current.type == TokenType.IDENT || current.type == TokenType.LPAREN

    private fun advance(): Token = tokens[pos].also { if (it.type != TokenType.EOF) pos++ }

    private fun expect(type: TokenType, message: String) {
        if (current.type != type) throw ParseException(message, current.position)
        advance()
    }

    private fun unexpected(token: Token) = when {
        token.type == TokenType.EOF -> ParseException("Unerwartetes Ende der Eingabe", token.position)
        token.type == TokenType.RPAREN -> ParseException("Klammer ')' ohne öffnende Klammer", token.position)
        token.type.isRelation -> ParseException("Nur ein Vergleichszeichen erlaubt", token.position)
        else -> ParseException("Unerwartetes Zeichen '${token.text}'", token.position)
    }
}

fun parseExpression(input: String): Expr = Parser(Lexer(input).tokenize()).parse()

sealed interface ParseResult {
    data object Empty : ParseResult
    data class Success(val equation: Equation) : ParseResult
    data class Failure(val message: String, val position: Int) : ParseResult
}

fun tryParse(input: String): ParseResult {
    if (input.isBlank()) return ParseResult.Empty
    return try {
        ParseResult.Success(parseEquation(input))
    } catch (e: ParseException) {
        ParseResult.Failure(e.message ?: "Fehler", e.position)
    }
}
