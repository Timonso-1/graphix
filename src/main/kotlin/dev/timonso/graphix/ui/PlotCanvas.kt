package dev.timonso.graphix.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.timonso.graphix.math.ImplicitCurve
import dev.timonso.graphix.math.formatNumber
import dev.timonso.graphix.math.formatPoint
import dev.timonso.graphix.parser.Equation
import dev.timonso.graphix.parser.Expr
import dev.timonso.graphix.parser.Relation
import dev.timonso.graphix.parser.eval
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlotCanvas(state: PlotState, modifier: Modifier = Modifier) {
    val colors = GraphixTheme.colors
    val textMeasurer = rememberTextMeasurer()
    var hover by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier
            .clipToBounds()
            .background(colors.canvas)
            .onSizeChanged { state.onCanvasResized(it.width.toFloat(), it.height.toFloat()) }
            .pointerHoverIcon(PointerIcon.Crosshair)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    state.pan(dragAmount.x, dragAmount.y)
                    hover = change.position
                }
            }
            .onPointerEvent(PointerEventType.Scroll) { event ->
                val change = event.changes.firstOrNull() ?: return@onPointerEvent
                val scroll = change.scrollDelta.y
                if (scroll != 0f) {
                    state.zoomAt(change.position, if (scroll > 0) 1.15 else 1 / 1.15)
                }
            }
            .onPointerEvent(PointerEventType.Move) { event -> hover = event.changes.firstOrNull()?.position }
            .onPointerEvent(PointerEventType.Exit) { hover = null },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (size.width < 2f || size.height < 2f) return@Canvas
            val vp = state.viewport
            if (state.showGrid) drawGrid(vp, colors)
            drawAxes(vp, colors, textMeasurer)
            for (p in state.plottables) drawPlottable(vp, p, colors)
            for (point in state.markedPoints) drawMarker(vp, point, colors)
        }
        Canvas(Modifier.fillMaxSize()) {
            val mouse = hover ?: return@Canvas
            if (size.width < 2f || size.height < 2f) return@Canvas
            drawHover(state.viewport, mouse, state.plottables, state.markedPoints, colors, textMeasurer)
        }
    }
}

private fun DrawScope.gridSteps(vp: Viewport): Pair<Double, Double> {
    val target = 90.dp.toPx()
    return Viewport.gridStep(vp.width, size.width, target) to Viewport.gridStep(vp.height, size.height, target)
}

private fun DrawScope.drawGrid(vp: Viewport, colors: GraphixColors) {
    val w = size.width
    val h = size.height
    val (stepX, stepY) = gridSteps(vp)
    val thin = 1.dp.toPx()

    forEachMultiple(vp.xMin, vp.xMax, stepX / 5) { x ->
        val sx = vp.toScreenX(x, w)
        drawLine(colors.gridMinor, Offset(sx, 0f), Offset(sx, h), thin)
    }
    forEachMultiple(vp.yMin, vp.yMax, stepY / 5) { y ->
        val sy = vp.toScreenY(y, h)
        drawLine(colors.gridMinor, Offset(0f, sy), Offset(w, sy), thin)
    }
    forEachMultiple(vp.xMin, vp.xMax, stepX) { x ->
        val sx = vp.toScreenX(x, w)
        drawLine(colors.gridMajor, Offset(sx, 0f), Offset(sx, h), thin)
    }
    forEachMultiple(vp.yMin, vp.yMax, stepY) { y ->
        val sy = vp.toScreenY(y, h)
        drawLine(colors.gridMajor, Offset(0f, sy), Offset(w, sy), thin)
    }
}

