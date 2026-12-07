package dev.timonso.graphix.parser

enum class TokenType {
    NUMBER,
    IDENT,
    PLUS,
    MINUS,
    STAR,
    SLASH,
    CARET,
    LPAREN,
    RPAREN,
    EQUALS,
    LESS,
    LESS_EQUAL,
    GREATER,
    GREATER_EQUAL,
    EOF;

    val isRelation: Boolean
        get() = this == EQUALS || this == LESS || this == LESS_EQUAL || this == GREATER || this == GREATER_EQUAL
}

data class Token(
    val type: TokenType,
    val text: String,
    val position: Int,
    val value: Double = 0.0,
)

class ParseException(message: String, val position: Int) : Exception(message)
