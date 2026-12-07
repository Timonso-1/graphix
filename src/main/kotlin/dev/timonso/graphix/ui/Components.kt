package dev.timonso.graphix.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun Modifier.clickableWithHover(source: MutableInteractionSource, enabled: Boolean = true, onClick: () -> Unit): Modifier =
    if (!enabled) {
        this
    } else {
        this
            .hoverable(source)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
    }

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    fontSize: TextUnit = 13.sp,
) {
    val colors = GraphixTheme.colors
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val background by animateColorAsState(
        when {
            active -> colors.accentSoft
            hovered && enabled -> colors.surfaceHover
            else -> Color.Transparent
        },
    )
    val foreground = when {
        !enabled -> colors.textSecondary.copy(alpha = 0.4f)
        active -> colors.accent
        else -> colors.textSecondary
    }
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickableWithHover(source, enabled, onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = foreground, fontSize = fontSize, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ToggleChip(label: String, checked: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = GraphixTheme.colors
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val background by animateColorAsState(
        when {
            checked -> colors.accentSoft
            hovered -> colors.surfaceHover
            else -> colors.surface
        },
    )
    val borderColor by animateColorAsState(if (checked) colors.accent.copy(alpha = 0.5f) else colors.border)
    Row(
        modifier
            .clip(CircleShape)
            .background(background)
            .border(1.dp, borderColor, CircleShape)
            .clickableWithHover(source) { onToggle(!checked) }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (checked) colors.accent else colors.textSecondary.copy(alpha = 0.4f)),
        )
        Spacer(Modifier.size(8.dp))
        Text(label, color = if (checked) colors.accent else colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SegmentedControl(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = GraphixTheme.colors
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceHover)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selected
            val source = remember { MutableInteractionSource() }
            val background by animateColorAsState(if (isSelected) colors.surface else Color.Transparent)
            Box(
                Modifier
                    .weight(1f)
                    .then(if (isSelected) Modifier.shadow(2.dp, RoundedCornerShape(9.dp)) else Modifier)
                    .clip(RoundedCornerShape(9.dp))
                    .background(background)
                    .clickableWithHover(source) { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun RoundIconButton(symbol: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 42.dp) {
    val colors = GraphixTheme.colors
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val background by animateColorAsState(if (hovered) colors.surfaceHover else colors.surface)
    Box(
        modifier
            .size(size)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, colors.border, CircleShape)
            .clickableWithHover(source, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun DashedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = GraphixTheme.colors
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val borderColor by animateColorAsState(if (hovered && enabled) colors.accent else colors.border)
    val textColor = when {
        !enabled -> colors.textSecondary.copy(alpha = 0.4f)
        hovered -> colors.accent
        else -> colors.textSecondary
    }
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                drawRoundRect(
                    color = borderColor,
                    topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
                )
            }
            .clickableWithHover(source, enabled, onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier.padding(top = 8.dp, bottom = 2.dp),
        color = GraphixTheme.colors.textSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
    )
}

fun Modifier.card(colors: GraphixColors, borderColor: Color = colors.border): Modifier =
    this
        .clip(RoundedCornerShape(14.dp))
        .background(colors.surface)
        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
