package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.PresetLutCatalog
import com.example.engine.ThemePresetLut
import com.example.ui.EditorUiState
import com.example.ui.theme.MonoCodeStyle
import kotlin.math.roundToInt

private val SwatchPalette = listOf(
    0xFF22D3EE, 0xFF0284C7, 0xFF6366F1, 0xFFE879F9,
    0xFFF43F5E, 0xFFFB923C, 0xFFFACC15, 0xFF10B981
)

@Composable
fun ColorToolPanel(
    state: EditorUiState,
    onApplyPreset: (ThemePresetLut) -> Unit,
    onUpdateGrading: (
        primaryColor: Long?,
        secondaryColor: Long?,
        accentColor: Long?,
        cornerRadiusDp: Float?,
        hueShift: Float?,
        saturation: Float?
    ) -> Unit
) {
    val snap = state.project?.current ?: return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Preset LUT Tema (1-Ketuk)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PresetLutCatalog.presets.forEach { lut ->
                    val isSelected = snap.primaryColor == lut.primaryHex && snap.secondaryColor == lut.secondaryHex
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(126.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onApplyPreset(lut) }
                            .testTag("lut_preset_${lut.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .size(width = 100.dp, height = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(lut.primaryHex), Color(lut.secondaryHex), Color(lut.accentHex))
                                        )
                                    )
                            )
                            Text(
                                text = lut.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ColorSwatchRow(
                        label = "Warna Utama (Primary)",
                        selectedHex = snap.primaryColor,
                        onSelect = { onUpdateGrading(it, null, null, null, null, null) }
                    )
                    ColorSwatchRow(
                        label = "Warna Aksi (Secondary)",
                        selectedHex = snap.secondaryColor,
                        onSelect = { onUpdateGrading(null, it, null, null, null, null) }
                    )
                    ColorSwatchRow(
                        label = "Aksen Sorotan (Accent)",
                        selectedHex = snap.accentColor,
                        onSelect = { onUpdateGrading(null, null, it, null, null, null) }
                    )
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Kelengkungan Sudut UI", style = MaterialTheme.typography.labelLarge)
                        Text("${snap.cornerRadiusDp.roundToInt()} dp", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = snap.cornerRadiusDp,
                        onValueChange = { onUpdateGrading(null, null, null, it, null, null) },
                        valueRange = 4f..28f,
                        modifier = Modifier.testTag("corner_radius_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Saturasi Palet", style = MaterialTheme.typography.labelLarge)
                        Text("${(snap.saturation * 100).roundToInt()}%", style = MonoCodeStyle, color = MaterialTheme.colorScheme.secondary)
                    }
                    Slider(
                        value = snap.saturation,
                        onValueChange = { onUpdateGrading(null, null, null, null, null, it) },
                        valueRange = 0.4f..1.4f
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            Text(
                text = "#${selectedHex.toUInt().toString(16).uppercase().takeLast(6)}",
                style = MonoCodeStyle,
                color = Color(selectedHex)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SwatchPalette.forEach { hex ->
                val active = hex == selectedHex
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (active) 3.dp else 1.dp,
                            color = if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}
