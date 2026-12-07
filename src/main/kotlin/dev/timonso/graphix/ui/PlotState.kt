package dev.timonso.graphix.ui

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import dev.timonso.graphix.math.Analysis
import dev.timonso.graphix.math.derivative
import dev.timonso.graphix.parser.Equation
import dev.timonso.graphix.parser.Expr
import dev.timonso.graphix.parser.ParseResult
import dev.timonso.graphix.parser.Relation
import dev.timonso.graphix.parser.containsY
import dev.timonso.graphix.parser.eval
import dev.timonso.graphix.parser.tryParse

class EquationEntry(val name: String, initialText: String, val color: Color) {
    var text by mutableStateOf(initialText)
    var visible by mutableStateOf(true)
    var showDerivative by mutableStateOf(false)

    val parseResult: ParseResult by derivedStateOf { tryParse(text) }

    val equation: Equation? get() = (parseResult as? ParseResult.Success)?.equation

    val function: Expr?
        get() = (equation as? Equation.OfX)?.takeIf { it.relation == Relation.EQUAL }?.expr

    val verticalLineX: Double?
        get() = (equation as? Equation.OfY)
            ?.takeIf { it.relation == Relation.EQUAL && !it.expr.containsY() }
            ?.expr?.eval(0.0)
            ?.takeIf { it.isFinite() }

    val derivative: Expr? by derivedStateOf { function?.derivative() }
}

data class Plottable(
    val name: String,
    val equation: Equation,
    val color: Color,
    val isDerivative: Boolean = false,
)

data class MarkedPoint(val x: Double, val y: Double, val label: String, val color: Color, val kind: Kind) {
    enum class Kind { ROOT, INTERSECTION }
}

class PlotState {
    val entries = mutableStateListOf<EquationEntry>()

    var viewport by mutableStateOf(Viewport(-10.0, 10.0, -7.0, 7.0))
        private set

    var darkMode by mutableStateOf(false)
    var showGrid by mutableStateOf(true)
    var showRoots by mutableStateOf(true)
    var showIntersections by mutableStateOf(true)

    private var canvasWidth = 0f
    private var canvasHeight = 0f

    val plottables: List<Plottable> by derivedStateOf {
        buildList {
            for (entry in entries) {
                if (!entry.visible) continue
                val equation = entry.equation ?: continue
                add(Plottable(entry.name, equation, entry.color))
                if (entry.showDerivative) {
                    entry.derivative?.let { add(Plottable("${entry.name}′", Equation.OfX(it), entry.color, isDerivative = true)) }
                }
            }
        }
    }

    val markedPoints: List<MarkedPoint> by derivedStateOf { computeMarkedPoints() }

    val canAddEntry: Boolean get() = entries.size < NAMES.size

    fun addEntry(text: String = "") {
        if (!canAddEntry) return
        val usedNames = entries.map { it.name }.toSet()
        val name = NAMES.first { it !in usedNames }
        val usedColors = entries.map { it.color }.toSet()
        val color = GraphPalette.firstOrNull { it !in usedColors } ?: GraphPalette[entries.size % GraphPalette.size]
        entries += EquationEntry(name, text, color)
    }

    fun removeEntry(entry: EquationEntry) {
        entries.remove(entry)
    }

    fun onCanvasResized(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        viewport = if (canvasWidth <= 0f) {
            Viewport.default(width, height)
        } else {
            viewport.resize(canvasWidth, width, height)
        }
        canvasWidth = width
        canvasHeight = height
    }

    fun resetView() {
        if (canvasWidth > 0f) viewport = Viewport.default(canvasWidth, canvasHeight)
    }

    fun zoomAt(screen: Offset, factor: Double) {
        if (canvasWidth <= 0f) return
        val anchorX = viewport.toWorldX(screen.x, canvasWidth)
        val anchorY = viewport.toWorldY(screen.y, canvasHeight)
        viewport = viewport.zoom(factor, anchorX, anchorY)
    }

    fun zoomCenter(factor: Double) {
        viewport = viewport.zoom(factor, viewport.centerX, viewport.centerY)
    }

    fun pan(dx: Float, dy: Float) {
        if (canvasWidth <= 0f) return
        viewport = viewport.panByPixels(dx, dy, canvasWidth, canvasHeight)
    }

    private fun computeMarkedPoints(): List<MarkedPoint> {
        val vp = viewport
        val visible = entries.filter { it.visible }
        val functions = visible.mapNotNull { entry -> entry.function?.let { entry to it } }
        val points = mutableListOf<MarkedPoint>()

        if (showRoots) {
            for ((entry, f) in functions) {
                for (x in Analysis.roots({ f.eval(it) }, vp.xMin, vp.xMax)) {
                    points += MarkedPoint(x, 0.0, "Nullstelle von ${entry.name}", entry.color, MarkedPoint.Kind.ROOT)
                }
            }
        }

        if (showIntersections) {
            for (i in functions.indices) {
                for (j in i + 1 until functions.size) {
                    val (a, fa) = functions[i]
                    val (b, fb) = functions[j]
                    for ((x, y) in Analysis.intersections({ fa.eval(it) }, { fb.eval(it) }, vp.xMin, vp.xMax)) {
                        points += intersection(x, y, a, b)
                    }
                }
            }
            for (line in visible) {
                val c = line.verticalLineX ?: continue
                for ((entry, f) in functions) {
                    val y = f.eval(c)
                    if (y.isFinite()) points += intersection(c, y, line, entry)
                }
            }
        }
        return points
    }

    private fun intersection(x: Double, y: Double, a: EquationEntry, b: EquationEntry) =
        MarkedPoint(x, y, "Schnittpunkt ${a.name} und ${b.name}", a.color, MarkedPoint.Kind.INTERSECTION)

    companion object {
        val NAMES = listOf("f", "g", "h", "p", "q", "r", "s", "u", "v", "w")
    }
}
