package com.example.ui.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ButtonActionStep
import com.example.engine.CanvasPreviewMode
import com.example.engine.CodeLanguage
import com.example.engine.ColorRuleTarget
import com.example.engine.InputFieldRole
import com.example.engine.OverlayConfig
import com.example.engine.ReturnRuleType
import com.example.engine.StringRuleType
import com.example.ui.EditorUiState
import com.example.ui.theme.AmberPrism
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle

@Composable
fun CodeToolPanel(
    state: EditorUiState,
    onSelectLanguage: (CodeLanguage) -> Unit,
    onCodeChange: (String) -> Unit,
    onSelectOpenedFile: (String?) -> Unit,
    onCloseOpenedFile: (String) -> Unit,
    onEnableEditOpenedFile: () -> Unit,
    onSaveFile: () -> Unit,
    onSyncToVisual: () -> Unit,
    onRegenerateFromVisual: () -> Unit,
    onToggleLiveSync: () -> Unit,
    onOpenCodeToVisualView: () -> Unit,
    onInsertButtonWithAction: (String, List<ButtonActionStep>, OverlayConfig?) -> Unit,
    onInsertInputWithRole: (String, InputFieldRole, List<ButtonActionStep>, OverlayConfig?) -> Unit,
    onInsertStringRule: (String, String, StringRuleType, ButtonActionStep?, Boolean, Boolean) -> Unit,
    onInsertColorRule: (String, String, ColorRuleTarget, ButtonActionStep?, Boolean) -> Unit,
    onInsertReturnRule: (String, ReturnRuleType, String, String, ButtonActionStep?) -> Unit,
    onExplainCode: () -> Unit,
    onDismissCodeExplanation: () -> Unit,
    onLockVault: (String) -> Unit,
    onUnlockVault: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val lang = state.selectedCodeLanguage
    val isLocked = state.project?.current?.protectionConfig?.isCodeLocked == true

    var showButtonActionBuilder by remember { mutableStateOf(false) }
    var showInputActionBuilder by remember { mutableStateOf(false) }
    var showStringRuleBuilder by remember { mutableStateOf(false) }
    var showColorRuleBuilder by remember { mutableStateOf(false) }
    var showReturnRuleBuilder by remember { mutableStateOf(false) }
    var showVaultDialog by remember { mutableStateOf(false) }

    val activeOpenedFile = state.openedFiles.firstOrNull { it.path == state.activeOpenedFilePath }
    val isReadOnlyFile = activeOpenedFile?.isReadOnly == true

    if (isLocked) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Kode Terkunci",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Kode Disembunyikan (AES-256-GCM)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Semua sumber Kotlin, Java, dan Smali dikunci di Brankas terenkripsi agar tidak bisa dilihat, disalin, atau diedit orang lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showVaultDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("code_unlock_vault_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Kunci untuk Mengedit")
                    }
                }
            }
        }
        if (showVaultDialog) {
            VaultPassphraseDialog(
                isUnlock = true,
                onDismiss = { showVaultDialog = false },
                onConfirm = { pass ->
                    showVaultDialog = false
                    onUnlockVault(pass)
                }
            )
        }
        return
    }

    val widgetSnippets = when (lang) {
        CodeLanguage.KOTLIN_COMPOSE -> listOf(
            "+ Teks" to "Text(\"Info Tambahan\")",
            "+ Saklar" to "Switch(checked = true, onCheckedChange = {})",
            "+ Kartu" to "Card { Text(\"Kartu Fitur\") }"
        )
        CodeLanguage.JAVA_ANDROID -> listOf(
            "+ TextView" to "labelStatus.setText(\"Siap Digunakan\");"
        )
        CodeLanguage.SMALI -> emptyList()
        CodeLanguage.XML_LAYOUT -> listOf(
            "+ TextView" to "<TextView android:text=\"Judul Bagian\" />",
            "+ Switch" to "<Switch android:text=\"Notifikasi\" android:checked=\"true\" />"
        )
        CodeLanguage.GRADLE_KTS -> listOf(
            "+ Compose" to "implementation(\"androidx.compose.material3:material3\")",
            "+ MinSDK" to "minSdk = 24"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Opened APK File Tabs (e.g., classes.dex, AndroidManifest.xml) + MainActivity
        if (state.openedFiles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = state.activeOpenedFilePath == null,
                    onClick = { onSelectOpenedFile(null) },
                    label = { Text("MainActivity.${lang.extension}") },
                    modifier = Modifier.testTag("opened_file_main_tab")
                )
                state.openedFiles.forEach { file ->
                    val isSelected = state.activeOpenedFilePath == file.path
                    val dirtyMark = if (file.isDirty) " •" else ""
                    val modeTag = if (file.isReadOnly) " (Lihat)" else ""
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectOpenedFile(file.path) },
                        label = { Text("${file.title}$modeTag$dirtyMark") },
                        trailingIcon = {
                            IconButton(
                                onClick = { onCloseOpenedFile(file.path) },
                                modifier = Modifier.size(18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Tutup file ${file.title}",
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        },
                        modifier = Modifier.testTag("opened_file_tab_${file.title}")
                    )
                }
            }
        }

        // Language tabs: Kotlin, Java, Smali, XML, Gradle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CodeLanguage.entries.forEach { item ->
                FilterChip(
                    selected = lang == item && activeOpenedFile == null,
                    onClick = { onSelectLanguage(item) },
                    label = { Text("${item.label} (.${item.extension})") },
                    modifier = Modifier.testTag("code_lang_${item.name}")
                )
            }
        }

        // Live Code -> Visual Status, Explainer & Vault Lock Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.liveCodeSyncEnabled,
                onClick = onToggleLiveSync,
                leadingIcon = {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                    Text(if (state.liveCodeSyncEnabled) "Live Kode → Visual ON" else "Live Sync OFF")
                },
                modifier = Modifier.testTag("toggle_live_code_sync")
            )
            FilterChip(
                selected = state.canvasPreviewMode == CanvasPreviewMode.CODE_TO_VISUAL,
                onClick = onOpenCodeToVisualView,
                leadingIcon = {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                    Text("View Visual (${state.parsedCodeUiNodes.size})")
                },
                modifier = Modifier.testTag("open_code_to_visual_view")
            )
            AssistChip(
                onClick = onExplainCode,
                leadingIcon = {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Jelaskan Kode") },
                modifier = Modifier.testTag("explain_current_code_chip")
            )
            AssistChip(
                onClick = { showVaultDialog = true },
                leadingIcon = {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Sembunyikan") },
                modifier = Modifier.testTag("code_lock_vault_chip")
            )
        }

        // File Save + Visual <-> Code Bidirectional Sync Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onSaveFile,
                enabled = !isReadOnlyFile,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("save_code_file_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Simpan File", maxLines = 1)
            }
            if (activeOpenedFile == null) {
                OutlinedButton(
                    onClick = onSyncToVisual,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("sync_code_to_visual_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Ke Visual", maxLines = 1)
                }
                IconButton(
                    onClick = onRegenerateFromVisual,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_code_from_visual_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang dari Visual")
                }
            } else if (isReadOnlyFile) {
                OutlinedButton(
                    onClick = onEnableEditOpenedFile,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("enable_edit_opened_file_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Aktifkan Edit", maxLines = 1)
                }
            }
            IconButton(
                onClick = { clipboard.setText(AnnotatedString(state.codeEditorText)) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Salin kode")
            }
        }

        // Quick Widget + Button/Input/String/Color/Return Rule Builders
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistChip(
                onClick = { showButtonActionBuilder = true },
                label = {
                    Text("+ Tombol & Aksi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                },
                modifier = Modifier.testTag("add_button_action_chip")
            )
            AssistChip(
                onClick = { showInputActionBuilder = true },
                label = {
                    Text("+ Input & Fungsi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                },
                modifier = Modifier.testTag("add_input_action_chip")
            )
            AssistChip(
                onClick = { showStringRuleBuilder = true },
                label = {
                    Text("+ String & Aturan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                },
                modifier = Modifier.testTag("add_string_rule_chip")
            )
            AssistChip(
                onClick = { showColorRuleBuilder = true },
                label = {
                    Text("+ Warna & Aturan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                },
                modifier = Modifier.testTag("add_color_rule_chip")
            )
            AssistChip(
                onClick = { showReturnRuleBuilder = true },
                label = {
                    Text("+ Return & Aturan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                },
                modifier = Modifier.testTag("add_return_rule_chip")
            )
            widgetSnippets.forEach { (chipLabel, snippet) ->
                AssistChip(
                    onClick = {
                        if (isReadOnlyFile) onEnableEditOpenedFile()
                        onCodeChange(state.codeEditorText + "\n" + snippet)
                    },
                    label = {
                        Text(text = chipLabel, style = MaterialTheme.typography.labelMedium)
                    }
                )
            }
        }

        // Monospace Code Editor Surface
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp)
            ) {
                val lineCount = state.codeEditorText.count { it == '\n' } + 1
                val activeFileName = activeOpenedFile?.path ?: "MainActivity.${lang.extension}"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$activeFileName • $lineCount baris",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when {
                            isReadOnlyFile -> "MODE LIHAT (BACA SAJA)"
                            state.isCodeDirty -> "BELUM DISIMPAN"
                            else -> "TERSIMPAN"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isReadOnlyFile -> AmberPrism
                            state.isCodeDirty -> MaterialTheme.colorScheme.secondary
                            else -> EmeraldSuccess
                        }
                    )
                }
                OutlinedTextField(
                    value = state.codeEditorText,
                    onValueChange = onCodeChange,
                    readOnly = isReadOnlyFile,
                    textStyle = MonoCodeStyle,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_editor_textfield")
                )
            }
        }
    }

    val currentOverlay = state.project?.current?.overlayConfig ?: OverlayConfig()

    if (showButtonActionBuilder) {
        ButtonActionBuilderDialog(
            currentOverlay = currentOverlay,
            onDismiss = { showButtonActionBuilder = false },
            onInsert = { label, actions, overlayOverride ->
                showButtonActionBuilder = false
                onInsertButtonWithAction(label, actions, overlayOverride)
            }
        )
    }

    if (showInputActionBuilder) {
        InputActionBuilderDialog(
            currentOverlay = currentOverlay,
            onDismiss = { showInputActionBuilder = false },
            onInsert = { label, role, actions, overlayOverride ->
                showInputActionBuilder = false
                onInsertInputWithRole(label, role, actions, overlayOverride)
            }
        )
    }

    if (showStringRuleBuilder) {
        StringRuleBuilderDialog(
            language = lang,
            onDismiss = { showStringRuleBuilder = false },
            onInsert = { keyOrReg, value, ruleType, boundAction, syncXml, protectFlag ->
                showStringRuleBuilder = false
                onInsertStringRule(keyOrReg, value, ruleType, boundAction, syncXml, protectFlag)
            }
        )
    }

    if (showColorRuleBuilder) {
        ColorRuleBuilderDialog(
            language = lang,
            onDismiss = { showColorRuleBuilder = false },
            onInsert = { keyOrReg, hexColor, targetRule, boundAction, applyToTheme ->
                showColorRuleBuilder = false
                onInsertColorRule(keyOrReg, hexColor, targetRule, boundAction, applyToTheme)
            }
        )
    }

    if (showReturnRuleBuilder) {
        ReturnRuleBuilderDialog(
            language = lang,
            onDismiss = { showReturnRuleBuilder = false },
            onInsert = { methodName, returnType, returnValue, conditionRule, preReturnAction ->
                showReturnRuleBuilder = false
                onInsertReturnRule(methodName, returnType, returnValue, conditionRule, preReturnAction)
            }
        )
    }

    if (showVaultDialog) {
        VaultPassphraseDialog(
            isUnlock = false,
            onDismiss = { showVaultDialog = false },
            onConfirm = { pass ->
                showVaultDialog = false
                onLockVault(pass)
            }
        )
    }

    val codeExp = state.codeExplanation
    if (codeExp != null) {
        AlertDialog(
            onDismissRequest = onDismissCodeExplanation,
            title = {
                Text("${codeExp.title} (${codeExp.roleBadge})", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = codeExp.purposeSummary, style = MaterialTheme.typography.bodySmall)
                    if (codeExp.detectedSymbols.isNotEmpty()) {
                        Text("Simbol Terdeteksi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        codeExp.detectedSymbols.forEach { sym ->
                            Text("• $sym", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    codeExp.lineBreakdown.forEach { line ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(line.construct, style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                                Text(line.meaning, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissCodeExplanation) {
                    Text("Tutup")
                }
            }
        )
    }
}

