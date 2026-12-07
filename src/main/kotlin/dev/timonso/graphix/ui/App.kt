package dev.timonso.graphix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun App() {
    val state = remember {
        PlotState().apply {
            addEntry("y = x^2 - 4")
            addEntry("y = 2x + 1")
            addEntry("x^2 + y^2 = 16")
        }
    }

    GraphixTheme(dark = state.darkMode) {
        val colors = GraphixTheme.colors
        Row(Modifier.fillMaxSize().background(colors.background)) {
            Sidebar(state, Modifier.width(400.dp).fillMaxHeight())
            Box(Modifier.width(1.dp).fillMaxHeight().background(colors.border))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                PlotCanvas(state, Modifier.fillMaxSize())
                CanvasControls(state, Modifier.align(Alignment.BottomEnd).padding(20.dp))
                HintBadge(Modifier.align(Alignment.BottomStart).padding(20.dp))
            }
        }
    }
}

@Composable
private fun Sidebar(state: PlotState, modifier: Modifier = Modifier) {
    val colors = GraphixTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier.background(colors.background)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    buildAnnotatedString {
                        append("Graphi")
                        withStyle(SpanStyle(color = colors.accent)) { append("x") }
                    },
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("Funktionsplotter", color = colors.textSecondary, fontSize = 12.sp)
            }
            PillButton(
                text = if (state.darkMode) "Hell" else "Dunkel",
                onClick = { state.darkMode = !state.darkMode },
            )
        }

        SegmentedControl(
            options = listOf("Gleichungen", "Wertetabelle"),
            selected = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        Spacer(Modifier.padding(top = 4.dp))

        when (selectedTab) {
            0 -> EquationPanel(state, Modifier.fillMaxWidth().weight(1f))
            else -> ValueTablePanel(state, Modifier.fillMaxWidth().weight(1f))
        }
    }
}

@Composable
private fun CanvasControls(state: PlotState, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RoundIconButton("+", onClick = { state.zoomCenter(1 / 1.5) })
        RoundIconButton("−", onClick = { state.zoomCenter(1.5) })
        RoundIconButton("⌂", onClick = { state.resetView() })
    }
}

@Composable
private fun HintBadge(modifier: Modifier = Modifier) {
    val colors = GraphixTheme.colors
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface.copy(alpha = 0.85f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text("Mausrad: zoomen  ·  Ziehen: verschieben", color = colors.textSecondary, fontSize = 12.sp)
    }
}
