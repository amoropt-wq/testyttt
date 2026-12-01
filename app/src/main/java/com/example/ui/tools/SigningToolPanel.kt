package com.example.ui.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.engine.SigningAlgorithm
import com.example.engine.SigningConfig
import com.example.engine.SigningMode
import com.example.ui.EditorUiState
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle
import kotlin.math.roundToInt

@Composable
fun SigningToolPanel(
    state: EditorUiState,
    onUpdateSigningConfig: ((SigningConfig) -> SigningConfig) -> Unit,
    onGenerateNewKey: () -> Unit,
    onImportKeystore: (Uri, String, String, String) -> Unit
) {
    val config = state.project?.current?.signingConfig ?: return
    val clipboard = LocalClipboardManager.current

    var pendingKeystoreUri by remember { mutableStateOf<Uri?>(null) }

    val keystorePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                pendingKeystoreUri = uri
            }
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = if (config.enabled) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = "Tanda Tangan Aplikasi (APK Signer)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (config.enabled) "Sertakan tanda tangan kriptografi saat ekspor APK" else "Ekspor APK tanpa tanda tangan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = config.enabled,
                        onCheckedChange = { enabled -> onUpdateSigningConfig { it.copy(enabled = enabled) } },
                        modifier = Modifier.testTag("signing_enabled_switch")
                    )
                }
            }
        }

        if (state.isSigningBusy) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        item {
            Text("Mode Keystore", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SigningMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.mode == mode,
                        onClick = { onUpdateSigningConfig { it.copy(mode = mode) } },
                        label = { Text(mode.label) }
                    )
                }
            }
        }

        item {
            Text("Algoritma Kriptografi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SigningAlgorithm.entries.forEach { algo ->
                    FilterChip(
                        selected = config.algorithm == algo,
                        onClick = { onUpdateSigningConfig { it.copy(algorithm = algo) } },
                        label = { Text(algo.label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGenerateNewKey,
                    enabled = !state.isSigningBusy,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("generate_signing_key_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buat Kunci Baru")
                }
                OutlinedButton(
                    onClick = { keystorePickerLauncher.launch(arrayOf("*/*")) },
                    enabled = !state.isSigningBusy,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("import_keystore_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Impor Keystore")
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Identitas Sertifikat X.509", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = config.keyAlias,
                        onValueChange = { alias -> onUpdateSigningConfig { it.copy(keyAlias = alias) } },
                        label = { Text("Key Alias") },
                        singleLine = true,
                        textStyle = MonoCodeStyle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = config.commonName,
                        onValueChange = { cn -> onUpdateSigningConfig { it.copy(commonName = cn) } },
                        label = { Text("Nama Pemilik / Developer (CN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = config.organization,
                            onValueChange = { org -> onUpdateSigningConfig { it.copy(organization = org) } },
                            label = { Text("Organisasi (O)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = config.countryCode,
                            onValueChange = { cc -> onUpdateSigningConfig { it.copy(countryCode = cc.take(2).uppercase()) } },
                            label = { Text("Negara (C)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Masa Berlaku Sertifikat", style = MaterialTheme.typography.labelLarge)
                        Text("${config.validityYears} Tahun", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = config.validityYears.toFloat(),
                        onValueChange = { yrs -> onUpdateSigningConfig { it.copy(validityYears = yrs.roundToInt()) } },
                        valueRange = 1f..50f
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
                    Text("Skema Penandatanganan APK", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    SchemeToggleRow("v1 (JAR Signing / META-INF)", config.v1JarSigning) { v1 ->
                        onUpdateSigningConfig { it.copy(v1JarSigning = v1) }
                    }
                    SchemeToggleRow("v2 (APK Signature Scheme v2)", config.v2SchemeEnabled) { v2 ->
                        onUpdateSigningConfig { it.copy(v2SchemeEnabled = v2) }
                    }
                    SchemeToggleRow("v3 (Key Rotation Support)", config.v3SchemeEnabled) { v3 ->
                        onUpdateSigningConfig { it.copy(v3SchemeEnabled = v3) }
                    }
                }
            }
        }

        if (config.sha256Fingerprint.isNotBlank()) {
            item {
                Surface(
                    color = EmeraldSuccess.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sidik Jari Sertifikat Aktif",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(config.sha256Fingerprint)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Salin SHA-256", tint = EmeraldSuccess)
                            }
                        }
                        Text("SHA-256: ${config.sha256Fingerprint}", style = MonoCodeStyle)
                        Text("SHA-1: ${config.sha1Fingerprint}", style = MonoCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    val uriToImport = pendingKeystoreUri
    if (uriToImport != null) {
        ImportKeystorePasswordDialog(
            defaultAlias = config.keyAlias,
            onDismiss = { pendingKeystoreUri = null },
            onConfirm = { storePass, alias, keyPass ->
                pendingKeystoreUri = null
                onImportKeystore(uriToImport, storePass, alias, keyPass)
            }
        )
    }
}

@Composable
private fun SchemeToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ImportKeystorePasswordDialog(
    defaultAlias: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var storePassword by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf(defaultAlias) }
    var keyPassword by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val cleanDismiss = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = cleanDismiss,
        title = { Text("Buka Keystore (.p12 / .bks / .jks)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = storePassword,
                    onValueChange = { storePassword = it },
                    label = { Text("Password Keystore") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Key Alias") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyPassword,
                    onValueChange = { keyPassword = it },
                    label = { Text("Password Key (opsional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onConfirm(storePassword, alias, keyPassword)
            }) {
                Text("Muat Kunci")
            }
        },
        dismissButton = {
            TextButton(onClick = cleanDismiss) {
                Text("Batal")
            }
        }
    )
}
