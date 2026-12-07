package dev.timonso.graphix.math

import dev.timonso.graphix.parser.BinOp
import dev.timonso.graphix.parser.Call
import dev.timonso.graphix.parser.Const
import dev.timonso.graphix.parser.Expr
import dev.timonso.graphix.parser.Func
import dev.timonso.graphix.parser.Neg
import dev.timonso.graphix.parser.Num
import dev.timonso.graphix.parser.Op
import dev.timonso.graphix.parser.Var
import dev.timonso.graphix.parser.VarY
import dev.timonso.graphix.parser.containsX

fun Expr.derivative(): Expr = rawDerivative().simplify()

private fun Expr.rawDerivative(): Expr = when (this) {
    is Num, is Const, VarY -> Num(0.0)
    Var -> Num(1.0)
    is Neg -> Neg(arg.rawDerivative())
    is BinOp -> binOpDerivative(this)
    is Call -> callDerivative(this)
}

private fun binOpDerivative(e: BinOp): Expr {
    val u = e.left
    val v = e.right
    val du = u.rawDerivative()
    val dv = v.rawDerivative()
    return when (e.op) {
        Op.ADD -> BinOp(Op.ADD, du, dv)
        Op.SUB -> BinOp(Op.SUB, du, dv)
        Op.MUL -> BinOp(Op.ADD, BinOp(Op.MUL, du, v), BinOp(Op.MUL, u, dv))
        Op.DIV -> BinOp(
            Op.DIV,
            BinOp(Op.SUB, BinOp(Op.MUL, du, v), BinOp(Op.MUL, u, dv)),
            BinOp(Op.POW, v, Num(2.0)),
        )
        Op.POW -> powDerivative(u, v, du, dv)
    }
}

private fun powDerivative(u: Expr, v: Expr, du: Expr, dv: Expr): Expr = when {
    !v.containsX() -> BinOp(
        Op.MUL,
        BinOp(Op.MUL, v, BinOp(Op.POW, u, BinOp(Op.SUB, v, Num(1.0)))),
        du,
    )
    !u.containsX() -> BinOp(
        Op.MUL,
        BinOp(Op.MUL, BinOp(Op.POW, u, v), Call(Func.LN, u)),
        dv,
    )
    else -> BinOp(
        Op.MUL,
        BinOp(Op.POW, u, v),
        BinOp(
            Op.ADD,
            BinOp(Op.MUL, dv, Call(Func.LN, u)),
            BinOp(Op.DIV, BinOp(Op.MUL, v, du), u),
        ),
    )
}

private fun callDerivative(e: Call): Expr {
    val u = e.arg
    val du = u.rawDerivative()
    val outer: Expr = when (e.func) {
        Func.SQRT -> BinOp(Op.DIV, Num(1.0), BinOp(Op.MUL, Num(2.0), Call(Func.SQRT, u)))
        Func.ABS -> BinOp(Op.DIV, u, Call(Func.ABS, u))
        Func.SIN -> Call(Func.COS, u)
        Func.COS -> Neg(Call(Func.SIN, u))
        Func.TAN -> BinOp(Op.DIV, Num(1.0), BinOp(Op.POW, Call(Func.COS, u), Num(2.0)))
        Func.LN -> BinOp(Op.DIV, Num(1.0), u)
        Func.LOG -> BinOp(Op.DIV, Num(1.0), BinOp(Op.MUL, u, Call(Func.LN, Num(10.0))))
        Func.EXP -> Call(Func.EXP, u)
    }
    return BinOp(Op.MUL, outer, du)
}
