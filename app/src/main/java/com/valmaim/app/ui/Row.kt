package com.valmaim.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
private fun InfoDot(info: String) {
    var open by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(18.dp)
            .clickable { open = true },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = "Info",
            tint = Theme.Muted,
            modifier = Modifier.size(14.dp)
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = Theme.Surface,
            titleContentColor = Theme.OnSurface,
            textContentColor = Theme.Muted,
            shape = RoundedCornerShape(4.dp),
            title = { Text("About this setting") },
            text = { Text(info, color = Theme.OnSurface) },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text("Got it", color = Theme.Accent)
                }
            }
        )
    }
}

@Composable
private fun LabelBlock(label: String, info: String, trailing: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.weight(1f)
        )
        trailing()
        Box(Modifier.size(6.dp))
        InfoDot(info)
    }
}

@Composable
fun SliderRow(
    label: String,
    info: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    decimals: Int = 0,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        LabelBlock(label, info) {
            Text(
                text = if (decimals == 0) value.roundToInt().toString()
                else "%.${decimals}f".format(value),
                style = Mono,
                color = Theme.Accent
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Theme.Accent,
                activeTrackColor = Theme.Accent,
                inactiveTrackColor = Theme.Outline
            )
        )
    }
}

@Composable
fun ToggleRow(
    label: String,
    info: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Theme.Background,
                    checkedTrackColor = Theme.Accent,
                    uncheckedThumbColor = Theme.Muted,
                    uncheckedTrackColor = Theme.SurfaceRaised,
                    uncheckedBorderColor = Theme.Outline
                )
            )
            Box(Modifier.size(4.dp))
            InfoDot(info)
        }
    }
}

@Composable
fun ChipRow(
    label: String,
    info: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        LabelBlock(label, info) { Box(Modifier.size(0.dp)) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEachIndexed { index, option ->
                val active = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (active) Theme.Accent else Theme.SurfaceRaised,
                            RoundedCornerShape(2.dp)
                        )
                        .border(
                            1.dp,
                            if (active) Theme.Accent else Theme.Outline,
                            RoundedCornerShape(2.dp)
                        )
                        .clickable { onSelect(index) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Theme.Background else Theme.OnSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = Theme.Accent,
        modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
fun ActionRow(
    label: String,
    info: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.weight(1f)
        )
        InfoDot(info)
        Box(Modifier.size(8.dp))
        Box(
            modifier = Modifier
                .background(Theme.SurfaceRaised, RoundedCornerShape(2.dp))
                .border(1.dp, Theme.Outline, RoundedCornerShape(2.dp))
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(actionLabel, style = MaterialTheme.typography.labelSmall, color = Theme.OnSurface)
        }
    }
}

@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEachIndexed { index, option ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (active) Theme.Accent else Theme.Surface,
                        RoundedCornerShape(2.dp)
                    )
                    .border(
                        1.dp,
                        if (active) Theme.Accent else Theme.Outline,
                        RoundedCornerShape(2.dp)
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) Theme.Background else Theme.Muted
                )
            }
        }
    }
}

@Composable
fun AccordionCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .background(Theme.Surface, RoundedCornerShape(4.dp))
            .border(1.dp, Theme.Outline, RoundedCornerShape(4.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Theme.Accent
                )
                if (!expanded && summary.isNotEmpty()) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Theme.Muted
                    )
                }
            }
            Text(
                if (expanded) "\u2212" else "+",
                color = Theme.Accent,
                style = MaterialTheme.typography.titleMedium
            )
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(bottom = 8.dp)) { content() }
        }
    }
}
