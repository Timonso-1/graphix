package dev.timonso.graphix.parser

enum class Relation(val symbol: String) {
    EQUAL("="),
    LESS("<"),
    LESS_EQUAL("≤"),
    GREATER(">"),
    GREATER_EQUAL("≥");

    val isInequality: Boolean get() = this != EQUAL

    val isStrict: Boolean get() = this == LESS || this == GREATER

    fun holds(a: Double, b: Double): Boolean = when (this) {
        EQUAL -> a == b
        LESS -> a < b
        LESS_EQUAL -> a <= b
        GREATER -> a > b
        GREATER_EQUAL -> a >= b
    }

    fun flipped(): Relation = when (this) {
        EQUAL -> EQUAL
        LESS -> GREATER
        LESS_EQUAL -> GREATER_EQUAL
        GREATER -> LESS
        GREATER_EQUAL -> LESS_EQUAL
    }

    companion object {
        fun of(type: TokenType): Relation = when (type) {
            TokenType.EQUALS -> EQUAL
            TokenType.LESS -> LESS
            TokenType.LESS_EQUAL -> LESS_EQUAL
            TokenType.GREATER -> GREATER
            TokenType.GREATER_EQUAL -> GREATER_EQUAL
            else -> error("$type ist kein Vergleichszeichen")
        }
    }
}

sealed interface Equation {
    val relation: Relation

    data class OfX(val expr: Expr, override val relation: Relation = Relation.EQUAL) : Equation

    data class OfY(val expr: Expr, override val relation: Relation = Relation.EQUAL) : Equation

    data class Implicit(val left: Expr, val right: Expr, override val relation: Relation = Relation.EQUAL) : Equation {
        fun difference(x: Double, y: Double): Double = left.eval(x, y) - right.eval(x, y)
    }
}

val Equation.kind: String
    get() = when {
        relation.isInequality -> "Ungleichung"
        this is Equation.OfX -> if (expr.containsX()) "Funktion" else "Waagerechte"
        this is Equation.OfY -> if (expr.containsY()) "Kurve" else "Senkrechte"
        else -> "Gleichung"
    }

private val functionPrefix = Regex("""^\s*[a-zA-Z]\s*\(\s*x\s*\)\s*=""")

fun parseEquation(input: String): Equation {
    functionPrefix.find(input)?.let { match ->
        val offset = match.range.last + 1
        val tokens = Lexer(input.substring(offset), offset).tokenize()
        tokens.firstOrNull { it.type.isRelation }?.let {
            throw ParseException("Nur ein Vergleichszeichen erlaubt", it.position)
        }
        val expr = Parser(tokens).parse()
        if (expr.containsY()) throw ParseException("Bei f(x) = … darf kein y vorkommen", offset)
        return Equation.OfX(expr)
    }

    val tokens = Lexer(input).tokenize()
    val relations = tokens.filter { it.type.isRelation }
    if (relations.size > 1) {
        throw ParseException("Nur ein Vergleichszeichen erlaubt", relations[1].position)
    }

    if (relations.isEmpty()) {
        val expr = Parser(tokens).parse()
        if (expr.containsY()) {
            throw ParseException("Hier fehlt ein '=', z. B. x^2 + y^2 = 25", tokens.last().position)
        }
        return Equation.OfX(expr)
    }

    val relationToken = relations.single()
    val index = tokens.indexOf(relationToken)
    val leftTokens = tokens.subList(0, index) + Token(TokenType.EOF, "", relationToken.position)
    val rightTokens = tokens.subList(index + 1, tokens.size)

    if (leftTokens.size == 1) throw ParseException("Links vom '${relationToken.text}' fehlt etwas", relationToken.position)
    if (rightTokens.size == 1) throw ParseException("Rechts vom '${relationToken.text}' fehlt etwas", rightTokens.last().position)

    val left = Parser(leftTokens).parse()
    val right = Parser(rightTokens).parse()
    val relation = Relation.of(relationToken.type)

    return when {
        left == VarY && !right.containsY() -> Equation.OfX(right, relation)
        right == VarY && !left.containsY() -> Equation.OfX(left, relation.flipped())
        left == Var && !right.containsX() -> Equation.OfY(right, relation)
        right == Var && !left.containsX() -> Equation.OfY(left, relation.flipped())
        !left.containsX() && !left.containsY() && !right.containsX() && !right.containsY() ->
            throw ParseException("Die Gleichung enthält weder x noch y", 0)
        else -> Equation.Implicit(left, right, relation)
    }
}