private fun DrawScope.drawAxes(vp: Viewport, colors: GraphixColors, textMeasurer: TextMeasurer) {
    val w = size.width
    val h = size.height
    val (stepX, stepY) = gridSteps(vp)
    val decimalsX = decimalsFor(stepX)
    val decimalsY = decimalsFor(stepY)
    val style = TextStyle(fontSize = 11.sp, color = colors.axisLabel)
    val axisWidth = 1.5.dp.toPx()
    val tick = 4.dp.toPx()
    val gap = 6.dp.toPx()

    val axisY = vp.toScreenY(0.0, h)
    val axisX = vp.toScreenX(0.0, w)
    if (axisY in 0f..h) drawLine(colors.axis, Offset(0f, axisY), Offset(w, axisY), axisWidth)
    if (axisX in 0f..w) drawLine(colors.axis, Offset(axisX, 0f), Offset(axisX, h), axisWidth)

    forEachMultiple(vp.xMin, vp.xMax, stepX) { x ->
        if (abs(x) < stepX / 2) return@forEachMultiple
        val label = textMeasurer.measure(formatNumber(x, decimalsX), style)
        val sx = vp.toScreenX(x, w)
        val top = (axisY + gap).clampSafe(gap, h - label.size.height - gap)
        drawLine(colors.axis, Offset(sx, axisY - tick), Offset(sx, axisY + tick), axisWidth)
        drawText(label, topLeft = Offset(sx - label.size.width / 2f, top))
    }
    forEachMultiple(vp.yMin, vp.yMax, stepY) { y ->
        if (abs(y) < stepY / 2) return@forEachMultiple
        val label = textMeasurer.measure(formatNumber(y, decimalsY), style)
        val sy = vp.toScreenY(y, h)
        val left = (axisX - label.size.width - gap).clampSafe(gap, w - label.size.width - gap)
        drawLine(colors.axis, Offset(axisX - tick, sy), Offset(axisX + tick, sy), axisWidth)
        drawText(label, topLeft = Offset(left, sy - label.size.height / 2f))
    }
    if (axisX in 0f..w && axisY in 0f..h) {
        val zero = textMeasurer.measure("0", style)
        drawText(zero, topLeft = Offset(axisX - zero.size.width - gap, axisY + gap))
    }

    val nameStyle = TextStyle(fontSize = 13.sp, color = colors.axis, fontWeight = FontWeight.SemiBold)
    if (axisY in 0f..h) {
        val xName = textMeasurer.measure("x", nameStyle)
        drawText(xName, topLeft = Offset(w - xName.size.width - gap, axisY - xName.size.height - gap))
    }
    if (axisX in 0f..w) {
        val yName = textMeasurer.measure("y", nameStyle)
        drawText(yName, topLeft = Offset(axisX + gap, gap))
    }
}

private inline fun forEachMultiple(from: Double, to: Double, step: Double, action: (Double) -> Unit) {
    if (!(step > 0) || !step.isFinite()) return
    val first = ceil(from / step).toLong()
    val last = floor(to / step).toLong()
    if (last - first > 2000) return
    for (k in first..last) action(k * step)
}

private fun Float.clampSafe(lo: Float, hi: Float): Float = if (hi < lo) lo else coerceIn(lo, hi)

private fun decimalsFor(step: Double): Int = max(0, -floor(log10(step)).toInt() + 1)

private fun DrawScope.drawPlottable(vp: Viewport, p: Plottable, colors: GraphixColors) {
    val eq = p.equation
    val dashed = p.isDerivative || eq.relation.isStrict
    val regionColor = p.color.copy(alpha = if (colors.isDark) 0.20f else 0.14f)

    when (eq) {
        is Equation.OfX -> {
            if (eq.relation.isInequality) fillRegionOfX(vp, eq.expr, eq.relation, regionColor)
            strokeCurve(sampledPathOfX(vp, eq.expr), p.color, dashed)
        }
        is Equation.OfY -> {
            if (eq.relation.isInequality) fillRegionOfY(vp, eq.expr, eq.relation, regionColor)
            strokeCurve(sampledPathOfY(vp, eq.expr), p.color, dashed)
        }
        is Equation.Implicit -> {
            if (eq.relation.isInequality) fillRegionImplicit(vp, eq, regionColor)
            strokeCurve(implicitPath(vp, eq), p.color, dashed)
        }
    }
}

private fun DrawScope.strokeCurve(path: Path, color: Color, dashed: Boolean) {
    drawPath(
        path,
        color = color,
        style = Stroke(
            width = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 9f)) else null,
        ),
    )
}

private fun DrawScope.sampledPathOfX(vp: Viewport, f: Expr): Path {
    val w = size.width
    val h = size.height
    return sampledPath(
        count = w.toInt(),
        limit = h,
        valueAt = { sx -> f.eval(vp.toWorldX(sx, w)) },
        toScreen = { y -> vp.toScreenY(y, h) },
        point = { along, across -> Offset(along, across) },
    )
}

