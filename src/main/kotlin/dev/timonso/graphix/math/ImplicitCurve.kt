package dev.timonso.graphix.math

import kotlin.math.abs
import kotlin.math.max

data class Segment(val x1: Double, val y1: Double, val x2: Double, val y2: Double)

object ImplicitCurve {
    fun trace(
        f: (Double, Double) -> Double,
        xMin: Double,
        xMax: Double,
        yMin: Double,
        yMax: Double,
        columns: Int,
        rows: Int,
    ): List<Segment> {
        if (columns <= 0 || rows <= 0) return emptyList()
        val dx = (xMax - xMin) / columns
        val dy = (yMax - yMin) / rows
        val stride = columns + 1
        val values = DoubleArray(stride * (rows + 1)) { index ->
            f(xMin + (index % stride) * dx, yMin + (index / stride) * dy)
        }

        val segments = mutableListOf<Segment>()
        val crossings = arrayOfNulls<DoubleArray>(4)

        for (j in 0 until rows) {
            for (i in 0 until columns) {
                val x0 = xMin + i * dx
                val y0 = yMin + j * dy
                val x1 = x0 + dx
                val y1 = y0 + dy
                val a = values[j * stride + i]
                val b = values[j * stride + i + 1]
                val c = values[(j + 1) * stride + i + 1]
                val d = values[(j + 1) * stride + i]
                if (!a.isFinite() || !b.isFinite() || !c.isFinite() || !d.isFinite()) continue

                crossings[0] = crossing(f, x0, y0, a, x1, y0, b)
                crossings[1] = crossing(f, x1, y0, b, x1, y1, c)
                crossings[2] = crossing(f, x1, y1, c, x0, y1, d)
                crossings[3] = crossing(f, x0, y1, d, x0, y0, a)

                val count = crossings.count { it != null }
                when (count) {
                    2 -> {
                        val (p, q) = crossings.filterNotNull()
                        segments += Segment(p[0], p[1], q[0], q[1])
                    }
                    4 -> {
                        val center = f(x0 + dx / 2, y0 + dy / 2)
                        val pairs = if ((center >= 0) == (a >= 0)) listOf(0 to 1, 2 to 3) else listOf(3 to 0, 1 to 2)
                        for ((m, n) in pairs) {
                            val p = crossings[m]!!
                            val q = crossings[n]!!
                            segments += Segment(p[0], p[1], q[0], q[1])
                        }
                    }
                }
            }
        }
        return segments
    }

    private fun crossing(
        f: (Double, Double) -> Double,
        xa: Double, ya: Double, va: Double,
        xb: Double, yb: Double, vb: Double,
    ): DoubleArray? {
        if ((va >= 0) == (vb >= 0)) return null
        var lo = 0.0
        var hi = 1.0
        val aPositive = va >= 0
        var firstValue = Double.NaN
        repeat(12) {
            val mid = (lo + hi) / 2
            val v = f(xa + (xb - xa) * mid, ya + (yb - ya) * mid)
            if (!v.isFinite()) return null
            if (firstValue.isNaN()) firstValue = abs(v)
            if ((v >= 0) == aPositive) lo = mid else hi = mid
        }
        val t = (lo + hi) / 2
        val x = xa + (xb - xa) * t
        val y = ya + (yb - ya) * t
        val check = f(x, y)
        if (!check.isFinite() || abs(check) > max(10 * firstValue, 1e-6)) return null
        return doubleArrayOf(x, y)
    }
}
