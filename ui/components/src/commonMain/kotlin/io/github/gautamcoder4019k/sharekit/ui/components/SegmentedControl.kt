package io.github.gautamcoder4019k.sharekit.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass
import kotlin.math.roundToInt

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = ShareKitTheme.colors
    val shape = ShareKitTheme.shapes.pill
    val inset = 3.dp
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val position by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glass(shape, elevation = 1.dp),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .layout { measurable, constraints ->
                    val segment = constraints.maxWidth / options.size
                    val placeable = measurable.measure(Constraints.fixed(segment, constraints.maxHeight))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place((segment * position).roundToInt(), 0)
                    }
                }
                .padding(inset)
                .shadow(3.dp, shape, clip = false, ambientColor = colors.scrim.copy(alpha = 0.12f), spotColor = colors.scrim.copy(alpha = 0.12f))
                .clip(shape)
                .background(lerp(colors.surface, colors.primary, 0.08f)),
        )
        Row(Modifier.selectableGroup()) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ShareKitTheme.sizes.touch)
                        .clip(shape)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(horizontal = 11.dp),
                ) {
                    val style = ShareKitTheme.typography.label.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                    )
                    BasicText(
                        text = label(option),
                        style = style,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SegmentedControlPreview() = ThemedPreview {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.width(320.dp)) {
        SegmentedControl(listOf("Contacts", "Everyone for 10 min"), "Everyone for 10 min", onSelect = {}, label = { it })
        SegmentedControl(listOf("All", "Sent", "Received"), "All", onSelect = {}, label = { it })
    }
}
