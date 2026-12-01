package com.example.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.engine.ButtonActionStep
import com.example.engine.ButtonActionType
import com.example.engine.InputFieldRole
import com.example.engine.OverlayConfig
import com.example.engine.OverlayControlMode
import com.example.engine.ParsedUiNode
import com.example.engine.UiNodeType
import com.example.engine.VisualToCodeEngine
import com.example.engine.isOverlayAction
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RoseDanger
import kotlin.math.roundToInt

@Composable
fun ButtonActionBuilderDialog(
    currentOverlay: OverlayConfig,
    onDismiss: () -> Unit,
    onInsert: (String, List<ButtonActionStep>, OverlayConfig?) -> Unit
) {
    var label by remember { mutableStateOf("Proses & Kirim") }
    var steps by remember {
        mutableStateOf(
            listOf(
                ButtonActionStep(
                    ButtonActionType.HTTP_POST,
                    VisualToCodeEngine.defaultTargetForAction(ButtonActionType.HTTP_POST),
                    """{"item":"Paket Pro","qty":1}"""
                ),
                ButtonActionStep(
                    ButtonActionType.SHOW_MESSAGE,
                    "Transaksi berhasil dikirim!",
                    ""
                )
            )
        )
    }
    var overlayDraft by remember { mutableStateOf(currentOverlay) }
    var activateOverlayOnSave by remember { mutableStateOf(true) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissClean = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    val hasOverlayStep = steps.any { it.actionType.isOverlayAction() }

    AlertDialog(
        onDismissRequest = dismissClean,
        title = {
            Text("Atur Multi-Fungsi Tombol", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Teks Tombol") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("button_builder_label_input")
                )

                ActionPipelineBuilderSection(
                    steps = steps,
                    onStepsChange = { updated ->
                        steps = updated
                        val firstOverlay = updated.firstOrNull { it.actionType.isOverlayAction() }
                        if (firstOverlay != null) {
                            overlayDraft = applyDefaultModeForAction(overlayDraft, firstOverlay.actionType)
                        }
                    },
                    isInputMode = false
                )

                AnimatedVisibility(visible = hasOverlayStep) {
                    InlineOverlaySettingsCard(
                        overlay = overlayDraft,
                        activateOnSave = activateOverlayOnSave,
                        onActivateOnSaveChange = { activateOverlayOnSave = it },
                        onOverlayChange = { overlayDraft = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    val finalOverlay = if (hasOverlayStep) {
                        overlayDraft.copy(enabled = if (activateOverlayOnSave) true else overlayDraft.enabled)
                    } else null
                    onInsert(label, steps, finalOverlay)
                },
                modifier = Modifier.testTag("button_builder_confirm")
            ) {
                Text("Sisipkan (${steps.count { it.actionType != ButtonActionType.NONE }} Fungsi)")
            }
        },
        dismissButton = {
            TextButton(onClick = dismissClean) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun InputActionBuilderDialog(
    currentOverlay: OverlayConfig,
    onDismiss: () -> Unit,
    onInsert: (String, InputFieldRole, List<ButtonActionStep>, OverlayConfig?) -> Unit
) {
    var label by remember { mutableStateOf("Cari Produk / ID") }
    var selectedRole by remember { mutableStateOf(InputFieldRole.SEARCH_GET) }
    var steps by remember {
        mutableStateOf(
            listOf(
                ButtonActionStep(
                    ButtonActionType.HTTP_GET,
                    "https://api.example.com/search?q=",
                    ""
                )
            )
        )
    }
    var overlayDraft by remember { mutableStateOf(currentOverlay) }
    var activateOverlayOnSave by remember { mutableStateOf(true) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissClean = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    val roleDefaults = mapOf(
        InputFieldRole.SEARCH_GET to Triple("Cari Produk / ID", ButtonActionType.HTTP_GET, "https://api.example.com/search?q="),
        InputFieldRole.POS_AMOUNT to Triple("Nominal / Qty POS", ButtonActionType.HTTP_POST, "https://api.example.com/pos/order"),
        InputFieldRole.UPLOAD_PHOTO to Triple("Upload Foto Produk", ButtonActionType.UPLOAD_MEDIA, "https://api.example.com/upload/photo"),
        InputFieldRole.UPLOAD_VIDEO to Triple("Upload Video Demo", ButtonActionType.UPLOAD_MEDIA, "https://api.example.com/upload/video"),
        InputFieldRole.UPLOAD_MEDIA_ALL to Triple("Upload Foto & Video", ButtonActionType.UPLOAD_MEDIA, "https://api.example.com/upload/media"),
        InputFieldRole.TEXT_FORM to Triple("Nama Lengkap", ButtonActionType.SHOW_MESSAGE, "Input tersimpan"),
        InputFieldRole.EMAIL_USER to Triple("Email Pengguna", ButtonActionType.HTTP_POST, "https://api.example.com/auth/login"),
        InputFieldRole.PASSWORD_PIN to Triple("PIN / Kata Sandi", ButtonActionType.POPUP_DIALOG, "Verifikasi Keamanan"),
        InputFieldRole.URL_ENDPOINT to Triple("Alamat URL Tujuan", ButtonActionType.OPEN_URL, "https://example.com")
    )

    val hasOverlayStep = steps.any { it.actionType.isOverlayAction() }

    AlertDialog(
        onDismissRequest = dismissClean,
        title = {
            Text("Pilih Tipe & Multi-Fungsi Input", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label / Hint Kolom Input") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_builder_label_input")
                )
                Text(
                    text = "Jenis / Tipe Input:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InputFieldRole.entries.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = {
                                selectedRole = role
                                roleDefaults[role]?.let { (defLabel, defAct, defTarget) ->
                                    label = defLabel
                                    steps = listOf(ButtonActionStep(defAct, defTarget, VisualToCodeEngine.defaultPayloadForAction(defAct)))
                                }
                            },
                            label = { Text(role.label) },
                            modifier = Modifier.testTag("input_role_chip_${role.name}")
                        )
                    }
                }

                ActionPipelineBuilderSection(
                    steps = steps,
                    onStepsChange = { updated ->
                        steps = updated
                        val firstOverlay = updated.firstOrNull { it.actionType.isOverlayAction() }
                        if (firstOverlay != null) {
                            overlayDraft = applyDefaultModeForAction(overlayDraft, firstOverlay.actionType)
                        }
                    },
                    isInputMode = true
                )

                AnimatedVisibility(visible = hasOverlayStep) {
                    InlineOverlaySettingsCard(
                        overlay = overlayDraft,
                        activateOnSave = activateOverlayOnSave,
                        onActivateOnSaveChange = { activateOverlayOnSave = it },
                        onOverlayChange = { overlayDraft = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    val finalOverlay = if (hasOverlayStep) {
                        overlayDraft.copy(enabled = if (activateOverlayOnSave) true else overlayDraft.enabled)
                    } else null
                    onInsert(label, selectedRole, steps, finalOverlay)
                },
                modifier = Modifier.testTag("input_builder_confirm")
            ) {
                Text("Sisipkan Input")
            }
        },
        dismissButton = {
            TextButton(onClick = dismissClean) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun VisualNodeInspectorDialog(
    node: ParsedUiNode,
    currentOverlay: OverlayConfig,
    onDismiss: () -> Unit,
    onSave: (newLabel: String, newChecked: Boolean, newRole: InputFieldRole, actions: List<ButtonActionStep>, overlayOverride: OverlayConfig?) -> Unit,
    onTestSimulate: (ParsedUiNode) -> Unit,
    onDelete: () -> Unit
) {
    var label by remember(node) { mutableStateOf(node.label) }
    var isChecked by remember(node) { mutableStateOf(node.isChecked) }
    var inputRole by remember(node) { mutableStateOf(node.inputRole) }
    var steps by remember(node) {
        mutableStateOf(
            node.allActions.ifEmpty {
                listOf(
                    ButtonActionStep(
                        ButtonActionType.SHOW_MESSAGE,
                        "Aksi '${node.label}' dipicu!",
                        ""
                    )
                )
            }
        )
    }
    var overlayDraft by remember(node) { mutableStateOf(currentOverlay) }
    var activateOverlayOnSave by remember(node) { mutableStateOf(true) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissClean = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    val isActionable = node.type == UiNodeType.BUTTON || node.type == UiNodeType.INPUT
    val hasOverlayStep = isActionable && steps.any { it.actionType.isOverlayAction() }

    AlertDialog(
        onDismissRequest = dismissClean,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit ${node.type.label}", fontWeight = FontWeight.Bold)
                if (node.sourceStartLine >= 0) {
                    Text(
                        text = "Baris ${node.sourceStartLine + 1}",
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = {
                        Text(
                            when (node.type) {
                                UiNodeType.BUTTON -> "Teks Tombol"
                                UiNodeType.INPUT -> "Hint / Label Input"
                                UiNodeType.HEADING -> "Teks Judul"
                                UiNodeType.CARD -> "Judul / Isi Kartu"
                                UiNodeType.SWITCH -> "Label Saklar"
                                else -> "Teks Komponen"
                            }
                        )
                    },
                    singleLine = node.type != UiNodeType.CARD && node.type != UiNodeType.TEXT,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visual_node_label_input")
                )

                if (node.type == UiNodeType.SWITCH || node.type == UiNodeType.CHIP) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (node.type == UiNodeType.SWITCH) "Status Saklar Aktif" else "Chip Terpilih",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = isChecked,
                                onCheckedChange = { isChecked = it },
                                modifier = Modifier.testTag("visual_node_checked_switch")
                            )
                        }
                    }
                }

                if (node.type == UiNodeType.INPUT) {
                    Text(
                        text = "Tipe / Peran Input:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InputFieldRole.entries.forEach { role ->
                            FilterChip(
                                selected = inputRole == role,
                                onClick = { inputRole = role },
                                label = { Text(role.label) }
                            )
                        }
                    }
                }

                if (isActionable) {
                    ActionPipelineBuilderSection(
                        steps = steps,
                        onStepsChange = { updated ->
                            steps = updated
                            val firstOverlay = updated.firstOrNull { it.actionType.isOverlayAction() }
                            if (firstOverlay != null) {
                                overlayDraft = applyDefaultModeForAction(overlayDraft, firstOverlay.actionType)
                            }
                        },
                        isInputMode = node.type == UiNodeType.INPUT
                    )
                }

                AnimatedVisibility(visible = hasOverlayStep) {
                    InlineOverlaySettingsCard(
                        overlay = overlayDraft,
                        activateOnSave = activateOverlayOnSave,
                        onActivateOnSaveChange = { activateOverlayOnSave = it },
                        onOverlayChange = { overlayDraft = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isActionable) {
                        OutlinedButton(
                            onClick = {
                                val previewNode = node.copy(
                                    label = label,
                                    inputRole = inputRole,
                                    actionType = steps.firstOrNull()?.actionType ?: ButtonActionType.NONE,
                                    actionTarget = steps.firstOrNull()?.target ?: "",
                                    actionPayload = steps.firstOrNull()?.payload ?: "",
                                    extraActions = steps.drop(1)
                                )
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onTestSimulate(previewNode)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("visual_node_test_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Uji Klik", maxLines = 1)
                        }
                    }
                    if (node.sourceStartLine >= 0) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onDelete()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("visual_node_delete_button")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus komponen", tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hapus", color = RoseDanger, maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    val finalOverlay = if (hasOverlayStep) {
                        overlayDraft.copy(enabled = if (activateOverlayOnSave) true else overlayDraft.enabled)
                    } else null
                    onSave(label, isChecked, inputRole, if (isActionable) steps else emptyList(), finalOverlay)
                },
                modifier = Modifier.testTag("visual_node_save_button")
            ) {
                Text("Simpan ke Kode")
            }
        },
        dismissButton = {
            TextButton(onClick = dismissClean) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun ActionPipelineBuilderSection(
    steps: List<ButtonActionStep>,
    onStepsChange: (List<ButtonActionStep>) -> Unit,
    isInputMode: Boolean
) {
    val actionChoices = remember {
        listOf(
            ButtonActionType.HTTP_POST,
            ButtonActionType.HTTP_GET,
            ButtonActionType.SHOW_MESSAGE,
            ButtonActionType.NAVIGATE_SCREEN,
            ButtonActionType.POPUP_DIALOG,
            ButtonActionType.OPEN_URL,
            ButtonActionType.TOGGLE_OVERLAY,
            ButtonActionType.OVERLAY_PLAY_STOP,
            ButtonActionType.OVERLAY_REMOTE,
            ButtonActionType.OVERLAY_AUTO_MACRO,
            ButtonActionType.OVERLAY_QUICK_API,
            ButtonActionType.UPLOAD_MEDIA,
            ButtonActionType.RUN_FUNCTION
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isInputMode) "Rangkaian Fungsi Saat Input Dikirim (${steps.size}):"
            else "Rangkaian Multi-Fungsi Sekali Klik (${steps.size}):",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )

        // Quick 1-tap multi-function combos
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistChip(
                onClick = {
                    onStepsChange(
                        listOf(
                            ButtonActionStep(ButtonActionType.HTTP_POST, "https://api.example.com/pos/checkout", """{"status":"ok"}"""),
                            ButtonActionStep(ButtonActionType.SHOW_MESSAGE, "Data berhasil dikirim!", "")
                        )
                    )
                },
                label = { Text("Combo: POST + Toast") },
                modifier = Modifier.testTag("combo_post_toast")
            )
            AssistChip(
                onClick = {
                    onStepsChange(
                        listOf(
                            ButtonActionStep(ButtonActionType.HTTP_POST, "https://api.example.com/order", """{"paid":true}"""),
                            ButtonActionStep(ButtonActionType.NAVIGATE_SCREEN, "SuksesScreen", ""),
                            ButtonActionStep(ButtonActionType.SHOW_MESSAGE, "Pesanan diproses!", "")
                        )
                    )
                },
                label = { Text("Combo: POST + Redirect + Toast") },
                modifier = Modifier.testTag("combo_post_redirect_toast")
            )
            AssistChip(
                onClick = {
                    onStepsChange(
                        listOf(
                            ButtonActionStep(ButtonActionType.TOGGLE_OVERLAY, "224x148dp", ""),
                            ButtonActionStep(ButtonActionType.OVERLAY_PLAY_STOP, "MediaOverlay", ""),
                            ButtonActionStep(ButtonActionType.SHOW_MESSAGE, "Overlay & Play aktif!", "")
                        )
                    )
                },
                label = { Text("Combo: Overlay + Play + Toast") },
                modifier = Modifier.testTag("combo_overlay_play")
            )
            AssistChip(
                onClick = {
                    onStepsChange(
                        listOf(
                            ButtonActionStep(ButtonActionType.UPLOAD_MEDIA, "https://api.example.com/upload", "ImageAndVideo"),
                            ButtonActionStep(ButtonActionType.HTTP_POST, "https://api.example.com/pos/media", """{"attached":true}"""),
                            ButtonActionStep(ButtonActionType.SHOW_MESSAGE, "Media terunggah!", "")
                        )
                    )
                },
                label = { Text("Combo: Upload + POST + Toast") },
                modifier = Modifier.testTag("combo_upload_post")
            )
        }

        steps.forEachIndexed { index, step ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fungsi #${index + 1}: ${step.actionType.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (steps.size > 1) {
                            IconButton(
                                onClick = {
                                    onStepsChange(steps.filterIndexed { i, _ -> i != index })
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("remove_action_step_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Hapus fungsi",
                                    tint = RoseDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        actionChoices.forEach { actionType ->
                            FilterChip(
                                selected = step.actionType == actionType,
                                onClick = {
                                    val updated = steps.toMutableList()
                                    updated[index] = ButtonActionStep(
                                        actionType = actionType,
                                        target = VisualToCodeEngine.defaultTargetForAction(actionType),
                                        payload = VisualToCodeEngine.defaultPayloadForAction(actionType)
                                    )
                                    onStepsChange(updated)
                                },
                                label = { Text(actionType.label) },
                                modifier = Modifier.testTag("step_${index}_action_${actionType.name}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = step.target,
                        onValueChange = { newTarget ->
                            val updated = steps.toMutableList()
                            updated[index] = step.copy(target = newTarget)
                            onStepsChange(updated)
                        },
                        label = { Text(targetHintForAction(step.actionType)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("step_${index}_target_input")
                    )

                    val pLabel = payloadHintForAction(step.actionType)
                    if (pLabel.isNotBlank()) {
                        OutlinedTextField(
                            value = step.payload,
                            onValueChange = { newPayload ->
                                val updated = steps.toMutableList()
                                updated[index] = step.copy(payload = newPayload)
                                onStepsChange(updated)
                            },
                            label = { Text(pLabel) },
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("step_${index}_payload_input")
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                val nextDefault = if (steps.any { it.actionType == ButtonActionType.SHOW_MESSAGE }) {
                    ButtonActionType.NAVIGATE_SCREEN
                } else {
                    ButtonActionType.SHOW_MESSAGE
                }
                onStepsChange(
                    steps + ButtonActionStep(
                        actionType = nextDefault,
                        target = VisualToCodeEngine.defaultTargetForAction(nextDefault),
                        payload = VisualToCodeEngine.defaultPayloadForAction(nextDefault)
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("add_extra_action_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tambah Fungsi Lain (Multi-Aksi)")
        }
    }
}

@Composable
fun InlineOverlaySettingsCard(
    overlay: OverlayConfig,
    activateOnSave: Boolean,
    onActivateOnSaveChange: (Boolean) -> Unit,
    onOverlayChange: (OverlayConfig) -> Unit
) {
    Surface(
        color = EmeraldSuccess.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .testTag("inline_overlay_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureInPictureAlt,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pengaturan Overlay Langsung",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Switch(
                    checked = activateOnSave,
                    onCheckedChange = onActivateOnSaveChange,
                    modifier = Modifier.testTag("inline_overlay_activate_switch")
                )
            }

            Text(
                text = "Mode Kontrol Overlay:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OverlayControlMode.entries.forEach { mode ->
                    FilterChip(
                        selected = overlay.controlMode == mode,
                        onClick = { onOverlayChange(overlay.copy(controlMode = mode)) },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("inline_overlay_mode_${mode.name}")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("Kecil", 175f, 118f),
                    Triple("Sedang", 224f, 148f),
                    Triple("Besar", 292f, 184f)
                ).forEach { (name, w, h) ->
                    FilterChip(
                        selected = kotlin.math.abs(overlay.widthDp - w) < 10f,
                        onClick = { onOverlayChange(overlay.copy(widthDp = w, heightDp = h)) },
                        label = { Text("$name (${w.toInt()}dp)") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Ukuran: ${overlay.widthDp.roundToInt()}×${overlay.heightDp.roundToInt()} dp", style = MonoCodeStyle)
                Text("Opasitas: ${(overlay.opacity * 100).roundToInt()}%", style = MonoCodeStyle)
            }
            Slider(
                value = overlay.widthDp,
                onValueChange = { w -> onOverlayChange(overlay.copy(widthDp = w)) },
                valueRange = 160f..320f
            )
            Slider(
                value = overlay.heightDp,
                onValueChange = { h -> onOverlayChange(overlay.copy(heightDp = h)) },
                valueRange = 104f..220f
            )
            Slider(
                value = overlay.opacity,
                onValueChange = { op -> onOverlayChange(overlay.copy(opacity = op)) },
                valueRange = 0.45f..1f
            )
        }
    }
}

private fun applyDefaultModeForAction(overlay: OverlayConfig, actionType: ButtonActionType): OverlayConfig {
    val mode = when (actionType) {
        ButtonActionType.OVERLAY_PLAY_STOP -> OverlayControlMode.PLAY_STOP
        ButtonActionType.OVERLAY_REMOTE -> OverlayControlMode.REMOTE_DPAD
        ButtonActionType.OVERLAY_AUTO_MACRO -> OverlayControlMode.AUTO_MACRO
        ButtonActionType.OVERLAY_QUICK_API -> OverlayControlMode.QUICK_API
        else -> overlay.controlMode
    }
    return overlay.copy(controlMode = mode)
}

private fun targetHintForAction(actionType: ButtonActionType): String = when (actionType) {
    ButtonActionType.HTTP_POST -> "URL Endpoint POST / POS"
    ButtonActionType.HTTP_GET -> "URL Endpoint GET"
    ButtonActionType.NAVIGATE_SCREEN -> "Nama Layar / Redirect Tujuan"
    ButtonActionType.OPEN_URL -> "Alamat Tautan URL"
    ButtonActionType.POPUP_DIALOG -> "Judul Pop-Up Dialog"
    ButtonActionType.SHOW_MESSAGE -> "Isi Pesan Toast / Snackbar"
    ButtonActionType.RUN_FUNCTION -> "Nama Fungsi / Aksi Lokal"
    ButtonActionType.TOGGLE_OVERLAY -> "Ukuran Overlay Awal (misal 224x148dp)"
    ButtonActionType.OVERLAY_PLAY_STOP -> "Target Media / Timer Overlay"
    ButtonActionType.OVERLAY_REMOTE -> "Profil Remote (misal DPAD_CONTROL)"
    ButtonActionType.OVERLAY_AUTO_MACRO -> "Interval Auto-Tap (misal 2s)"
    ButtonActionType.OVERLAY_QUICK_API -> "URL Webhook Cepat Overlay"
    ButtonActionType.UPLOAD_MEDIA -> "URL Endpoint Upload Foto/Video"
    ButtonActionType.NONE -> "Target"
}

private fun payloadHintForAction(actionType: ButtonActionType): String = when (actionType) {
    ButtonActionType.HTTP_POST -> "Body JSON / Data POS"
    ButtonActionType.POPUP_DIALOG -> "Isi Pesan Pop-Up Dialog"
    ButtonActionType.UPLOAD_MEDIA -> "Jenis Media (ImageOnly / VideoOnly / ImageAndVideo)"
    ButtonActionType.OVERLAY_AUTO_MACRO -> "Mode Macro (AutoTapScroll / AutoRefresh)"
    else -> ""
}