private fun DrawScope.sampledPathOfY(vp: Viewport, g: Expr): Path {
    val w = size.width
    val h = size.height
    return sampledPath(
        count = h.toInt(),
        limit = w,
        valueAt = { sy -> g.eval(0.0, vp.toWorldY(sy, h)) },
        toScreen = { x -> vp.toScreenX(x, w) },
        point = { along, across -> Offset(across, along) },
    )
}

private inline fun sampledPath(
    count: Int,
    limit: Float,
    valueAt: (Float) -> Double,
    toScreen: (Double) -> Float,
    point: (along: Float, across: Float) -> Offset,
): Path {
    val path = Path()
    var penDown = false
    var previousScreen = 0f
    var previousValue = 0.0

    for (i in 0..count) {
        val along = i.toFloat()
        val value = valueAt(along)
        if (!value.isFinite()) {
            penDown = false
            continue
        }
        val screen = toScreen(value)

        if (penDown && abs(screen - previousScreen) > limit) {
            val mid = valueAt(along - 0.5f)
            val between = mid.isFinite() && mid in min(previousValue, value)..max(previousValue, value)
            if (!between) penDown = false
        }

        val p = point(along, screen.coerceIn(-limit * 2, limit * 3))
        if (penDown) path.lineTo(p.x, p.y) else path.moveTo(p.x, p.y)
        penDown = true
        previousScreen = screen
        previousValue = value
    }
    return path
}

private fun DrawScope.implicitPath(vp: Viewport, eq: Equation.Implicit): Path {
    val w = size.width
    val h = size.height
    val cell = 5.dp.toPx()
    val segments = ImplicitCurve.trace(
        { x, y -> eq.difference(x, y) },
        vp.xMin, vp.xMax, vp.yMin, vp.yMax,
        columns = (w / cell).toInt().coerceAtLeast(1),
        rows = (h / cell).toInt().coerceAtLeast(1),
    )
    val path = Path()
    for (s in segments) {
        path.moveTo(vp.toScreenX(s.x1, w), vp.toScreenY(s.y1, h))
        path.lineTo(vp.toScreenX(s.x2, w), vp.toScreenY(s.y2, h))
    }
    return path
}

private fun DrawScope.fillRegionOfX(vp: Viewport, f: Expr, relation: Relation, color: Color) {
    val w = size.width
    val h = size.height
    val step = 2f
    val above = relation == Relation.GREATER || relation == Relation.GREATER_EQUAL
    var sx = 0f
    while (sx < w) {
        val y = f.eval(vp.toWorldX(sx + step / 2, w))
        if (y.isFinite()) {
            val sy = vp.toScreenY(y, h).coerceIn(0f, h)
            val top = if (above) 0f else sy
            val bottom = if (above) sy else h
            if (bottom > top) drawRect(color, Offset(sx, top), Size(step, bottom - top))
        }
        sx += step
    }
}

private fun DrawScope.fillRegionOfY(vp: Viewport, g: Expr, relation: Relation, color: Color) {
    val w = size.width
    val h = size.height
    val step = 2f
    val right = relation == Relation.GREATER || relation == Relation.GREATER_EQUAL
    var sy = 0f
    while (sy < h) {
        val x = g.eval(0.0, vp.toWorldY(sy + step / 2, h))
        if (x.isFinite()) {
            val sx = vp.toScreenX(x, w).coerceIn(0f, w)
            val start = if (right) sx else 0f
            val end = if (right) w else sx
            if (end > start) drawRect(color, Offset(start, sy), Size(end - start, step))
        }
        sy += step
    }
}

private fun DrawScope.fillRegionImplicit(vp: Viewport, eq: Equation.Implicit, color: Color) {
    val w = size.width
    val h = size.height
    val cell = 3.dp.toPx()
    var sy = 0f
    while (sy < h) {
        val y = vp.toWorldY(sy + cell / 2, h)
        var runStart = -1f
        var sx = 0f
        while (sx < w) {
            val x = vp.toWorldX(sx + cell / 2, w)
            val inside = eq.relation.holds(eq.left.eval(x, y), eq.right.eval(x, y))
            if (inside && runStart < 0f) runStart = sx
            if (!inside && runStart >= 0f) {
                drawRect(color, Offset(runStart, sy), Size(sx - runStart, cell))
                runStart = -1f
            }
            sx += cell
        }
        if (runStart >= 0f) drawRect(color, Offset(runStart, sy), Size(w - runStart, cell))
        sy += cell
    }
}

