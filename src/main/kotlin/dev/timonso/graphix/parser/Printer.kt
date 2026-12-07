package dev.timonso.graphix.parser

fun Expr.toText(): String = when (this) {
    is Num -> formatLiteral(value)
    Var -> "x"
    VarY -> "y"
    is Const -> constant.id
    is Call -> "${func.id}(${arg.toText()})"
    is Neg -> "-" + wrapIf(arg, (arg is BinOp && arg.op.precedence == 1) || arg is Neg || isNegativeNum(arg))
    is BinOp -> binOpText(this)
}

private fun binOpText(e: BinOp): String {
    val leftNeedsParens = when (e.op) {
        Op.POW -> e.left is BinOp || e.left is Neg || isNegativeNum(e.left)
        else -> e.left is BinOp && e.left.op.precedence < e.op.precedence
    }
    val rightNeedsParens = when {
        e.right is Neg || isNegativeNum(e.right) -> true
        e.right !is BinOp -> false
        e.op == Op.POW -> e.right.op.precedence < Op.POW.precedence
        e.right.op.precedence < e.op.precedence -> true
        e.right.op.precedence == e.op.precedence -> e.op == Op.SUB || e.op == Op.DIV
        else -> false
    }
    val left = wrapIf(e.left, leftNeedsParens)
    val right = wrapIf(e.right, rightNeedsParens)

    if (e.op == Op.MUL && e.left is Num) {
        val r = e.right
        val implicit = when {
            rightNeedsParens -> r is BinOp && r.op.precedence == 1
            else -> r is Var || r is VarY || r is Call || r is Const || (r is BinOp && r.op == Op.POW && r.left !is Num)
        }
        if (implicit) return left + right
    }
    return when (e.op) {
        Op.ADD, Op.SUB -> "$left ${e.op.symbol} $right"
        else -> "$left${e.op.symbol}$right"
    }
}

private fun wrapIf(e: Expr, condition: Boolean) = if (condition) "(${e.toText()})" else e.toText()

private fun isNegativeNum(e: Expr) = e is Num && e.value < 0

private fun formatLiteral(v: Double): String =
    if (v == Math.rint(v) && kotlin.math.abs(v) < 1e15) {
        v.toLong().toString()
    } else {
        java.math.BigDecimal(v).round(java.math.MathContext(12)).stripTrailingZeros().toPlainString()
    }
