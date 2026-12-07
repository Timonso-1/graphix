package dev.timonso.graphix.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.timonso.graphix.math.Analysis
import dev.timonso.graphix.math.formatNumber
import dev.timonso.graphix.math.parseNumber
import dev.timonso.graphix.parser.eval

private const val MAX_ROWS = 500

@Composable
fun ValueTablePanel(state: PlotState, modifier: Modifier = Modifier) {
    val colors = GraphixTheme.colors
    var fromText by remember { mutableStateOf("-5") }
    var toText by remember { mutableStateOf("5") }
    var stepText by remember { mutableStateOf("1") }

    val from = parseNumber(fromText)
    val to = parseNumber(toText)
    val step = parseNumber(stepText)

    val columns = state.entries.filter { it.visible && it.function != null }
    val error = when {
        from == null || to == null || step == null -> "Bitte gültige Zahlen eingeben"
        step <= 0 -> "Die Schrittweite muss größer als 0 sein"
        to < from -> "\"bis\" muss größer als \"von\" sein"
        columns.isEmpty() -> "Keine sichtbare Funktion der Form y = …"
        else -> null
    }
    val xs = if (error == null) Analysis.valueTable(from!!, to!!, step!!, MAX_ROWS) else emptyList()
    val truncated = error == null && (to!! - from!!) / step!! + 1 > MAX_ROWS

    Column(modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField("von", fromText, { fromText = it }, Modifier.weight(1f))
            NumberField("bis", toText, { toText = it }, Modifier.weight(1f))
            NumberField("Schritt", stepText, { stepText = it }, Modifier.weight(1f))
        }

        if (error != null) {
            Text(error, color = colors.error, fontSize = 13.sp)
        } else {
            if (truncated) {
                Text("Es werden nur die ersten $MAX_ROWS Zeilen angezeigt.", color = colors.textSecondary, fontSize = 12.sp)
            }
            Column(Modifier.fillMaxWidth().weight(1f).card(colors)) {
                Row(Modifier.fillMaxWidth().background(colors.surfaceHover).padding(vertical = 10.dp, horizontal = 12.dp)) {
                    Cell("x", colors.textPrimary, Modifier.weight(1f), bold = true)
                    for (entry in columns) Cell("${entry.name}(x)", entry.color, Modifier.weight(1f), bold = true)
                }
                val listState = rememberLazyListState()
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    LazyColumn(Modifier.fillMaxWidth(), state = listState) {
                        itemsIndexed(xs) { index, x ->
                            val background = if (index % 2 == 0) Color.Transparent else colors.surfaceHover.copy(alpha = 0.5f)
                            Row(Modifier.fillMaxWidth().background(background).padding(vertical = 6.dp, horizontal = 12.dp)) {
                                Cell(formatNumber(x), colors.textSecondary, Modifier.weight(1f))
                                for (entry in columns) {
                                    val y = entry.function?.eval(x) ?: Double.NaN
                                    Cell(formatNumber(y), colors.textPrimary, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(listState),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    val colors = GraphixTheme.colors
    val valid = parseNumber(value) != null
    Column(
        modifier
            .card(colors, if (valid) colors.border else colors.error.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp, color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Cell(text: String, color: Color, modifier: Modifier, bold: Boolean = false) {
    Text(
        text,
        modifier = modifier,
        color = color,
        fontSize = 13.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.End,
    )
}
