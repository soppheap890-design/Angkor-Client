package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LauncherSettings
import com.example.data.local.TouchButtonEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.InputEventRecord
import kotlin.math.roundToInt

@Composable
fun TouchControlsEditorScreen(
    buttons: List<TouchButtonEntity>,
    settings: LauncherSettings,
    detectedKeyboards: Int,
    detectedControllers: Int,
    lastInputEvent: InputEventRecord?,
    onScanDevices: () -> Unit,
    onSaveButton: (TouchButtonEntity) -> Unit,
    onResetLayout: () -> Unit,
    onToggleControlsEnabled: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    var selectedId by remember { mutableStateOf(buttons.firstOrNull()?.id) }
    val selected = buttons.firstOrNull { it.id == selectedId }

    BackHandler { onBack() }
    LaunchedEffect(Unit) { onScanDevices() }

    Column(modifier = modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("TOUCH CONTROLS STUDIO", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Drag buttons to reposition • Saved automatically", style = MaterialTheme.typography.labelSmall, color = c.neonAccent)
                }
            }
            IconButton(onClick = onResetLayout) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset layout", tint = c.neonAccent)
            }
        }

        // Hardware Input Detection Bar
        GlassCard(contentPadding = PaddingValues(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(text = "KB: $detectedKeyboards", color = if (detectedKeyboards > 0) c.success else TextSecondary, icon = Icons.Rounded.Keyboard)
                    StatusPill(text = "PAD: $detectedControllers", color = if (detectedControllers > 0) c.success else TextSecondary, icon = Icons.Rounded.SportsEsports)
                }
                Text(
                    lastInputEvent?.let { "${it.source}: ${it.label}" } ?: "Press key/pad to test",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
                    color = c.neonAccent
                )
            }
        }

        // Interactive Canvas Preview
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF030710))
                .border(BorderStroke(1.2.dp, c.borderGlow), RoundedCornerShape(20.dp))
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            // Subtle alignment grid lines
            Text(
                "GAMEPLAY TOUCH OVERLAY PREVIEW",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.22f),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
            )

            buttons.forEach { btn ->
                val isSel = btn.id == selectedId
                val wDp = if (btn.id == "hotbar") btn.sizeDp.dp else btn.sizeDp.dp
                val hDp = if (btn.id == "hotbar") 40.dp else btn.sizeDp.dp
                val wPx = with(density) { wDp.toPx() }
                val hPx = with(density) { hDp.toPx() }

                val posX = (btn.xFraction * widthPx - wPx / 2f).coerceIn(0f, (widthPx - wPx).coerceAtLeast(0f))
                val posY = (btn.yFraction * heightPx - hPx / 2f).coerceIn(0f, (heightPx - hPx).coerceAtLeast(0f))

                var dragX by remember(btn.id, btn.xFraction) { mutableStateOf(posX) }
                var dragY by remember(btn.id, btn.yFraction) { mutableStateOf(posY) }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                        .size(width = wDp, height = hDp)
                        .alpha(if (btn.enabled) btn.opacity else 0.25f)
                        .clip(if (btn.id == "hotbar") RoundedCornerShape(10.dp) else CircleShape)
                        .background(
                            if (isSel) c.primaryGlow.copy(alpha = 0.45f)
                            else Color(0xAA0C1C38)
                        )
                        .border(
                            BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) c.neonAccent else Color.White.copy(alpha = 0.4f)),
                            if (btn.id == "hotbar") RoundedCornerShape(10.dp) else CircleShape
                        )
                        .clickable { selectedId = btn.id }
                        .pointerInput(btn.id, widthPx, heightPx) {
                            detectDragGestures(
                                onDragStart = { selectedId = btn.id },
                                onDragEnd = {
                                    val fracX = ((dragX + wPx / 2f) / widthPx).coerceIn(0.06f, 0.94f)
                                    val fracY = ((dragY + hPx / 2f) / heightPx).coerceIn(0.08f, 0.92f)
                                    onSaveButton(btn.copy(xFraction = fracX, yFraction = fracY))
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragX = (dragX + dragAmount.x).coerceIn(0f, (widthPx - wPx).coerceAtLeast(0f))
                                    dragY = (dragY + dragAmount.y).coerceIn(0f, (heightPx - hPx).coerceAtLeast(0f))
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            btn.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (btn.id == "hotbar") 10.sp else 9.sp
                            ),
                            color = TextPrimary
                        )
                        Text(
                            btn.keyCode,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = c.neonAccent
                        )
                    }
                }
            }
        }

        // Selected Control Inspector
        GlassCard(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    selected?.let { "EDITING: ${it.label} (${it.keyCode})" } ?: "Tap a button to customize",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.neonAccent
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Overlay", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(Modifier.width(6.dp))
                    Switch(
                        checked = settings.touchControlsEnabled,
                        onCheckedChange = onToggleControlsEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = c.primaryGlow)
                    )
                }
            }
            selected?.let { btn ->
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Button Enabled", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Switch(
                        checked = btn.enabled,
                        onCheckedChange = { onSaveButton(btn.copy(enabled = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = c.neonAccent)
                    )
                }
                Text("Size: ${btn.sizeDp.roundToInt()} dp", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Slider(
                    value = btn.sizeDp,
                    onValueChange = { onSaveButton(btn.copy(sizeDp = it)) },
                    valueRange = if (btn.id == "hotbar") 140f..260f else 42f..120f,
                    colors = SliderDefaults.colors(thumbColor = c.neonAccent, activeTrackColor = c.primaryGlow)
                )
                Text("Opacity: ${(btn.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Slider(
                    value = btn.opacity,
                    onValueChange = { onSaveButton(btn.copy(opacity = it)) },
                    valueRange = 0.25f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = c.neonAccent, activeTrackColor = c.primaryGlow)
                )
            }
            Text("Look Sensitivity: ${"%.2f".format(settings.touchSensitivity)}x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Slider(
                value = settings.touchSensitivity,
                onValueChange = onSensitivityChange,
                valueRange = 0.3f..2.5f,
                colors = SliderDefaults.colors(thumbColor = c.neonAccent, activeTrackColor = c.primaryGlow)
            )
        }
    }
}
