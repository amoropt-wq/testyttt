package com.example.ui.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.OfflineTranslatorEngine
import com.example.ui.EditorUiState
import com.example.ui.theme.MonoCodeStyle

@Composable
fun TranslateToolPanel(
    state: EditorUiState,
    onSelectLocale: (String) -> Unit,
    onAutoTranslateAll: () -> Unit,
    onTogglePreviewTranslated: () -> Unit,
    onSearchChange: (String) -> Unit,
    onUpdateString: (String, String) -> Unit
) {
    val snap = state.project?.current ?: return
    val filteredStrings = remember(snap.strings, state.stringSearchQuery) {
        snap.strings.filter {
            state.stringSearchQuery.isBlank() ||
                it.key.contains(state.stringSearchQuery, ignoreCase = true) ||
                it.originalValue.contains(state.stringSearchQuery, ignoreCase = true) ||
                it.translatedValue.contains(state.stringSearchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Target locale selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OfflineTranslatorEngine.supportedLocales.forEach { loc ->
                FilterChip(
                    selected = snap.targetLocale == loc.code,
                    onClick = { onSelectLocale(loc.code) },
                    label = { Text("${loc.code.uppercase()} • ${loc.label}") },
                    modifier = Modifier.testTag("locale_chip_${loc.code}")
                )
            }
        }

        // Action row: Auto translate + live canvas preview switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onAutoTranslateAll,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("auto_translate_all_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(id = R.string.action_translate_all))
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Pratinjau", style = MaterialTheme.typography.labelMedium)
                    Switch(
                        checked = state.previewTranslatedStrings,
                        onCheckedChange = { onTogglePreviewTranslated() }
                    )
                }
            }
        }

        OutlinedTextField(
            value = state.stringSearchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Cari string XML / kunci resource...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredStrings, key = { it.key }) { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.key,
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (item.isModified) "DITERJEMAHKAN" else item.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isModified) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Asli: ${item.originalValue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = item.translatedValue,
                            onValueChange = { onUpdateString(item.key, it) },
                            label = { Text("Teks (${snap.targetLocale.uppercase()})") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("translate_input_${item.key}")
                        )
                    }
                }
            }
        }
    }
}
