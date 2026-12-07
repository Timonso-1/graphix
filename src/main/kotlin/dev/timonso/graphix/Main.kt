package dev.timonso.graphix

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.timonso.graphix.ui.App
import java.awt.Dimension

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Graphix",
        state = rememberWindowState(width = 1360.dp, height = 840.dp),
    ) {
        LaunchedEffect(Unit) { window.minimumSize = Dimension(960, 600) }
        App()
    }
}
