package com.example.ui.tools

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.engine.CodeProtectionEngine
import com.example.engine.ProtectionConfig
import com.example.ui.EditorUiState
import com.example.ui.theme.AmberPrism
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle
import kotlin.math.roundToInt

@Composable
fun ShieldToolPanel(
    state: EditorUiState,
    onUpdateProtection: ((ProtectionConfig) -> ProtectionConfig) -> Unit,
    onApplyPreset: (Boolean) -> Unit,
    onLockVault: (String) -> Unit,
    onUnlockVault: (String) -> Unit
) {
    val project = state.project ?: return
    val cfg = project.current.protectionConfig
    val score = cfg.protectionScorePercent
    val previewBundle = remember(project, cfg) {
        if (cfg.isCodeLocked) null else CodeProtectionEngine.buildProtectedBundle(project)
    }

    var showLockDialog by remember { mutableStateOf(false) }
    var showUnlockDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Strength Meter & Presets
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = if (score >= 80) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Perisai Kode Multi-Lapis",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${cfg.activeLayerCount} / 6 mekanisme proteksi aktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "$score%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (score >= 80) EmeraldSuccess else MaterialTheme.colorScheme.primary
                        )
                    }

                    LinearProgressIndicator(
                        progress = { score / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = if (score >= 80) EmeraldSuccess else MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onApplyPreset(true) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("shield_preset_max"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Mode Maksimal")
                        }
                        OutlinedButton(
                            onClick = { onApplyPreset(false) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("shield_preset_standard"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Standar ProGuard")
                        }
                    }
                }
            }
        }

        // AES-256-GCM Source Code Vault Lock Card
        item {
            Surface(
                color = if (cfg.isCodeLocked) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (cfg.isCodeLocked) Icons.Filled.Lock else Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = if (cfg.isCodeLocked) EmeraldSuccess else AmberPrism
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Brankas Sembunyikan Kode (AES-256-GCM)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (cfg.isCodeLocked) {
                                    "Kode Kotlin/Java/Smali disembunyikan & dienkripsi dengan PBKDF2-HMAC-SHA256. Tidak bisa dilihat atau diedit orang lain."
                                } else {
                                    "Sembunyikan seluruh kode sumber dengan sandi agar tidak dapat dibuka, disalin, atau diubah pihak lain."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (cfg.isCodeLocked) {
                        Button(
                            onClick = { showUnlockDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("shield_unlock_vault_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buka Kunci Brankas Kode")
                        }
                    } else {
                        Button(
                            onClick = { showLockDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("shield_lock_vault_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sembunyikan & Kunci Kode Sekarang")
                        }
                    }
                }
            }
        }

        // 5 Hardening Layers
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Lapisan Anti-Dekompilasi & Hardening",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    ShieldToggleRow(
                        title = "Enkripsi String AES-256-GCM",
                        subtitle = "Ubah teks & konstanta menjadi payload terenkripsi in-memory",
                        checked = cfg.encryptStringsAesGcm,
                        testTag = "shield_toggle_aes",
                        onToggle = { v -> onUpdateProtection { it.copy(encryptStringsAesGcm = v) } }
                    )
                    ShieldToggleRow(
                        title = "Acak Simbol & R8/ProGuard",
                        subtitle = "Ganti nama kelas & fungsi menjadi simbol O0o1l acak",
                        checked = cfg.obfuscateIdentifiers,
                        testTag = "shield_toggle_obfuscate",
                        onToggle = { v -> onUpdateProtection { it.copy(obfuscateIdentifiers = v) } }
                    )
                    ShieldToggleRow(
                        title = "Perataan Alur Kontrol (Control-Flow)",
                        subtitle = "Sisipkan state-machine & predikat opak agar sulit dibaca JADX",
                        checked = cfg.flattenControlFlow,
                        testTag = "shield_toggle_cff",
                        onToggle = { v -> onUpdateProtection { it.copy(flattenControlFlow = v) } }
                    )
                    ShieldToggleRow(
                        title = "Segel Anti-Tamper SHA-256",
                        subtitle = "Deteksi modifikasi sertifikat APK dan repackaging ilegal",
                        checked = cfg.antiTamperSeal,
                        testTag = "shield_toggle_tamper",
                        onToggle = { v -> onUpdateProtection { it.copy(antiTamperSeal = v) } }
                    )
                    ShieldToggleRow(
                        title = "Hapus Metadata & Nomor Baris (.source/.line)",
                        subtitle = "Hilangkan komentar, SourceFile, dan LineNumberTable",
                        checked = cfg.stripDebugInfo,
                        testTag = "shield_toggle_strip",
                        onToggle = { v -> onUpdateProtection { it.copy(stripDebugInfo = v) } }
                    )

                    Text(
                        text = "Intensitas Obfuskasi R8: Level ${cfg.obfuscationStrength}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = cfg.obfuscationStrength.toFloat(),
                        onValueChange = { raw ->
                            onUpdateProtection { it.copy(obfuscationStrength = raw.roundToInt().coerceIn(1, 3)) }
                        },
                        valueRange = 1f..3f,
                        steps = 1
                    )
                }
            }
        }

        // Live Hardened Output Preview
        if (previewBundle != null && cfg.activeLayerCount > 0) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Pratinjau Output Terproteksi (Disertakan Saat Ekspor)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = previewBundle.obfuscatedKotlin.take(650),
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = previewBundle.proguardRules,
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showLockDialog) {
        VaultPassphraseDialog(
            isUnlock = false,
            onDismiss = { showLockDialog = false },
            onConfirm = { pass ->
                showLockDialog = false
                onLockVault(pass)
            }
        )
    }

    if (showUnlockDialog) {
        VaultPassphraseDialog(
            isUnlock = true,
            onDismiss = { showUnlockDialog = false },
            onConfirm = { pass ->
                showUnlockDialog = false
                onUnlockVault(pass)
            }
        )
    }
}

@Composable
private fun ShieldToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun VaultPassphraseDialog(
    isUnlock: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val dismissClean = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = dismissClean,
        title = {
            Text(
                text = if (isUnlock) "Buka Kunci Brankas AES-256" else "Sembunyikan & Kunci Kode",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isUnlock) {
                        "Masukkan kata sandi brankas untuk mendekripsi kembali kode sumber."
                    } else {
                        "Buat kata sandi minimal 4 karakter. Kode akan dienkripsi AES-256-GCM dan disembunyikan dari editor."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Kata Sandi / PIN Brankas") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_passphrase_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onConfirm(passphrase)
                },
                enabled = passphrase.length >= 4,
                modifier = Modifier.testTag("vault_confirm_button")
            ) {
                Text(if (isUnlock) "Buka Kunci" else "Kunci & Sembunyikan")
            }
        },
        dismissButton = {
            TextButton(onClick = dismissClean) {
                Text("Batal")
            }
        }
    )
}
