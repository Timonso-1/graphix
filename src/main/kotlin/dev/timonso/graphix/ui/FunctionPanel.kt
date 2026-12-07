package dev.timonso.graphix.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.timonso.graphix.math.formatNumber
import dev.timonso.graphix.math.formatPoint
import dev.timonso.graphix.parser.ParseResult
import dev.timonso.graphix.parser.kind
import dev.timonso.graphix.parser.toText

private val FormulaFont = FontFamily.Monospace

private val Examples = listOf(
    "y = 0,5x^2 - 2",
    "x = 3",
    "x^2 + y^2 = 16",
    "y < -x + 2",
    "x = y^2 - 4",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EquationPanel(state: PlotState, modifier: Modifier = Modifier) {
    val colors = GraphixTheme.colors
    val scrollState = rememberScrollState()

    Box(modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (entry in state.entries) {
                EquationCard(entry, onRemove = { state.removeEntry(entry) })
            }
            DashedButton(
                text = "+  Neue Gleichung",
                onClick = { state.addEntry() },
                enabled = state.canAddEntry,
            )

            SectionTitle("Beispiele")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (example in Examples) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(colors.surfaceHover)
                            .clickableWithHover(remember { MutableInteractionSource() }, state.canAddEntry) {
                                state.addEntry(example)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(example, color = colors.textSecondary, fontSize = 12.sp, fontFamily = FormulaFont)
                    }
                }
            }

            SectionTitle("Anzeige")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleChip("Gitter", state.showGrid, { state.showGrid = it })
                ToggleChip("Nullstellen", state.showRoots, { state.showRoots = it })
                ToggleChip("Schnittpunkte", state.showIntersections, { state.showIntersections = it })
            }

            PointList(state)
            Spacer(Modifier.size(12.dp))
        }
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(scrollState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 4.dp),
        )
    }
}

@Composable
private fun EquationCard(entry: EquationEntry, onRemove: () -> Unit) {
    val colors = GraphixTheme.colors
    val result = entry.parseResult
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        when {
            result is ParseResult.Failure -> colors.error.copy(alpha = 0.6f)
            focused -> entry.color
            else -> colors.border
        },
    )

    Row(
        Modifier
            .fillMaxWidth()
            .card(colors, borderColor)
            .onFocusChanged { focused = it.hasFocus }
            .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        val dotSource = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (entry.visible) entry.color else entry.color.copy(alpha = 0.2f))
                .clickableWithHover(dotSource) { entry.visible = !entry.visible },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                entry.name,
                color = if (entry.visible) Color.White else entry.color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.size(12.dp))

        Column(Modifier.weight(1f)) {
            BasicTextField(
                value = entry.text,
                onValueChange = { entry.text = it },
                singleLine = true,
                textStyle = TextStyle(fontFamily = FormulaFont, fontSize = 15.sp, color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                decorationBox = { inner ->
                    Box {
                        if (entry.text.isEmpty()) {
                            Text(
                                "y = x^2  ·  x = 3  ·  x^2 + y^2 = 9",
                                color = colors.textSecondary.copy(alpha = 0.6f),
                                fontSize = 15.sp,
                                fontFamily = FormulaFont,
                            )
                        }
                        inner()
                    }
                },
            )
            Spacer(Modifier.size(6.dp))

            when (result) {
                is ParseResult.Success -> {
                    val eq = result.equation
                    val text = if (eq.relation.isInequality && eq.relation.isStrict) {
                        "${eq.kind} · Rand gehört nicht dazu"
                    } else {
                        eq.kind
                    }
                    Text(text, color = colors.textSecondary, fontSize = 12.sp)
                }
                is ParseResult.Failure -> Text(
                    "Zeichen ${result.position + 1}: ${result.message}",
                    color = colors.error,
                    fontSize = 12.sp,
                )
                ParseResult.Empty -> Text("Gleichung eingeben", color = colors.textSecondary, fontSize = 12.sp)
            }

            val derivative = entry.derivative
            if (entry.showDerivative && derivative != null) {
                Spacer(Modifier.size(6.dp))
                Text(
                    "${entry.name}′(x) = ${derivative.toText()}",
                    color = entry.color,
                    fontSize = 13.sp,
                    fontFamily = FormulaFont,
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (entry.function != null) {
                PillButton(
                    text = "${entry.name}′",
                    onClick = { entry.showDerivative = !entry.showDerivative },
                    active = entry.showDerivative,
                )
            }
            PillButton(text = "✕", onClick = onRemove)
        }
    }
}

@Composable
private fun PointList(state: PlotState) {
    val colors = GraphixTheme.colors
    val points = state.markedPoints
    if (points.isEmpty()) return

    SectionTitle("Punkte im sichtbaren Bereich")
    for ((label, group) in points.groupBy { it.label }) {
        Column(
            Modifier
                .fillMaxWidth()
                .card(colors)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(group.first().color))
                Spacer(Modifier.size(8.dp))
                Text(label, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            for (point in group.take(12)) {
                val text = if (point.kind == MarkedPoint.Kind.ROOT) {
                    "x = ${formatNumber(point.x)}"
                } else {
                    formatPoint(point.x, point.y)
                }
                Text(text, color = colors.textSecondary, fontSize = 13.sp, fontFamily = FormulaFont)
            }
            if (group.size > 12) {
                Text("… und ${group.size - 12} weitere", color = colors.textSecondary, fontSize = 12.sp)
            }
        }
    }
}
