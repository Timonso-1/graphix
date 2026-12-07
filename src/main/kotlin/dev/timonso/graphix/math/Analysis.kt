package dev.timonso.graphix.math

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign
import kotlin.math.sqrt

object Analysis {
    private const val MAX_ROOTS = 100

    fun roots(f: (Double) -> Double, from: Double, to: Double, samples: Int = 2000): List<Double> {
        if (!(to > from)) return emptyList()
        val step = (to - from) / samples
        val xs = DoubleArray(samples + 1) { from + it * step }
        val ys = DoubleArray(samples + 1) { f(xs[it]) }
        val found = mutableListOf<Double>()

        for (i in 0 until samples) {
            val y0 = ys[i]
            val y1 = ys[i + 1]
            if (!y0.isFinite() || !y1.isFinite()) continue

            when {
                y0 == 0.0 -> found += xs[i]
                y0.sign != y1.sign && y1 != 0.0 -> {
                    val root = bisect(f, xs[i], xs[i + 1])
                    if (isRealRoot(f, root, y0, y1)) found += root
                }
            }
        }
        if (ys[samples] == 0.0) found += xs[samples]

        for (i in 1 until samples) {
            val a = ys[i - 1]
            val b = ys[i]
            val c = ys[i + 1]
            if (!a.isFinite() || !b.isFinite() || !c.isFinite()) continue
            if (a.sign != b.sign || b.sign != c.sign || b == 0.0) continue
            if (abs(b) <= abs(a) && abs(b) <= abs(c)) {
                val x = minimizeAbs(f, xs[i - 1], xs[i + 1])
                val y = f(x)
                if (abs(y) < 1e-8 * max(1.0, abs(a) + abs(c))) found += x
            }
        }

        val result = dedupe(found.sorted(), tolerance = step * 2)
        return if (result.size > MAX_ROOTS) emptyList() else result.map(::cleanZero)
    }

    fun intersections(
        f: (Double) -> Double,
        g: (Double) -> Double,
        from: Double,
        to: Double,
        samples: Int = 2000,
    ): List<Pair<Double, Double>> =
        roots({ f(it) - g(it) }, from, to, samples)
            .map { it to f(it) }
            .filter { it.second.isFinite() }

    fun valueTable(from: Double, to: Double, step: Double, maxRows: Int = 1000): List<Double> {
        if (!(step > 0) || !(to >= from)) return emptyList()
        val count = ((to - from) / step + 1e-9).toLong() + 1
        return List(minOf(count, maxRows.toLong()).toInt()) { cleanZero(roundTo(from + it * step, step)) }
    }

    private fun bisect(f: (Double) -> Double, start: Double, end: Double): Double {
        var a = start
        var b = end
        var fa = f(a)
        repeat(80) {
            val m = (a + b) / 2
            val fm = f(m)
            if (fm == 0.0) return m
            if (fm.sign == fa.sign) {
                a = m
                fa = fm
            } else {
                b = m
            }
        }
        return (a + b) / 2
    }

    private fun isRealRoot(f: (Double) -> Double, x: Double, y0: Double, y1: Double): Boolean {
        val y = f(x)
        if (!y.isFinite()) return false
        return abs(y) <= 1e-6 * max(1.0, max(abs(y0), abs(y1)))
    }

    private fun minimizeAbs(f: (Double) -> Double, start: Double, end: Double): Double {
        val ratio = (sqrt(5.0) - 1) / 2
        var a = start
        var b = end
        repeat(100) {
            val c = b - ratio * (b - a)
            val d = a + ratio * (b - a)
            if (abs(f(c)) < abs(f(d))) b = d else a = c
        }
        return (a + b) / 2
    }

    private fun dedupe(sorted: List<Double>, tolerance: Double): List<Double> {
        val result = mutableListOf<Double>()
        for (x in sorted) {
            if (result.isEmpty() || abs(x - result.last()) > tolerance) result += x
        }
        return result
    }

    private fun cleanZero(x: Double) = if (abs(x) < 1e-10) 0.0 else x

    private fun roundTo(value: Double, step: Double): Double {
        val factor = 1e9 / step
        return if (factor.isFinite()) Math.rint(value * factor) / factor else value
    }
}
