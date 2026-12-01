package com.example.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.PermissionRisk
import com.example.ui.EditorUiState
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RoseDanger
import kotlin.math.roundToInt

@Composable
fun AdjustToolPanel(
    state: EditorUiState,
    onUpdateIdentity: (
        appName: String?,
        packageName: String?,
        versionName: String?,
        versionCode: Int?,
        minSdk: Int?,
        targetSdk: Int?
    ) -> Unit,
    onTogglePermission: (String) -> Unit
) {
    val snap = state.project?.current ?: return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Identitas & Manifest APK",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            OutlinedTextField(
                value = snap.appName,
                onValueChange = { onUpdateIdentity(it, null, null, null, null, null) },
                label = { Text("Nama Aplikasi (app_name)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("adjust_app_name_input")
            )
        }

        item {
            OutlinedTextField(
                value = snap.packageName,
                onValueChange = { onUpdateIdentity(null, it, null, null, null, null) },
                label = { Text("Package Name (applicationId)") },
                singleLine = true,
                textStyle = MonoCodeStyle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("adjust_package_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = snap.versionName,
                    onValueChange = { onUpdateIdentity(null, null, it, null, null, null) },
                    label = { Text("Versi") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = snap.versionCode.toString(),
                    onValueChange = { txt ->
                        val parsed = txt.filter { it.isDigit() }.toIntOrNull()
                        if (parsed != null) onUpdateIdentity(null, null, null, parsed, null, null)
                    },
                    label = { Text("Version Code") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Photo-editor style SDK sliders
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
                        Text("Min SDK", style = MaterialTheme.typography.labelLarge)
                        Text("API ${snap.minSdk}", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = snap.minSdk.toFloat(),
                        onValueChange = { onUpdateIdentity(null, null, null, null, it.roundToInt(), null) },
                        valueRange = 21f..35f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Target SDK", style = MaterialTheme.typography.labelLarge)
                        Text("API ${snap.targetSdk}", style = MonoCodeStyle, color = MaterialTheme.colorScheme.secondary)
                    }
                    Slider(
                        value = snap.targetSdk.toFloat(),
                        onValueChange = { onUpdateIdentity(null, null, null, null, null, it.roundToInt()) },
                        valueRange = 28f..36f
                    )
                }
            }
        }

        item {
            Text(
                text = "Matriks Izin (Uses-Permission)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(snap.permissions, key = { it.permissionName }) { perm ->
            val riskColor = when (perm.risk) {
                PermissionRisk.NORMAL -> EmeraldSuccess
                PermissionRisk.SENSITIVE -> MaterialTheme.colorScheme.secondary
                PermissionRisk.RESTRICTED -> RoseDanger
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = perm.shortTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = riskColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = perm.risk.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = riskColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = perm.permissionName,
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = perm.isEnabled,
                        onCheckedChange = { onTogglePermission(perm.permissionName) },
                        modifier = Modifier.testTag("perm_switch_${perm.shortTitle}")
                    )
                }
            }
        }
    }
}
