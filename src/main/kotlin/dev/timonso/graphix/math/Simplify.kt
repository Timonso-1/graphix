package dev.timonso.graphix.math

import dev.timonso.graphix.parser.BinOp
import dev.timonso.graphix.parser.Call
import dev.timonso.graphix.parser.Const
import dev.timonso.graphix.parser.Expr
import dev.timonso.graphix.parser.Neg
import dev.timonso.graphix.parser.Num
import dev.timonso.graphix.parser.Op
import dev.timonso.graphix.parser.Var
import dev.timonso.graphix.parser.VarY
import kotlin.math.pow

fun Expr.simplify(): Expr {
    var current = this
    repeat(20) {
        val next = current.simplifyOnce()
        if (next == current) return current
        current = next
    }
    return current
}

private fun Expr.simplifyOnce(): Expr = when (this) {
    is Num, Var, VarY, is Const -> this
    is Call -> Call(func, arg.simplifyOnce())
    is Neg -> simplifyNeg(arg.simplifyOnce())
    is BinOp -> simplifyBinOp(op, left.simplifyOnce(), right.simplifyOnce())
}

private fun simplifyNeg(arg: Expr): Expr = when {
    arg is Num -> Num(-arg.value)
    arg is Neg -> arg.arg
    arg is BinOp && arg.op == Op.SUB -> BinOp(Op.SUB, arg.right, arg.left)
    arg is BinOp && arg.op == Op.MUL && arg.left is Num -> BinOp(Op.MUL, Num(-arg.left.value), arg.right)
    else -> Neg(arg)
}

private fun simplifyBinOp(op: Op, l: Expr, r: Expr): Expr {
    if (l is Num && r is Num) {
        val value = when (op) {
            Op.ADD -> l.value + r.value
            Op.SUB -> l.value - r.value
            Op.MUL -> l.value * r.value
            Op.DIV -> l.value / r.value
            Op.POW -> l.value.pow(r.value)
        }
        if (value.isFinite() && (op != Op.DIV || isNiceNumber(value))) return Num(value)
    }

    return when (op) {
        Op.ADD, Op.SUB -> collectTerms(BinOp(op, l, r))

        Op.MUL -> when {
            l.isZero() || r.isZero() -> Num(0.0)
            l.isOne() -> r
            r.isOne() -> l
            l is Num && l.value == -1.0 -> Neg(r)
            r is Num && r.value == -1.0 -> Neg(l)
            r is Num && l !is Num -> BinOp(Op.MUL, r, l)
            l is Num && r is BinOp && r.op == Op.MUL && r.left is Num ->
                BinOp(Op.MUL, Num(l.value * r.left.value), r.right)
            r is BinOp && r.op == Op.DIV -> BinOp(Op.DIV, BinOp(Op.MUL, l, r.left), r.right)
            l is BinOp && l.op == Op.DIV -> BinOp(Op.DIV, BinOp(Op.MUL, l.left, r), l.right)
            l is Neg -> Neg(BinOp(Op.MUL, l.arg, r))
            r is Neg -> Neg(BinOp(Op.MUL, l, r.arg))
            l == r -> BinOp(Op.POW, l, Num(2.0))
            else -> BinOp(op, l, r)
        }

        Op.DIV -> when {
            l.isZero() -> Num(0.0)
            r.isOne() -> l
            l == r -> Num(1.0)
            r is Num && l is BinOp && l.op == Op.MUL && l.left is Num && isNiceNumber(l.left.value / r.value) ->
                BinOp(Op.MUL, Num(l.left.value / r.value), l.right)
            else -> BinOp(op, l, r)
        }

        Op.POW -> when {
            r.isZero() -> Num(1.0)
            r.isOne() -> l
            l.isOne() -> Num(1.0)
            l is BinOp && l.op == Op.POW && l.right is Num && r is Num ->
                BinOp(Op.POW, l.left, Num(l.right.value * r.value))
            else -> BinOp(op, l, r)
        }
    }
}

private fun collectTerms(sum: Expr): Expr {
    val coefficients = linkedMapOf<Expr?, Double>()
    fun add(e: Expr, sign: Double) {
        when {
            e is BinOp && e.op == Op.ADD -> { add(e.left, sign); add(e.right, sign) }
            e is BinOp && e.op == Op.SUB -> { add(e.left, sign); add(e.right, -sign) }
            e is Neg -> add(e.arg, -sign)
            e is Num -> coefficients[null] = (coefficients[null] ?: 0.0) + sign * e.value
            e is BinOp && e.op == Op.MUL && e.left is Num ->
                coefficients[e.right] = (coefficients[e.right] ?: 0.0) + sign * e.left.value
            else -> coefficients[e] = (coefficients[e] ?: 0.0) + sign
        }
    }
    add(sum, 1.0)

    val constant = coefficients.remove(null) ?: 0.0
    val terms = coefficients.filterValues { it != 0.0 }.toList() +
        (if (constant != 0.0) listOf(null to constant) else emptyList())
    if (terms.isEmpty()) return Num(0.0)

    fun term(expr: Expr?, coefficient: Double): Expr = when {
        expr == null -> Num(coefficient)
        coefficient == 1.0 -> expr
        else -> BinOp(Op.MUL, Num(coefficient), expr)
    }

    val (firstExpr, firstCoefficient) = terms.first()
    var result: Expr = if (firstExpr != null && firstCoefficient == -1.0) Neg(firstExpr) else term(firstExpr, firstCoefficient)
    for ((expr, coefficient) in terms.drop(1)) {
        result = if (coefficient < 0) {
            BinOp(Op.SUB, result, term(expr, -coefficient))
        } else {
            BinOp(Op.ADD, result, term(expr, coefficient))
        }
    }
    return result
}

private fun Expr.isZero() = this is Num && value == 0.0
private fun Expr.isOne() = this is Num && value == 1.0

private fun isNiceNumber(v: Double): Boolean {
    val scaled = v * 1000
    return kotlin.math.abs(scaled - Math.rint(scaled)) < 1e-9
}
