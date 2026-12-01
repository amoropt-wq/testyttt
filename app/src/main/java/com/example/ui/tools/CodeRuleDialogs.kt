package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ButtonActionStep
import com.example.engine.ButtonActionType
import com.example.engine.CodeLanguage
import com.example.engine.ColorRuleTarget
import com.example.engine.ReturnRuleType
import com.example.engine.StringRuleType
import com.example.engine.VisualToCodeEngine
import com.example.ui.theme.MonoCodeStyle

@Composable
fun StringRuleBuilderDialog(
    language: CodeLanguage,
    onDismiss: () -> Unit,
    onInsert: (
        keyOrReg: String,
        value: String,
        ruleType: StringRuleType,
        boundAction: ButtonActionStep?,
        syncToStringsXml: Boolean,
        protectFlag: Boolean
    ) -> Unit
) {
    var keyOrReg by remember(language) {
        mutableStateOf(
            when (language) {
                CodeLanguage.SMALI -> "v3"
                CodeLanguage.XML_LAYOUT -> "str_fitur_baru"
                else -> "strFitur"
            }
        )
    }
    var stringValue by remember { mutableStateOf("Fitur Aktif Sekarang") }
    var ruleType by remember { mutableStateOf(StringRuleType.UI_LABEL) }
    var actionType by remember { mutableStateOf(ButtonActionType.SHOW_MESSAGE) }
    var actionTarget by remember { mutableStateOf("Fitur Aktif Sekarang") }
    var actionPayload by remember { mutableStateOf("") }
    var syncStringsXml by remember { mutableStateOf(true) }
    var protectFlag by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val closeClean = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    val functionChoices = remember {
        listOf(
            ButtonActionType.NONE,
            ButtonActionType.SHOW_MESSAGE,
            ButtonActionType.HTTP_POST,
            ButtonActionType.HTTP_GET,
            ButtonActionType.NAVIGATE_SCREEN,
            ButtonActionType.OPEN_URL,
            ButtonActionType.POPUP_DIALOG,
            ButtonActionType.TOGGLE_OVERLAY,
            ButtonActionType.OVERLAY_PLAY_STOP,
            ButtonActionType.UPLOAD_MEDIA,
            ButtonActionType.RUN_FUNCTION
        )
    }

    AlertDialog(
        onDismissRequest = closeClean,
        title = { Text("Atur String & Pilihan Fungsi", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = keyOrReg,
                    onValueChange = { keyOrReg = it },
                    label = {
                        Text(if (language == CodeLanguage.SMALI) "Register Smali (mis. v3, v4)" else "Nama Variabel / ID String")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("string_rule_key_input")
                )
                OutlinedTextField(
                    value = stringValue,
                    onValueChange = { stringValue = it },
                    label = { Text("Isi Nilai String") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("string_rule_value_input")
                )

                Text("Aturan Peran String:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StringRuleType.entries.forEach { rule ->
                        FilterChip(
                            selected = ruleType == rule,
                            onClick = {
                                ruleType = rule
                                when (rule) {
                                    StringRuleType.API_ENDPOINT -> {
                                        stringValue = "https://api.example.com/pos/sync"
                                        actionType = ButtonActionType.HTTP_POST
                                        actionTarget = stringValue
                                    }
                                    StringRuleType.TOAST_MESSAGE -> {
                                        stringValue = "Perintah berhasil dijalankan!"
                                        actionType = ButtonActionType.SHOW_MESSAGE
                                        actionTarget = stringValue
                                    }
                                    StringRuleType.REDIRECT_TARGET -> {
                                        stringValue = "DetailScreen"
                                        actionType = ButtonActionType.NAVIGATE_SCREEN
                                        actionTarget = stringValue
                                    }
                                    StringRuleType.JSON_PAYLOAD -> {
                                        stringValue = """{"status":"ok"}"""
                                        actionType = ButtonActionType.HTTP_POST
                                        actionTarget = VisualToCodeEngine.defaultTargetForAction(ButtonActionType.HTTP_POST)
                                        actionPayload = stringValue
                                    }
                                    StringRuleType.PROTECTED_KEY -> {
                                        protectFlag = true
                                    }
                                    StringRuleType.UI_LABEL -> Unit
                                }
                            },
                            label = { Text(rule.label) },
                            modifier = Modifier.testTag("string_rule_type_${rule.name}")
                        )
                    }
                }

                Text("Aturan Pilihan Fungsi String:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    functionChoices.forEach { act ->
                        FilterChip(
                            selected = actionType == act,
                            onClick = {
                                actionType = act
                                actionTarget = if (act == ButtonActionType.SHOW_MESSAGE) stringValue
                                else VisualToCodeEngine.defaultTargetForAction(act)
                                actionPayload = VisualToCodeEngine.defaultPayloadForAction(act)
                            },
                            label = { Text(act.label) },
                            modifier = Modifier.testTag("string_rule_action_${act.name}")
                        )
                    }
                }

                if (actionType != ButtonActionType.NONE) {
                    OutlinedTextField(
                        value = actionTarget,
                        onValueChange = { actionTarget = it },
                        label = { Text("Target Fungsi (${actionType.label})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (actionType == ButtonActionType.HTTP_POST || actionType == ButtonActionType.POPUP_DIALOG) {
                        OutlinedTextField(
                            value = actionPayload,
                            onValueChange = { actionPayload = it },
                            label = { Text("Payload / Isi Pesan") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Simpan ke kamus strings.xml", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = syncStringsXml, onCheckedChange = { syncStringsXml = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tandai Terproteksi (AES/XOR)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = protectFlag, onCheckedChange = { protectFlag = it })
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
                    val step = if (actionType == ButtonActionType.NONE) null else ButtonActionStep(actionType, actionTarget, actionPayload)
                    onInsert(keyOrReg, stringValue, ruleType, step, syncStringsXml, protectFlag)
                },
                modifier = Modifier.testTag("string_rule_confirm")
            ) {
                Text("Sisipkan String")
            }
        },
        dismissButton = {
            TextButton(onClick = closeClean) { Text("Batal") }
        }
    )
}

@Composable
fun ColorRuleBuilderDialog(
    language: CodeLanguage,
    onDismiss: () -> Unit,
    onInsert: (
        keyOrReg: String,
        hexColor: String,
        targetRule: ColorRuleTarget,
        boundAction: ButtonActionStep?,
        applyToTheme: Boolean
    ) -> Unit
) {
    var keyOrReg by remember(language) {
        mutableStateOf(
            when (language) {
                CodeLanguage.SMALI -> "v4"
                CodeLanguage.XML_LAYOUT -> "canggi_accent_rule"
                else -> "warnaAksen"
            }
        )
    }
    var hexColor by remember { mutableStateOf("FF22D3EE") }
    var targetRule by remember { mutableStateOf(ColorRuleTarget.PRIMARY_THEME) }
    var actionType by remember { mutableStateOf(ButtonActionType.NONE) }
    var actionTarget by remember { mutableStateOf("") }
    var applyToTheme by remember { mutableStateOf(true) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val closeClean = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    val swatches = remember {
        listOf(
            0xFF22D3EE to "FF22D3EE",
            0xFFFB923C to "FFFB923C",
            0xFF10B981 to "FF10B981",
            0xFFE879F9 to "FFE879F9",
            0xFF6366F1 to "FF6366F1",
            0xFFF43F5E to "FFF43F5E",
            0xFFFACC15 to "FFFACC15",
            0xFF111824 to "FF111824"
        )
    }

    val functionChoices = remember {
        listOf(
            ButtonActionType.NONE,
            ButtonActionType.TOGGLE_OVERLAY,
            ButtonActionType.OVERLAY_PLAY_STOP,
            ButtonActionType.SHOW_MESSAGE,
            ButtonActionType.HTTP_POST,
            ButtonActionType.NAVIGATE_SCREEN,
            ButtonActionType.RUN_FUNCTION
        )
    }

    val previewColorLong = remember(hexColor) {
        val clean = hexColor.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
            .uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
            .let { if (it.length == 6) "FF$it" else it.padStart(8, 'F').take(8) }
        clean.toLongOrNull(16) ?: 0xFF22D3EE
    }

    AlertDialog(
        onDismissRequest = closeClean,
        title = { Text("Atur Warna & Pilihan Fungsi", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(previewColorLong))
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(
                        value = hexColor,
                        onValueChange = { hexColor = it },
                        label = { Text("Kode Hex ARGB") },
                        singleLine = true,
                        textStyle = MonoCodeStyle,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_rule_hex_input")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatches.forEach { (colorVal, hexStr) ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(colorVal))
                                .border(
                                    width = if (hexColor.equals(hexStr, true)) 2.5.dp else 1.dp,
                                    color = if (hexColor.equals(hexStr, true)) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { hexColor = hexStr }
                        )
                    }
                }

                OutlinedTextField(
                    value = keyOrReg,
                    onValueChange = { keyOrReg = it },
                    label = { Text(if (language == CodeLanguage.SMALI) "Register Smali (mis. v4)" else "Nama Token / Variabel Warna") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Aturan Target Warna:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ColorRuleTarget.entries.forEach { target ->
                        FilterChip(
                            selected = targetRule == target,
                            onClick = { targetRule = target },
                            label = { Text(target.label) },
                            modifier = Modifier.testTag("color_rule_target_${target.name}")
                        )
                    }
                }

                Text("Aturan Fungsi Pemicu Warna:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    functionChoices.forEach { act ->
                        FilterChip(
                            selected = actionType == act,
                            onClick = {
                                actionType = act
                                actionTarget = VisualToCodeEngine.defaultTargetForAction(act)
                            },
                            label = { Text(if (act == ButtonActionType.NONE) "Statis" else act.label) },
                            modifier = Modifier.testTag("color_rule_action_${act.name}")
                        )
                    }
                }

                if (actionType != ButtonActionType.NONE) {
                    OutlinedTextField(
                        value = actionTarget,
                        onValueChange = { actionTarget = it },
                        label = { Text("Target Fungsi (${actionType.label})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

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
                        Text("Terapkan ke pratinjau aplikasi", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = applyToTheme, onCheckedChange = { applyToTheme = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    val step = if (actionType == ButtonActionType.NONE) null else ButtonActionStep(actionType, actionTarget, "")
                    onInsert(keyOrReg, hexColor, targetRule, step, applyToTheme)
                },
                modifier = Modifier.testTag("color_rule_confirm")
            ) {
                Text("Sisipkan Warna")
            }
        },
        dismissButton = {
            TextButton(onClick = closeClean) { Text("Batal") }
        }
    )
}

@Composable
fun ReturnRuleBuilderDialog(
    language: CodeLanguage,
    onDismiss: () -> Unit,
    onInsert: (
        methodName: String,
        returnType: ReturnRuleType,
        returnValue: String,
        conditionRule: String,
        preReturnAction: ButtonActionStep?
    ) -> Unit
) {
    var methodName by remember { mutableStateOf("cekStatusFitur") }
    var returnType by remember { mutableStateOf(ReturnRuleType.RETURN_TRUE) }
    var returnValue by remember { mutableStateOf("true") }
    var conditionRule by remember { mutableStateOf("Selalu Return (Force)") }
    var preActionType by remember { mutableStateOf(ButtonActionType.NONE) }
    var preActionTarget by remember { mutableStateOf("") }
    var preActionPayload by remember { mutableStateOf("") }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val closeClean = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onDismiss()
    }

    val conditions = remember {
        listOf("Selalu Return (Force)", "Jika Valid / Sukses", "Bypass / Override Hasil")
    }

    val functionChoices = remember {
        listOf(
            ButtonActionType.NONE,
            ButtonActionType.SHOW_MESSAGE,
            ButtonActionType.HTTP_POST,
            ButtonActionType.HTTP_GET,
            ButtonActionType.NAVIGATE_SCREEN,
            ButtonActionType.POPUP_DIALOG,
            ButtonActionType.TOGGLE_OVERLAY,
            ButtonActionType.OVERLAY_PLAY_STOP,
            ButtonActionType.OPEN_URL,
            ButtonActionType.RUN_FUNCTION
        )
    }

    AlertDialog(
        onDismissRequest = closeClean,
        title = { Text("Atur Return & Pilihan Fungsi", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = methodName,
                    onValueChange = { methodName = it },
                    label = { Text("Nama Method / Blok Return") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("return_rule_method_input")
                )

                Text("Jenis & Aturan Return:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReturnRuleType.entries.forEach { rt ->
                        FilterChip(
                            selected = returnType == rt,
                            onClick = {
                                returnType = rt
                                returnValue = when (rt) {
                                    ReturnRuleType.RETURN_VOID -> ""
                                    ReturnRuleType.RETURN_TRUE -> "true"
                                    ReturnRuleType.RETURN_FALSE -> "false"
                                    ReturnRuleType.RETURN_INT -> "200"
                                    ReturnRuleType.RETURN_STRING -> "AKTIF"
                                    ReturnRuleType.RETURN_REDIRECT -> "DetailScreen"
                                }
                            },
                            label = { Text(rt.label) },
                            modifier = Modifier.testTag("return_rule_type_${rt.name}")
                        )
                    }
                }

                if (returnType == ReturnRuleType.RETURN_INT ||
                    returnType == ReturnRuleType.RETURN_STRING ||
                    returnType == ReturnRuleType.RETURN_REDIRECT
                ) {
                    OutlinedTextField(
                        value = returnValue,
                        onValueChange = { returnValue = it },
                        label = {
                            Text(
                                when (returnType) {
                                    ReturnRuleType.RETURN_INT -> "Nilai Angka / Status Code"
                                    ReturnRuleType.RETURN_STRING -> "Teks / String Return"
                                    else -> "Nama Layar Tujuan Redirect"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("return_rule_value_input")
                    )
                }

                Text("Aturan Kondisi Eksekusi:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    conditions.forEach { cond ->
                        FilterChip(
                            selected = conditionRule == cond,
                            onClick = { conditionRule = cond },
                            label = { Text(cond) }
                        )
                    }
                }

                Text("Fungsi Dijalankan Sebelum Return:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    functionChoices.forEach { act ->
                        FilterChip(
                            selected = preActionType == act,
                            onClick = {
                                preActionType = act
                                preActionTarget = VisualToCodeEngine.defaultTargetForAction(act)
                                preActionPayload = VisualToCodeEngine.defaultPayloadForAction(act)
                            },
                            label = { Text(if (act == ButtonActionType.NONE) "Langsung Return" else act.label) },
                            modifier = Modifier.testTag("return_rule_action_${act.name}")
                        )
                    }
                }

                if (preActionType != ButtonActionType.NONE) {
                    OutlinedTextField(
                        value = preActionTarget,
                        onValueChange = { preActionTarget = it },
                        label = { Text("Target Fungsi (${preActionType.label})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (preActionType == ButtonActionType.HTTP_POST || preActionType == ButtonActionType.POPUP_DIALOG) {
                        OutlinedTextField(
                            value = preActionPayload,
                            onValueChange = { preActionPayload = it },
                            label = { Text("Payload / Isi Pesan") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    val step = if (preActionType == ButtonActionType.NONE) null else ButtonActionStep(preActionType, preActionTarget, preActionPayload)
                    onInsert(methodName, returnType, returnValue, conditionRule, step)
                },
                modifier = Modifier.testTag("return_rule_confirm")
            ) {
                Text("Sisipkan Return (${language.label})")
            }
        },
        dismissButton = {
            TextButton(onClick = closeClean) { Text("Batal") }
        }
    )
}
