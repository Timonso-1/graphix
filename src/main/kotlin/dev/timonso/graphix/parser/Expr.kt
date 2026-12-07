package dev.timonso.graphix.parser

import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

sealed interface Expr {
    fun eval(x: Double, y: Double): Double
}

fun Expr.eval(x: Double): Double = eval(x, 0.0)

data class Num(val value: Double) : Expr {
    override fun eval(x: Double, y: Double) = value
}

data object Var : Expr {
    override fun eval(x: Double, y: Double) = x
}

data object VarY : Expr {
    override fun eval(x: Double, y: Double) = y
}

data class Const(val constant: Constant) : Expr {
    override fun eval(x: Double, y: Double) = constant.value
}

data class Neg(val arg: Expr) : Expr {
    override fun eval(x: Double, y: Double) = -arg.eval(x, y)
}

data class BinOp(val op: Op, val left: Expr, val right: Expr) : Expr {
    override fun eval(x: Double, y: Double): Double {
        val l = left.eval(x, y)
        val r = right.eval(x, y)
        return when (op) {
            Op.ADD -> l + r
            Op.SUB -> l - r
            Op.MUL -> l * r
            Op.DIV -> if (r == 0.0) Double.NaN else l / r
            Op.POW -> l.pow(r)
        }
    }
}

data class Call(val func: Func, val arg: Expr) : Expr {
    override fun eval(x: Double, y: Double) = func.apply(arg.eval(x, y))
}

enum class Op(val symbol: String, val precedence: Int) {
    ADD("+", 1),
    SUB("-", 1),
    MUL("*", 2),
    DIV("/", 2),
    POW("^", 3),
}

enum class Func(val id: String, val apply: (Double) -> Double) {
    SQRT("sqrt", { sqrt(it) }),
    ABS("abs", { abs(it) }),
    SIN("sin", { sin(it) }),
    COS("cos", { cos(it) }),
    TAN("tan", { tan(it) }),
    LN("ln", { if (it <= 0.0) Double.NaN else ln(it) }),
    LOG("log", { if (it <= 0.0) Double.NaN else log10(it) }),
    EXP("exp", { exp(it) });

    companion object {
        fun byName(name: String): Func? = entries.firstOrNull { it.id == name.lowercase() }
    }
}

enum class Constant(val id: String, val value: Double) {
    PI_CONST("pi", PI),
    E_CONST("e", E);

    companion object {
        fun byName(name: String): Constant? = when (name.lowercase()) {
            "pi", "π" -> PI_CONST
            "e" -> E_CONST
            else -> null
        }
    }
}

fun Expr.containsX(): Boolean = when (this) {
    is Num, is Const, VarY -> false
    Var -> true
    is Neg -> arg.containsX()
    is BinOp -> left.containsX() || right.containsX()
    is Call -> arg.containsX()
}

fun Expr.containsY(): Boolean = when (this) {
    is Num, is Const, Var -> false
    VarY -> true
    is Neg -> arg.containsY()
    is BinOp -> left.containsY() || right.containsY()
    is Call -> arg.containsY()
}