private fun DrawScope.drawMarker(vp: Viewport, point: MarkedPoint, colors: GraphixColors) {
    val center = Offset(vp.toScreenX(point.x, size.width), vp.toScreenY(point.y, size.height))
    val radius = 5.dp.toPx()
    when (point.kind) {
        MarkedPoint.Kind.ROOT -> {
            drawCircle(colors.canvas, radius = radius, center = center)
            drawCircle(point.color, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
        }
        MarkedPoint.Kind.INTERSECTION -> {
            drawCircle(colors.canvas, radius = radius, center = center)
            drawCircle(colors.textPrimary, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
            drawCircle(colors.textPrimary, radius = radius * 0.4f, center = center)
        }
    }
}

private class HoverHit(
    val label: String,
    val color: Color,
    val x: Double,
    val y: Double,
    val screen: Offset,
    val distance: Float,
)

private fun DrawScope.drawHover(
    vp: Viewport,
    mouse: Offset,
    plottables: List<Plottable>,
    points: List<MarkedPoint>,
    colors: GraphixColors,
    textMeasurer: TextMeasurer,
) {
    val w = size.width
    val h = size.height

    val nearPoint = points
        .map { it to Offset(vp.toScreenX(it.x, w), vp.toScreenY(it.y, h)) }
        .minByOrNull { (_, pos) -> hypot(pos.x - mouse.x, pos.y - mouse.y) }
        ?.takeIf { (_, pos) -> hypot(pos.x - mouse.x, pos.y - mouse.y) < 12.dp.toPx() }
    if (nearPoint != null) {
        val (point, pos) = nearPoint
        drawCircle(point.color.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = pos)
        drawTooltip("${point.label}\n${formatPoint(point.x, point.y)}", pos, colors, textMeasurer)
        return
    }

    val mouseX = vp.toWorldX(mouse.x, w)
    val mouseY = vp.toWorldY(mouse.y, h)
    val hits = plottables.mapNotNull { p ->
        when (val eq = p.equation) {
            is Equation.OfX -> {
                val y = eq.expr.eval(mouseX)
                if (y.isFinite()) {
                    val sy = vp.toScreenY(y, h)
                    HoverHit("${p.name}(x)", p.color, mouseX, y, Offset(mouse.x, sy), abs(sy - mouse.y))
                } else {
                    null
                }
            }
            is Equation.OfY -> {
                val x = eq.expr.eval(0.0, mouseY)
                if (x.isFinite()) {
                    val sx = vp.toScreenX(x, w)
                    HoverHit(p.name, p.color, x, mouseY, Offset(sx, mouse.y), abs(sx - mouse.x))
                } else {
                    null
                }
            }
            is Equation.Implicit -> null
        }
    }
    val hit = hits.minByOrNull { it.distance }?.takeIf { it.distance < 30.dp.toPx() } ?: return

    drawCircle(hit.color.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = hit.screen)
    drawCircle(colors.canvas, radius = 6.dp.toPx(), center = hit.screen)
    drawCircle(hit.color, radius = 4.5.dp.toPx(), center = hit.screen)
    drawTooltip("${hit.label}\n${formatPoint(hit.x, hit.y)}", hit.screen, colors, textMeasurer)
}

private fun DrawScope.drawTooltip(text: String, anchor: Offset, colors: GraphixColors, textMeasurer: TextMeasurer) {
    val layout = textMeasurer.measure(
        text,
        TextStyle(fontSize = 12.sp, color = colors.tooltipText, fontWeight = FontWeight.Medium),
    )
    val padding = 10.dp.toPx()
    val offset = 14.dp.toPx()
    val boxW = layout.size.width + padding * 2
    val boxH = layout.size.height + padding * 2
    var left = anchor.x + offset
    var top = anchor.y - boxH - offset
    if (left + boxW > size.width - 4f) left = anchor.x - boxW - offset
    if (top < 4f) top = anchor.y + offset
    drawRoundRect(colors.tooltipBackground, Offset(left, top), Size(boxW, boxH), CornerRadius(10.dp.toPx()))
    drawText(layout, topLeft = Offset(left + padding, top + padding))
}
