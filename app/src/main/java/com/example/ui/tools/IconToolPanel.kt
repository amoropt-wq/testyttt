package com.example.ui.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.IconMaskShape
import com.example.engine.IconOverlayBadge
import com.example.engine.IconRenderer
import com.example.ui.EditorUiState
import com.example.ui.theme.MonoCodeStyle
import kotlin.math.roundToInt

private val IconBgColors = listOf(
    0xFF0F172A, 0xFF1E1B4B, 0xFF083344, 0xFF431407,
    0xFF064E3B, 0xFF4C0519, 0xFFF8FAFC
)

@Composable
fun IconToolPanel(
    state: EditorUiState,
    onPickCustomImage: (android.net.Uri) -> Unit,
    onResetIcon: () -> Unit,
    onUpdateIconStyle: (
        maskShape: IconMaskShape?,
        scale: Float?,
        paddingDp: Float?,
        bgColor: Long?,
        badge: IconOverlayBadge?
    ) -> Unit
) {
    val project = state.project ?: return
    val snap = project.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) onPickCustomImage(uri)
        }
    )

    val previewBitmap = remember(
        snap.appName,
        snap.primaryColor,
        snap.secondaryColor,
        snap.accentColor,
        snap.iconBgColor,
        snap.iconMaskShape,
        snap.iconScale,
        snap.iconPaddingDp,
        snap.iconBadge,
        snap.customIconPath,
        project.originalIconPath
    ) {
        IconRenderer.renderProjectIconBitmap(snap, project.originalIconPath, sizePx = 220)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Pratinjau studio ikon adaptif",
                        modifier = Modifier.size(76.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("pick_icon_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(id = R.string.action_pick_icon))
                        }
                        OutlinedButton(
                            onClick = onResetIcon,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("reset_icon_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(id = R.string.action_reset_icon))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Bentuk Masker Adaptif",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconMaskShape.entries.forEach { shape ->
                    FilterChip(
                        selected = snap.iconMaskShape == shape,
                        onClick = { onUpdateIconStyle(shape, null, null, null, null) },
                        label = { Text(shape.label) },
                        modifier = Modifier.testTag("icon_mask_${shape.name}")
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
                        Text("Skala Lapisan Depan", style = MaterialTheme.typography.labelLarge)
                        Text("${(snap.iconScale * 100).roundToInt()}%", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = snap.iconScale,
                        onValueChange = { onUpdateIconStyle(null, it, null, null, null) },
                        valueRange = 0.65f..1.25f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Jarak Aman (Padding)", style = MaterialTheme.typography.labelLarge)
                        Text("${snap.iconPaddingDp.roundToInt()} dp", style = MonoCodeStyle, color = MaterialTheme.colorScheme.secondary)
                    }
                    Slider(
                        value = snap.iconPaddingDp,
                        onValueChange = { onUpdateIconStyle(null, null, it, null, null) },
                        valueRange = 0f..16f
                    )
                }
            }
        }

        item {
            Text(
                text = "Latar Gradien Ikon",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconBgColors.forEach { hex ->
                    val active = snap.iconBgColor == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (active) 3.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { onUpdateIconStyle(null, null, null, hex, null) }
                    )
                }
            }
        }

        item {
            Text(
                text = "Lencana Sudut (Stamp Badge)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconOverlayBadge.entries.forEach { badge ->
                    FilterChip(
                        selected = snap.iconBadge == badge,
                        onClick = { onUpdateIconStyle(null, null, null, null, badge) },
                        label = { Text(badge.label) }
                    )
                }
            }
        }
    }
}
