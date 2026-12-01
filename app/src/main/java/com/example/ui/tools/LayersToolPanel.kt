package com.example.ui.tools

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ApkLayerEntry
import com.example.engine.LayerCategory
import com.example.ui.EditorUiState
import com.example.ui.theme.MonoCodeStyle

@Composable
fun LayersToolPanel(
    state: EditorUiState,
    onSelectCategory: (LayerCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onInspectLayer: (ApkLayerEntry?) -> Unit,
    onSaveLayerText: (String, String) -> Unit,
    onOpenInCodeEditor: (ApkLayerEntry, Boolean) -> Unit
) {
    val context = LocalContext.current
    val project = state.project ?: return

    val filteredLayers = remember(project.layers, state.layerCategory, state.layerSearchQuery) {
        project.layers.filter { layer ->
            val catMatch = state.layerCategory == LayerCategory.ALL || layer.category == state.layerCategory
            val queryMatch = state.layerSearchQuery.isBlank() ||
                layer.path.contains(state.layerSearchQuery, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!state.apkScanSummary.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = state.apkScanSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        OutlinedTextField(
            value = state.layerSearchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Cari lapisan APK (manifest, dex, res...)") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("layer_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LayerCategory.entries.forEach { cat ->
                FilterChip(
                    selected = state.layerCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredLayers, key = { it.path }) { layer ->
                val icon = when {
                    layer.isImage -> Icons.Filled.Image
                    layer.category == LayerCategory.CODE -> Icons.Filled.Code
                    layer.category == LayerCategory.SIGNATURE -> Icons.Filled.Security
                    else -> Icons.Filled.Description
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onInspectLayer(layer) }
                        .testTag("layer_item_${layer.path}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (layer.isModified) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = layer.path,
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Medium),
                                color = if (layer.isVisible) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = layer.category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "• ${Formatter.formatShortFileSize(context, layer.uncompressedSize.coerceAtLeast(layer.compressedSize))}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (layer.isModified) {
                                    Text(
                                        text = "• DIUBAH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onToggleVisibility(layer.path) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (layer.isVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = "Aktifkan atau sembunyikan lapisan",
                                tint = if (layer.isVisible) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    val inspected = state.inspectedLayer
    if (inspected != null) {
        val isCodeLocked = project.current.protectionConfig.isCodeLocked &&
            (inspected.category == LayerCategory.CODE ||
                inspected.path.endsWith(".kt") ||
                inspected.path.endsWith(".java") ||
                inspected.path.endsWith(".smali"))
        var selectedInspectorTab by remember(inspected.path) { mutableStateOf(0) }
        var editableText by remember(inspected.path) {
            mutableStateOf(
                if (isCodeLocked) {
                    "// [BRANKAS AES-256-GCM TERKUNCI]\n// Kode berkas ini disembunyikan agar tidak dapat dibaca atau diubah."
                } else {
                    project.current.modifiedFileOverrides[inspected.path]
                        ?: inspected.previewContent
                        ?: "// Lapisan biner (${inspected.path})\n// Ukuran: ${inspected.uncompressedSize} byte"
                }
            )
        }
        val isEditableText = !isCodeLocked && (
            inspected.path.endsWith(".xml") ||
                inspected.path.endsWith(".json") ||
                inspected.path.endsWith(".txt") ||
                inspected.path.endsWith(".properties") ||
                inspected.path.endsWith(".kt") ||
                inspected.path.endsWith(".java") ||
                inspected.path.endsWith(".smali")
            )
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val closeInspector = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onInspectLayer(null)
        }
        val explanation = state.layerExplanation

        AlertDialog(
            onDismissRequest = closeInspector,
            title = {
                Column {
                    Text(
                        text = inspected.path.substringAfterLast('/'),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = inspected.path,
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isCodeLocked && !inspected.isImage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onOpenInCodeEditor(inspected, false)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("layer_open_edit_code_btn")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Edit Kode", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onOpenInCodeEditor(inspected, true)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("layer_open_view_code_btn")
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Lihat Kode", maxLines = 1)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedInspectorTab == 0,
                            onClick = { selectedInspectorTab = 0 },
                            label = { Text("Penjelasan Fungsi") },
                            modifier = Modifier.testTag("layer_tab_explain")
                        )
                        FilterChip(
                            selected = selectedInspectorTab == 1,
                            onClick = { selectedInspectorTab = 1 },
                            label = { Text(if (isCodeLocked) "Terkunci" else "Isi Kode") },
                            modifier = Modifier.testTag("layer_tab_source")
                        )
                    }

                    if (selectedInspectorTab == 0 && explanation != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${explanation.title} • ${explanation.roleBadge}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = explanation.purposeSummary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            if (explanation.detectedSymbols.isNotEmpty()) {
                                Text(
                                    text = "Simbol & Komponen Terdeteksi",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                explanation.detectedSymbols.forEach { sym ->
                                    Text(
                                        text = "• $sym",
                                        style = MonoCodeStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (explanation.lineBreakdown.isNotEmpty()) {
                                Text(
                                    text = "Penjelasan Bagian Kode",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                explanation.lineBreakdown.forEach { item ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = item.construct,
                                                style = MonoCodeStyle,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = item.meaning,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (isCodeLocked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "Berkas dilindungi Brankas AES-256-GCM.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        OutlinedTextField(
                            value = editableText,
                            onValueChange = { if (isEditableText) editableText = it },
                            readOnly = !isEditableText,
                            textStyle = MonoCodeStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                        )
                    }
                }
            },
            confirmButton = {
                if (isEditableText && selectedInspectorTab == 1) {
                    Button(onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onSaveLayerText(inspected.path, editableText)
                        onInspectLayer(null)
                    }) {
                        Text("Simpan Lapisan")
                    }
                } else {
                    TextButton(onClick = closeInspector) {
                        Text("Tutup")
                    }
                }
            },
            dismissButton = {
                if (isEditableText && selectedInspectorTab == 1) {
                    TextButton(onClick = closeInspector) {
                        Text("Batal")
                    }
                }
            }
        )
    }
}
