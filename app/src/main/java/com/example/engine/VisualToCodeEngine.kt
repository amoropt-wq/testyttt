package com.example.engine

/**
 * Bidirectional Visual-to-Code generator & parser supporting Kotlin Compose, Java,
 * Smali (Dalvik), XML layouts/resources, and Gradle Kotlin DSL.
 */
object VisualToCodeEngine {

    fun generateCode(project: ApkProject, language: CodeLanguage): String {
        val override = project.current.codeOverrides[language]
        if (!override.isNullOrBlank()) return override
        return generateFreshCode(project, language)
    }

    fun generateFreshCode(project: ApkProject, language: CodeLanguage): String {
        val snap = project.current
        val primaryHex = formatHex8(snap.primaryColor)
        val secondaryHex = formatHex8(snap.secondaryColor)
        val accentHex = formatHex8(snap.accentColor)
        val surfaceHex = formatHex8(snap.surfaceColor)
        val smaliPkg = "L" + snap.packageName.replace('.', '/')
        val welcome = snap.strings.firstOrNull { it.key == "welcome_title" }?.translatedValue ?: "Selamat Datang"
        val actionBtn = snap.strings.firstOrNull { it.key.startsWith("btn_") }?.translatedValue ?: "Simpan"

        return when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> """
                package ${snap.packageName}

                import androidx.compose.foundation.layout.*
                import androidx.compose.foundation.shape.RoundedCornerShape
                import androidx.compose.material3.*
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.graphics.Color
                import androidx.compose.ui.unit.dp

                // @canggi-sync: Edit nilai di bawah lalu tekan 'Sinkron ke Visual'
                object CanggiThemeTokens {
                    const val appName = "${snap.appName}"
                    const val packageName = "${snap.packageName}"
                    const val versionName = "${snap.versionName}"
                    const val versionCode = ${snap.versionCode}
                    val primaryColor = Color($primaryHex)
                    val secondaryColor = Color($secondaryHex)
                    val accentColor = Color($accentHex)
                    val surfaceColor = Color($surfaceHex)
                    val cornerRadiusDp = ${snap.cornerRadiusDp.toInt()}.dp
                }

                @Composable
                fun MainScreen() {
                    Surface(color = CanggiThemeTokens.surfaceColor) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "$welcome",
                                color = CanggiThemeTokens.primaryColor,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { navController.navigate("DetailScreen") },
                                shape = RoundedCornerShape(CanggiThemeTokens.cornerRadiusDp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CanggiThemeTokens.secondaryColor
                                )
                            ) {
                                Text("$actionBtn")
                            }${if (snap.overlayConfig.enabled) "\n                            // Target App Overlay: ${snap.overlayConfig.controlMode.name} (${snap.overlayConfig.widthDp.toInt()}x${snap.overlayConfig.heightDp.toInt()}dp)" else ""}
                        }
                    }
                }
            """.trimIndent()

            CodeLanguage.JAVA_ANDROID -> """
                package ${snap.packageName};

                import android.content.Intent;
                import android.graphics.Color;
                import android.graphics.drawable.GradientDrawable;
                import android.os.Bundle;
                import android.widget.Button;
                import android.widget.TextView;
                import androidx.appcompat.app.AppCompatActivity;

                // @canggi-sync: Sinkronisasi Visual <-> Java
                public class MainActivity extends AppCompatActivity {
                    public static final String APP_NAME = "${snap.appName}";
                    public static final String VERSION_NAME = "${snap.versionName}";
                    public static final int VERSION_CODE = ${snap.versionCode};
                    public static final int PRIMARY_COLOR = $primaryHex;
                    public static final int SECONDARY_COLOR = $secondaryHex;
                    public static final float CORNER_RADIUS_DP = ${snap.cornerRadiusDp.toInt()}f;

                    @Override
                    protected void onCreate(Bundle savedInstanceState) {
                        super.onCreate(savedInstanceState);
                        setTitle(APP_NAME);

                        GradientDrawable cardBg = new GradientDrawable();
                        cardBg.setColor(PRIMARY_COLOR);
                        cardBg.setCornerRadius(CORNER_RADIUS_DP);

                        TextView title = new TextView(this);
                        title.setText("$welcome");
                        title.setTextColor(Color.WHITE);

                        Button actionButton = new Button(this);
                        actionButton.setText("$actionBtn");
                        actionButton.setBackgroundColor(SECONDARY_COLOR);
                        actionButton.setOnClickListener(v -> startActivity(new Intent(this, DetailActivity.class)));
                    }
                }
            """.trimIndent()

            CodeLanguage.SMALI -> """
                .class public $smaliPkg/MainActivity;
                .super Landroidx/appcompat/app/AppCompatActivity;
                .source "MainActivity.kt"

                # Canggi Visual-to-Smali Disassembly Sync
                .field public static final APP_NAME:Ljava/lang/String; = "${snap.appName}"
                .field public static final PRIMARY_COLOR:I = $primaryHex
                .field public static final SECONDARY_COLOR:I = $secondaryHex
                .field public static final CORNER_RADIUS_DP:I = 0x${snap.cornerRadiusDp.toInt().toString(16)}

                .method public constructor <init>()V
                    .locals 0
                    invoke-direct {p0}, Landroidx/appcompat/app/AppCompatActivity;-><init>()V
                    return-void
                .end method

                .method protected onCreate(Landroid/os/Bundle;)V
                    .locals 3
                    .param p1, "savedInstanceState"    # Landroid/os/Bundle;

                    invoke-super {p0, p1}, Landroidx/appcompat/app/AppCompatActivity;->onCreate(Landroid/os/Bundle;)V

                    const-string v0, "${snap.appName}"
                    invoke-virtual {p0, v0}, $smaliPkg/MainActivity;->setTitle(Ljava/lang/CharSequence;)V

                    const-string v1, "$welcome"
                    const-string v2, "$actionBtn -> DetailScreen"
                    const/high16 v2, $primaryHex
                    return-void
                .end method
            """.trimIndent()

            CodeLanguage.XML_LAYOUT -> """
                <?xml version="1.0" encoding="utf-8"?>
                <!-- Canggi Visual <-> XML Layout Sync (${snap.appName}) -->
                <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:orientation="vertical"
                    android:padding="16dp">
                    <TextView android:text="$welcome" />
                    <EditText android:hint="Cari di ${snap.appName}..." />
                    <Button android:text="$actionBtn" android:onClick="navigate:DetailScreen" />
                    <Switch android:text="Mode Aktif" android:checked="true" />
                </LinearLayout>

                <resources>
                    <string name="app_name">${snap.appName}</string>
                    <color name="colorPrimary">#${primaryHex.removePrefix("0x")}</color>
                    <color name="colorSecondary">#${secondaryHex.removePrefix("0x")}</color>
                    <color name="colorAccent">#${accentHex.removePrefix("0x")}</color>
                    <color name="colorSurface">#${surfaceHex.removePrefix("0x")}</color>
                    <dimen name="canggi_corner_radius">${snap.cornerRadiusDp.toInt()}dp</dimen>
                </resources>
            """.trimIndent()

            CodeLanguage.GRADLE_KTS -> """
                plugins {
                    id("com.android.application")
                    id("org.jetbrains.kotlin.android")
                }

                android {
                    namespace = "${snap.packageName}"
                    compileSdk = ${snap.targetSdk}

                    defaultConfig {
                        applicationId = "${snap.packageName}"
                        minSdk = ${snap.minSdk}
                        targetSdk = ${snap.targetSdk}
                        versionCode = ${snap.versionCode}
                        versionName = "${snap.versionName}"
                    }

                    signingConfigs {
                        create("release") {
                            keyAlias = "${snap.signingConfig.keyAlias}"
                            enableV1Signing = ${snap.signingConfig.v1JarSigning}
                            enableV2Signing = ${snap.signingConfig.v2SchemeEnabled}
                            enableV3Signing = ${snap.signingConfig.v3SchemeEnabled}
                        }
                    }
                }
            """.trimIndent()
        }
    }

    fun defaultTargetForAction(actionType: ButtonActionType): String = when (actionType) {
        ButtonActionType.HTTP_POST -> "https://api.example.com/pos/checkout"
        ButtonActionType.HTTP_GET -> "https://api.example.com/items"
        ButtonActionType.NAVIGATE_SCREEN -> "DetailScreen"
        ButtonActionType.OPEN_URL -> "https://example.com"
        ButtonActionType.POPUP_DIALOG -> "Konfirmasi Aksi"
        ButtonActionType.SHOW_MESSAGE -> "Aksi berhasil dijalankan!"
        ButtonActionType.RUN_FUNCTION -> "prosesData"
        ButtonActionType.TOGGLE_OVERLAY -> "224x148dp"
        ButtonActionType.OVERLAY_PLAY_STOP -> "MediaOverlay"
        ButtonActionType.OVERLAY_REMOTE -> "DPAD_CONTROL"
        ButtonActionType.OVERLAY_AUTO_MACRO -> "2s"
        ButtonActionType.OVERLAY_QUICK_API -> "https://api.example.com/pos/ping"
        ButtonActionType.UPLOAD_MEDIA -> "https://api.example.com/upload"
        ButtonActionType.NONE -> ""
    }

    fun defaultPayloadForAction(actionType: ButtonActionType): String = when (actionType) {
        ButtonActionType.HTTP_POST -> """{"status":"ok"}"""
        ButtonActionType.POPUP_DIALOG -> "Apakah Anda yakin ingin melanjutkan?"
        ButtonActionType.UPLOAD_MEDIA -> "ImageAndVideo"
        ButtonActionType.OVERLAY_AUTO_MACRO -> "AutoTapScroll"
        else -> ""
    }

    fun buildButtonSnippet(
        language: CodeLanguage,
        label: String,
        actionType: ButtonActionType,
        target: String,
        payload: String = "",
        extraActions: List<ButtonActionStep> = emptyList()
    ): String {
        val rawSteps = listOf(ButtonActionStep(actionType, target, payload)) + extraActions
        return buildButtonSnippetForActions(language, label, rawSteps)
    }

    fun buildButtonSnippetForActions(
        language: CodeLanguage,
        label: String,
        actions: List<ButtonActionStep>
    ): String {
        val cleanLabel = label.trim().ifBlank { "Aksi Baru" }
        val normalized = normalizeActions(actions)
        return when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> {
                val clickBody = if (normalized.isEmpty()) {
                    "/* atur aksi */"
                } else {
                    normalized.joinToString("; ") { step -> formatKotlinActionCall(step, isInput = false) }
                }
                """Button(onClick = { $clickBody }) { Text("$cleanLabel") }"""
            }
            CodeLanguage.JAVA_ANDROID -> {
                val varSlug = cleanLabel.lowercase().replace(Regex("[^a-z0-9]"), "").take(10).ifBlank { "aksi" }
                val clickBody = if (normalized.isEmpty()) {
                    "/* atur aksi */"
                } else {
                    normalized.joinToString(" ") { step -> formatJavaActionCall(step) }
                }
                """btn_$varSlug.setText("$cleanLabel");
btn_$varSlug.setOnClickListener(v -> { $clickBody });"""
            }
            CodeLanguage.SMALI -> {
                val chain = formatActionChainPrefix(normalized)
                val suffix = if (chain.isNotBlank()) " -> $chain" else ""
                val smaliVal = escapeSmaliString("$cleanLabel$suffix")
                """const-string v3, "$smaliVal""""
            }
            CodeLanguage.XML_LAYOUT -> {
                val onClickAttr = formatActionChainPrefix(normalized).ifBlank { "onButtonClick" }
                """<Button android:text="${escapeXmlAttr(cleanLabel)}" android:onClick="${escapeXmlAttr(onClickAttr)}" />"""
            }
            CodeLanguage.GRADLE_KTS -> {
                val summary = if (normalized.isEmpty()) "Tanpa Aksi" else normalized.joinToString(" + ") { "${it.actionType.label}:${it.target}" }
                """// Button "$cleanLabel" -> $summary"""
            }
        }
    }

    fun buildInputSnippet(
        language: CodeLanguage,
        label: String,
        inputRole: InputFieldRole,
        actionType: ButtonActionType,
        target: String,
        extraActions: List<ButtonActionStep> = emptyList()
    ): String {
        val rawSteps = listOf(ButtonActionStep(actionType, target, "")) + extraActions
        return buildInputSnippetForActions(language, label, inputRole, rawSteps)
    }

    fun buildInputSnippetForActions(
        language: CodeLanguage,
        label: String,
        inputRole: InputFieldRole,
        actions: List<ButtonActionStep>
    ): String {
        val cleanLabel = label.trim().ifBlank { "Masukkan teks..." }
        val mediaMime = when (inputRole) {
            InputFieldRole.UPLOAD_PHOTO -> "ImageOnly"
            InputFieldRole.UPLOAD_VIDEO -> "VideoOnly"
            InputFieldRole.UPLOAD_MEDIA_ALL -> "ImageAndVideo"
            else -> ""
        }
        val normalized = normalizeActions(actions).map { step ->
            if (step.actionType == ButtonActionType.UPLOAD_MEDIA && step.payload.isBlank() && mediaMime.isNotBlank()) {
                step.copy(payload = mediaMime)
            } else {
                step
            }
        }
        val actionChain = formatActionChainPrefix(normalized)
        return when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> {
                val kbd = when (inputRole) {
                    InputFieldRole.POS_AMOUNT -> "KeyboardType.Number"
                    InputFieldRole.EMAIL_USER -> "KeyboardType.Email"
                    InputFieldRole.PASSWORD_PIN -> "KeyboardType.Password"
                    InputFieldRole.URL_ENDPOINT -> "KeyboardType.Uri"
                    else -> "KeyboardType.Text"
                }
                val onSubmit = if (normalized.isEmpty()) {
                    "/* ${inputRole.label} */"
                } else {
                    normalized.joinToString("; ") { step -> formatKotlinActionCall(step, isInput = true, defaultMedia = mediaMime) }
                }
                """OutlinedTextField(value = "", onValueChange = { /* role:${inputRole.name} */ }, label = { Text("$cleanLabel") }, keyboardType = $kbd, onSubmit = { $onSubmit })"""
            }
            CodeLanguage.JAVA_ANDROID -> {
                val varSlug = cleanLabel.lowercase().replace(Regex("[^a-z0-9]"), "").take(8).ifBlank { "field" }
                val suffix = if (actionChain.isNotBlank()) " -> $actionChain" else ""
                """input_$varSlug.setHint("$cleanLabel"); // role:${inputRole.name}$suffix"""
            }
            CodeLanguage.SMALI -> {
                val suffix = if (actionChain.isNotBlank()) " -> $actionChain" else ""
                val smaliVal = escapeSmaliString("INPUT[${inputRole.name}]:$cleanLabel$suffix")
                """const-string v4, "$smaliVal""""
            }
            CodeLanguage.XML_LAYOUT -> {
                val inputTypeAttr = when (inputRole) {
                    InputFieldRole.POS_AMOUNT -> "numberDecimal"
                    InputFieldRole.EMAIL_USER -> "textEmailAddress"
                    InputFieldRole.PASSWORD_PIN -> "textPassword"
                    InputFieldRole.URL_ENDPOINT -> "textUri"
                    InputFieldRole.UPLOAD_PHOTO -> "uploadPhoto"
                    InputFieldRole.UPLOAD_VIDEO -> "uploadVideo"
                    InputFieldRole.UPLOAD_MEDIA_ALL -> "uploadMedia"
                    else -> "text"
                }
                val actionAttr = if (actionChain.isNotBlank()) """ android:onClick="${escapeXmlAttr(actionChain)}"""" else ""
                """<EditText android:hint="${escapeXmlAttr(cleanLabel)}" android:inputType="$inputTypeAttr"$actionAttr />"""
            }
            CodeLanguage.GRADLE_KTS -> """// Input[${inputRole.label}] "$cleanLabel" -> $actionChain"""
        }
    }

    fun buildSimpleNodeSnippet(
        language: CodeLanguage,
        nodeType: UiNodeType,
        label: String,
        isChecked: Boolean = true
    ): String {
        val cleanLabel = label.trim().ifBlank { nodeType.label }
        return when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> when (nodeType) {
                UiNodeType.HEADING -> """Text(text = "$cleanLabel", style = MaterialTheme.typography.headlineSmall)"""
                UiNodeType.TEXT -> """Text(text = "$cleanLabel")"""
                UiNodeType.CARD -> """Card { Text("$cleanLabel", modifier = Modifier.padding(12.dp)) }"""
                UiNodeType.SWITCH -> """Switch(checked = $isChecked, onCheckedChange = { /* "$cleanLabel" */ }); Text("$cleanLabel")"""
                UiNodeType.CHIP -> """FilterChip(selected = $isChecked, onClick = {}, label = { Text("$cleanLabel") })"""
                else -> """Text("$cleanLabel")"""
            }
            CodeLanguage.JAVA_ANDROID -> when (nodeType) {
                UiNodeType.SWITCH -> """switchToggle.setText("$cleanLabel"); // checked=$isChecked"""
                else -> """labelView.setText("$cleanLabel");"""
            }
            CodeLanguage.SMALI -> """const-string v1, "${escapeSmaliString(cleanLabel)}""""
            CodeLanguage.XML_LAYOUT -> when (nodeType) {
                UiNodeType.SWITCH -> """<Switch android:text="${escapeXmlAttr(cleanLabel)}" android:checked="$isChecked" />"""
                UiNodeType.CHIP -> """<Chip android:text="${escapeXmlAttr(cleanLabel)}" />"""
                else -> """<TextView android:text="${escapeXmlAttr(cleanLabel)}" />"""
            }
            CodeLanguage.GRADLE_KTS -> """// ${nodeType.label}: "$cleanLabel""""
        }
    }

    fun buildStringRuleSnippet(
        language: CodeLanguage,
        keyOrReg: String,
        value: String,
        ruleType: StringRuleType,
        boundAction: ButtonActionStep?,
        protectFlag: Boolean
    ): String {
        val cleanKey = keyOrReg.trim().ifBlank { if (language == CodeLanguage.SMALI) "v3" else "strFitur" }
        val cleanVal = value.trim().ifBlank { "Nilai String" }
        val actionSteps = listOfNotNull(boundAction?.takeIf { it.actionType != ButtonActionType.NONE })
        val normalizedAction = normalizeActions(actionSteps)
        val chain = formatActionChainPrefix(normalizedAction)
        val protectTag = if (protectFlag) " [PROTECTED_AES]" else ""

        return when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> {
                val safeKey = cleanKey.replace(Regex("[^a-zA-Z0-9_]"), "_").ifBlank { "strRule" }
                val actionCall = normalizedAction.firstOrNull()?.let { " // -> ${formatKotlinActionCall(it, isInput = false)}" } ?: ""
                if (ruleType == StringRuleType.UI_LABEL || normalizedAction.isNotEmpty()) {
                    """val $safeKey = "${cleanVal.replace("\"", "\\\"")}" // rule:${ruleType.name}$protectTag$actionCall"""
                } else {
                    """const val $safeKey = "${cleanVal.replace("\"", "\\\"")}" // rule:${ruleType.name}$protectTag"""
                }
            }
            CodeLanguage.JAVA_ANDROID -> {
                val safeKey = cleanKey.replace(Regex("[^a-zA-Z0-9_]"), "_").ifBlank { "strRule" }
                val actionCall = normalizedAction.firstOrNull()?.let { " // -> ${formatJavaActionCall(it)}" } ?: ""
                """String $safeKey = "${cleanVal.replace("\"", "\\\"")}"; // rule:${ruleType.name}$protectTag$actionCall"""
            }
            CodeLanguage.SMALI -> {
                val reg = if (cleanKey.matches(Regex("[vp]\\d+"))) cleanKey else "v3"
                val suffix = if (chain.isNotBlank()) " -> $chain" else ""
                val smaliStr = escapeSmaliString("$cleanVal$suffix")
                """const-string $reg, "$smaliStr" # rule:${ruleType.name}$protectTag"""
            }
            CodeLanguage.XML_LAYOUT -> {
                val resKey = cleanKey.lowercase().replace(Regex("[^a-z0-9_]"), "_").ifBlank { "str_custom" }
                val actionAttr = if (chain.isNotBlank()) """ android:onClick="${escapeXmlAttr(chain)}"""" else ""
                if (ruleType == StringRuleType.UI_LABEL || chain.isNotBlank()) {
                    """<TextView android:id="@+id/$resKey" android:text="${escapeXmlAttr(cleanVal)}"$actionAttr /> <!-- rule:${ruleType.name}$protectTag -->"""
                } else {
                    """<string name="$resKey">${escapeXmlAttr(cleanVal)}</string> <!-- rule:${ruleType.name}$protectTag -->"""
                }
            }
            CodeLanguage.GRADLE_KTS -> {
                val safeKey = cleanKey.uppercase().replace(Regex("[^A-Z0-9_]"), "_").ifBlank { "APP_STR" }
                """buildConfigField("String", "$safeKey", "\"${cleanVal.replace("\"", "\\\"")}\"") // rule:${ruleType.name}$protectTag"""
            }
        }
    }

    fun buildColorRuleSnippet(
        language: CodeLanguage,
        keyOrReg: String,
        hexColor: String,
        targetRule: ColorRuleTarget,
        boundAction: ButtonActionStep?
    ): String {
        val cleanHex = hexColor.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
            .uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
            .let { if (it.length == 6) "FF$it" else it.padStart(8, 'F').take(8) }
        val cleanKey = keyOrReg.trim().ifBlank { if (language == CodeLanguage.SMALI) "v4" else "accentColor" }
        val actionSteps = listOfNotNull(boundAction?.takeIf { it.actionType != ButtonActionType.NONE })
        val normalizedAction = normalizeActions(actionSteps)
        val chain = formatActionChainPrefix(normalizedAction)
        val actionNote = if (chain.isNotBlank()) " -> $chain" else ""

        return when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> {
                val safeKey = cleanKey.replace(Regex("[^a-zA-Z0-9_]"), "_").ifBlank { "customColor" }
                """val $safeKey = Color(0x$cleanHex) // target:${targetRule.name}$actionNote"""
            }
            CodeLanguage.JAVA_ANDROID -> {
                val safeKey = cleanKey.replace(Regex("[^a-zA-Z0-9_]"), "_").ifBlank { "customColor" }
                """int $safeKey = 0x$cleanHex; // target:${targetRule.name}$actionNote"""
            }
            CodeLanguage.SMALI -> {
                val reg = if (cleanKey.matches(Regex("[vp]\\d+"))) cleanKey else "v4"
                """const/high16 $reg, 0x$cleanHex # target:${targetRule.name}$actionNote"""
            }
            CodeLanguage.XML_LAYOUT -> {
                val resKey = cleanKey.lowercase().replace(Regex("[^a-z0-9_]"), "_").ifBlank { "canggi_color" }
                """<color name="$resKey">#$cleanHex</color> <!-- target:${targetRule.name}$actionNote -->"""
            }
            CodeLanguage.GRADLE_KTS -> {
                val safeKey = cleanKey.uppercase().replace(Regex("[^A-Z0-9_]"), "_").ifBlank { "THEME_COLOR" }
                """resValue("color", "$safeKey", "#$cleanHex") // target:${targetRule.name}$actionNote"""
            }
        }
    }

    fun buildReturnRuleSnippet(
        language: CodeLanguage,
        methodName: String,
        returnType: ReturnRuleType,
        returnValue: String,
        conditionRule: String,
        preReturnAction: ButtonActionStep?
    ): String {
        val cleanMethod = methodName.trim().replace(Regex("[^a-zA-Z0-9_]"), "").ifBlank { "checkRule" }
        val cleanVal = returnValue.trim()
        val steps = listOfNotNull(preReturnAction?.takeIf { it.actionType != ButtonActionType.NONE })
        val normalized = normalizeActions(steps)
        val chain = formatActionChainPrefix(normalized)
        val condTag = conditionRule.ifBlank { "Selalu Return" }

        return when (language) {
            CodeLanguage.SMALI -> {
                val preInvoke = if (chain.isNotBlank()) "    # hook_action -> $chain\n" else ""
                val body = when (returnType) {
                    ReturnRuleType.RETURN_VOID -> "    return-void"
                    ReturnRuleType.RETURN_TRUE -> "    const/4 v0, 0x1\n    return v0"
                    ReturnRuleType.RETURN_FALSE -> "    const/4 v0, 0x0\n    return v0"
                    ReturnRuleType.RETURN_INT -> {
                        val intVal = cleanVal.toIntOrNull() ?: 1
                        "    const/16 v0, 0x${intVal.toString(16)}\n    return v0"
                    }
                    ReturnRuleType.RETURN_STRING -> {
                        val s = escapeSmaliString(cleanVal.ifBlank { "OK" })
                        "    const-string v0, \"$s\"\n    return-object v0"
                    }
                    ReturnRuleType.RETURN_REDIRECT -> {
                        val target = escapeSmaliString("redirect:${cleanVal.ifBlank { "DetailScreen" }}")
                        "    const-string v0, \"$target\"\n    return-object v0"
                    }
                }
                "# Aturan Return [$condTag] untuk $cleanMethod\n$preInvoke$body"
            }
            CodeLanguage.KOTLIN_COMPOSE -> {
                val preCall = normalized.firstOrNull()?.let { "    ${formatKotlinActionCall(it, isInput = false)}\n" } ?: ""
                val (sigRet, retStmt) = when (returnType) {
                    ReturnRuleType.RETURN_VOID -> "Unit" to "return"
                    ReturnRuleType.RETURN_TRUE -> "Boolean" to "return true"
                    ReturnRuleType.RETURN_FALSE -> "Boolean" to "return false"
                    ReturnRuleType.RETURN_INT -> "Int" to "return ${cleanVal.toIntOrNull() ?: 200}"
                    ReturnRuleType.RETURN_STRING -> "String" to """return "${cleanVal.ifBlank { "OK" }.replace("\"", "\\\"")}""""
                    ReturnRuleType.RETURN_REDIRECT -> "String" to """navController.navigate("${cleanVal.ifBlank { "DetailScreen" }}"); return "${cleanVal.ifBlank { "DetailScreen" }}""""
                }
                """// Aturan: $condTag
fun $cleanMethod(): $sigRet {
$preCall    $retStmt
}"""
            }
            CodeLanguage.JAVA_ANDROID -> {
                val preCall = normalized.firstOrNull()?.let { "    ${formatJavaActionCall(it)}\n" } ?: ""
                val (jRet, retStmt) = when (returnType) {
                    ReturnRuleType.RETURN_VOID -> "void" to "return;"
                    ReturnRuleType.RETURN_TRUE -> "boolean" to "return true;"
                    ReturnRuleType.RETURN_FALSE -> "boolean" to "return false;"
                    ReturnRuleType.RETURN_INT -> "int" to "return ${cleanVal.toIntOrNull() ?: 200};"
                    ReturnRuleType.RETURN_STRING -> "String" to """return "${cleanVal.ifBlank { "OK" }.replace("\"", "\\\"")}";"""
                    ReturnRuleType.RETURN_REDIRECT -> "Intent" to """return new Intent(this, ${cleanVal.ifBlank { "Detail" }}Activity.class);"""
                }
                """// Aturan: $condTag
public $jRet $cleanMethod() {
$preCall    $retStmt
}"""
            }
            CodeLanguage.XML_LAYOUT -> {
                val actionAttr = if (chain.isNotBlank()) " action=\"${escapeXmlAttr(chain)}\"" else ""
                """<!-- ReturnRule [$condTag]: ${returnType.name} val="${escapeXmlAttr(cleanVal)}"$actionAttr -->"""
            }
            CodeLanguage.GRADLE_KTS -> {
                """// ReturnRule [$condTag] $cleanMethod -> ${returnType.name}($cleanVal)${if (chain.isNotBlank()) " | $chain" else ""}"""
            }
        }
    }

    private fun escapeXmlAttr(value: String): String = value
        .replace("\r", " ")
        .replace("\n", " ")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun unescapeXmlAttr(value: String): String = value
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")

    private fun escapeSmaliString(value: String): String = value
        .replace("\r", " ")
        .replace("\n", " ")
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

    private fun unescapeSmaliString(value: String): String = value
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")

    private fun normalizeActions(actions: List<ButtonActionStep>): List<ButtonActionStep> {
        return actions
            .filter { it.actionType != ButtonActionType.NONE }
            .map { step ->
                val t = step.target.replace("\r", " ").replace("\n", " ").trim().ifBlank { defaultTargetForAction(step.actionType) }
                val p = step.payload.replace("\r", " ").replace("\n", " ").trim().ifBlank { defaultPayloadForAction(step.actionType) }
                step.copy(target = t, payload = p)
            }
    }

    private fun formatKotlinActionCall(
        step: ButtonActionStep,
        isInput: Boolean,
        defaultMedia: String = ""
    ): String {
        val t = step.target
        val p = step.payload
        return when (step.actionType) {
            ButtonActionType.HTTP_POST -> if (isInput && step.payload.isBlank()) {
                """httpPost(url = "$t", body = it)"""
            } else {
                """httpPost(url = "$t", body = "${p.replace("\"", "\\\"")}")"""
            }
            ButtonActionType.HTTP_GET -> if (isInput) {
                """httpGet(url = "$t" + it)"""
            } else {
                """httpGet(url = "$t")"""
            }
            ButtonActionType.NAVIGATE_SCREEN -> """navController.navigate("$t")"""
            ButtonActionType.OPEN_URL -> """openUrl("$t")"""
            ButtonActionType.POPUP_DIALOG -> if (isInput && step.payload.isBlank()) {
                """showPopupDialog(title = "$t", message = it)"""
            } else {
                """showPopupDialog(title = "$t", message = "$p")"""
            }
            ButtonActionType.SHOW_MESSAGE -> """showToast("$t")"""
            ButtonActionType.RUN_FUNCTION -> """runAction("$t")"""
            ButtonActionType.TOGGLE_OVERLAY -> """toggleOverlay(size = "$t", enabled = true)"""
            ButtonActionType.OVERLAY_PLAY_STOP -> """overlayPlayStop(target = "$t")"""
            ButtonActionType.OVERLAY_REMOTE -> """overlayRemoteControl(profile = "$t")"""
            ButtonActionType.OVERLAY_AUTO_MACRO -> """overlayAutoMacro(interval = "$t")"""
            ButtonActionType.OVERLAY_QUICK_API -> """overlayQuickApi(url = "$t")"""
            ButtonActionType.UPLOAD_MEDIA -> """pickVisualMedia(type = "${p.ifBlank { defaultMedia.ifBlank { "ImageAndVideo" } }}", uploadUrl = "$t")"""
            ButtonActionType.NONE -> ""
        }
    }

    private fun formatJavaActionCall(step: ButtonActionStep): String {
        val t = step.target
        val p = step.payload
        return when (step.actionType) {
            ButtonActionType.HTTP_POST -> """ApiClient.post("$t", "${p.replace("\"", "\\\"")}");"""
            ButtonActionType.HTTP_GET -> """ApiClient.get("$t");"""
            ButtonActionType.NAVIGATE_SCREEN -> "startActivity(new Intent(this, ${t}Activity.class));"
            ButtonActionType.OPEN_URL -> """startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("$t")));"""
            ButtonActionType.POPUP_DIALOG -> """new AlertDialog.Builder(this).setTitle("$t").setMessage("$p").show();"""
            ButtonActionType.SHOW_MESSAGE -> """Toast.makeText(this, "$t", Toast.LENGTH_SHORT).show();"""
            ButtonActionType.RUN_FUNCTION -> """$t();"""
            ButtonActionType.TOGGLE_OVERLAY -> """OverlayManager.toggle("$t");"""
            ButtonActionType.OVERLAY_PLAY_STOP -> """OverlayManager.togglePlayStop("$t");"""
            ButtonActionType.OVERLAY_REMOTE -> """OverlayManager.openRemote("$t");"""
            ButtonActionType.OVERLAY_AUTO_MACRO -> """OverlayManager.startAutoMacro("$t");"""
            ButtonActionType.OVERLAY_QUICK_API -> """OverlayManager.triggerQuickApi("$t");"""
            ButtonActionType.UPLOAD_MEDIA -> """MediaPicker.pickAndUpload("$t", "$p");"""
            ButtonActionType.NONE -> ""
        }
    }

    private fun formatActionChainPrefix(actions: List<ButtonActionStep>): String {
        return actions
            .filter { it.actionType != ButtonActionType.NONE }
            .map { actionToPrefix(it.actionType, it.target, it.payload) }
            .filter { it.isNotBlank() }
            .joinToString(" && ")
    }

    private fun actionToPrefix(actionType: ButtonActionType, target: String, payload: String): String {
        return when (actionType) {
            ButtonActionType.HTTP_POST -> if (payload.isNotBlank()) "post:$target|$payload" else "post:$target"
            ButtonActionType.HTTP_GET -> "get:$target"
            ButtonActionType.NAVIGATE_SCREEN -> "redirect:$target"
            ButtonActionType.OPEN_URL -> "url:$target"
            ButtonActionType.POPUP_DIALOG -> if (payload.isNotBlank()) "popup:$target|$payload" else "popup:$target"
            ButtonActionType.SHOW_MESSAGE -> "toast:$target"
            ButtonActionType.RUN_FUNCTION -> "call:$target"
            ButtonActionType.TOGGLE_OVERLAY -> "overlay:$target"
            ButtonActionType.OVERLAY_PLAY_STOP -> "playstop:$target"
            ButtonActionType.OVERLAY_REMOTE -> "remote:$target"
            ButtonActionType.OVERLAY_AUTO_MACRO -> "macro:$target"
            ButtonActionType.OVERLAY_QUICK_API -> "api:$target"
            ButtonActionType.UPLOAD_MEDIA -> if (payload.isNotBlank()) "upload:$target|$payload" else "upload:$target"
            ButtonActionType.NONE -> ""
        }
    }

    /**
     * Parses UI widgets and text nodes from Kotlin, Java, Smali, XML, or Gradle
     * for live Code-to-Visual Canvas rendering.
     */
    fun parseUiNodesFromCode(code: String, language: CodeLanguage): List<ParsedUiNode> {
        val nodes = mutableListOf<ParsedUiNode>()
        var idx = 0

        when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> {
                val lines = code.lines()
                var insideButton = false
                var buttonStartLine = -1
                val pendingBtnActions = mutableListOf<ButtonActionStep>()
                var insideCard = false
                var cardStartLine = -1
                val textRegex = Regex("""Text\(\s*(?:text\s*=\s*)?"([^"]+)"""")

                for (lineIdx in lines.indices) {
                    val trimmed = lines[lineIdx].trim()
                    val inlineText = textRegex.find(trimmed)?.groupValues?.get(1)

                    if (trimmed.startsWith("Button(") || trimmed.startsWith("OutlinedButton(")) {
                        val actions = extractAllButtonActions(trimmed)
                        if (inlineText != null) {
                            nodes.add(
                                makeNodeFromActions(
                                    id = "node_${idx++}",
                                    type = UiNodeType.BUTTON,
                                    label = inlineText,
                                    actions = actions,
                                    startLine = lineIdx,
                                    endLine = lineIdx
                                )
                            )
                        } else {
                            insideButton = true
                            buttonStartLine = lineIdx
                            pendingBtnActions.clear()
                            pendingBtnActions.addAll(actions)
                        }
                        continue
                    } else if (insideButton && (
                            trimmed.contains("navigate(") ||
                                trimmed.contains("showToast(") ||
                                trimmed.contains("openUrl(") ||
                                trimmed.contains("runAction(") ||
                                trimmed.contains("httpPost(") ||
                                trimmed.contains("httpGet(") ||
                                trimmed.contains("showPopupDialog(") ||
                                trimmed.contains("toggleOverlay(") ||
                                trimmed.contains("overlayPlayStop(") ||
                                trimmed.contains("overlayRemoteControl(") ||
                                trimmed.contains("overlayAutoMacro(") ||
                                trimmed.contains("overlayQuickApi(") ||
                                trimmed.contains("pickVisualMedia(")
                            )
                    ) {
                        pendingBtnActions.addAll(extractAllButtonActions(trimmed))
                        continue
                    } else if (trimmed.startsWith("Card(") || trimmed.startsWith("Card {") || trimmed.startsWith("Card{")) {
                        if (inlineText != null) {
                            nodes.add(
                                ParsedUiNode(
                                    id = "node_${idx++}",
                                    type = UiNodeType.CARD,
                                    label = inlineText,
                                    sourceStartLine = lineIdx,
                                    sourceEndLine = lineIdx
                                )
                            )
                        } else {
                            insideCard = true
                            cardStartLine = lineIdx
                        }
                        continue
                    } else if (trimmed.startsWith("OutlinedTextField(") || trimmed.startsWith("TextField(")) {
                        val role = detectInputRole(trimmed)
                        val submitActions = extractAllButtonActions(trimmed)
                        nodes.add(
                            makeNodeFromActions(
                                id = "node_${idx++}",
                                type = UiNodeType.INPUT,
                                label = inlineText ?: "Kolom Input",
                                actions = submitActions,
                                inputRole = role,
                                startLine = lineIdx,
                                endLine = lineIdx
                            )
                        )
                        continue
                    } else if (trimmed.startsWith("Switch(")) {
                        val checked = !trimmed.contains("checked = false")
                        nodes.add(
                            ParsedUiNode(
                                id = "node_${idx++}",
                                type = UiNodeType.SWITCH,
                                label = inlineText ?: "Pengaturan Saklar",
                                isChecked = checked,
                                sourceStartLine = lineIdx,
                                sourceEndLine = lineIdx
                            )
                        )
                        continue
                    } else if (trimmed.startsWith("FilterChip(") || trimmed.startsWith("AssistChip(")) {
                        nodes.add(
                            ParsedUiNode(
                                id = "node_${idx++}",
                                type = UiNodeType.CHIP,
                                label = inlineText ?: "Chip Aksi",
                                sourceStartLine = lineIdx,
                                sourceEndLine = lineIdx
                            )
                        )
                        continue
                    }

                    if (inlineText != null) {
                        if (insideButton) {
                            insideButton = false
                            val endLine = if (lineIdx + 1 < lines.size && lines[lineIdx + 1].trim() == "}") lineIdx + 1 else lineIdx
                            nodes.add(
                                makeNodeFromActions(
                                    id = "node_${idx++}",
                                    type = UiNodeType.BUTTON,
                                    label = inlineText,
                                    actions = pendingBtnActions.toList(),
                                    startLine = buttonStartLine.coerceAtLeast(0),
                                    endLine = endLine
                                )
                            )
                            pendingBtnActions.clear()
                            buttonStartLine = -1
                        } else if (insideCard) {
                            insideCard = false
                            val endLine = if (lineIdx + 1 < lines.size && lines[lineIdx + 1].trim() == "}") lineIdx + 1 else lineIdx
                            nodes.add(
                                ParsedUiNode(
                                    id = "node_${idx++}",
                                    type = UiNodeType.CARD,
                                    label = inlineText,
                                    sourceStartLine = cardStartLine.coerceAtLeast(0),
                                    sourceEndLine = endLine
                                )
                            )
                            cardStartLine = -1
                        } else {
                            val type = if (idx == 0 || trimmed.contains("headline", ignoreCase = true) || trimmed.contains("title", ignoreCase = true)) {
                                UiNodeType.HEADING
                            } else {
                                UiNodeType.TEXT
                            }
                            nodes.add(
                                ParsedUiNode(
                                    id = "node_${idx++}",
                                    type = type,
                                    label = inlineText,
                                    sourceStartLine = lineIdx,
                                    sourceEndLine = lineIdx
                                )
                            )
                        }
                    }
                }
            }

            CodeLanguage.JAVA_ANDROID -> {
                Regex("""setTitle\(\s*(?:"([^"]+)"|([A-Z_]+))\s*\)""").find(code)?.let { m ->
                    val label = m.groupValues[1].ifBlank { "MainActivity Title" }
                    val line = lineNumberAt(code, m.range.first)
                    nodes.add(ParsedUiNode("node_${idx++}", UiNodeType.HEADING, label, sourceStartLine = line, sourceEndLine = line))
                }
                val varActions = LinkedHashMap<String, List<ButtonActionStep>>()
                val varClickEndLines = LinkedHashMap<String, Int>()
                Regex("""(\w+)\.setOnClickListener\(([^\n]+)\);""").findAll(code).forEach { m ->
                    val varName = m.groupValues[1]
                    varActions[varName] = extractAllButtonActions(m.groupValues[2])
                    varClickEndLines[varName] = lineNumberAt(code, m.range.last)
                }
                Regex("""(\w+)\.setText\(\s*"([^"]+)"\s*\);?""").findAll(code).forEach { m ->
                    val rawVar = m.groupValues[1]
                    val varName = rawVar.lowercase()
                    val textVal = m.groupValues[2]
                    val startLine = lineNumberAt(code, m.range.first)
                    val endLine = maxOf(lineNumberAt(code, m.range.last), varClickEndLines[rawVar] ?: startLine)
                    val isBtn = varName.contains("btn") || varName.contains("button")
                    val type = when {
                        isBtn -> UiNodeType.BUTTON
                        varName.contains("switch") -> UiNodeType.SWITCH
                        else -> UiNodeType.TEXT
                    }
                    val actions = if (isBtn) varActions[rawVar].orEmpty() else emptyList()
                    nodes.add(
                        makeNodeFromActions(
                            id = "node_${idx++}",
                            type = type,
                            label = textVal,
                            actions = actions,
                            startLine = startLine,
                            endLine = endLine
                        )
                    )
                }
                Regex("""(\w+)\.setHint\(\s*"([^"]+)"\s*\);([^\n]*)""").findAll(code).forEach { m ->
                    val hint = m.groupValues[2]
                    val trailing = m.groupValues[3]
                    val role = detectInputRole(trailing)
                    val actions = if (trailing.contains("->")) parseActionChainPrefix(trailing.substringAfter("->")) else emptyList()
                    val line = lineNumberAt(code, m.range.first)
                    nodes.add(
                        makeNodeFromActions(
                            id = "node_${idx++}",
                            type = UiNodeType.INPUT,
                            label = hint,
                            actions = actions,
                            inputRole = role,
                            startLine = line,
                            endLine = line
                        )
                    )
                }
            }

            CodeLanguage.SMALI -> {
                Regex("""const-string\s+[vp]\d+,\s*"((?:[^"\\]|\\.)*)"""").findAll(code).forEach { m ->
                    val rawText = unescapeSmaliString(m.groupValues[1])
                    val line = lineNumberAt(code, m.range.first)
                    if (rawText.startsWith("INPUT[")) {
                        val roleStr = rawText.substringAfter("INPUT[").substringBefore("]")
                        val role = runCatching { InputFieldRole.valueOf(roleStr) }.getOrDefault(InputFieldRole.TEXT_FORM)
                        val body = rawText.substringAfter("]:")
                        val label = body.substringBefore("->").trim()
                        val actions = if (body.contains("->")) parseActionChainPrefix(body.substringAfter("->")) else emptyList()
                        nodes.add(
                            makeNodeFromActions(
                                id = "node_${idx++}",
                                type = UiNodeType.INPUT,
                                label = label,
                                secondaryText = "Smali Input",
                                actions = actions,
                                inputRole = role,
                                startLine = line,
                                endLine = line
                            )
                        )
                    } else if (rawText.contains("->")) {
                        val label = rawText.substringBefore("->").trim()
                        val targetSpec = rawText.substringAfter("->").trim()
                        val actions = parseActionChainPrefix(targetSpec)
                        nodes.add(
                            makeNodeFromActions(
                                id = "node_${idx++}",
                                type = UiNodeType.BUTTON,
                                label = label,
                                secondaryText = "Smali const-string",
                                actions = actions,
                                startLine = line,
                                endLine = line
                            )
                        )
                    } else {
                        val type = when {
                            idx == 0 -> UiNodeType.HEADING
                            rawText.length <= 16 -> UiNodeType.BUTTON
                            else -> UiNodeType.TEXT
                        }
                        nodes.add(
                            ParsedUiNode(
                                id = "node_${idx++}",
                                type = type,
                                label = rawText,
                                secondaryText = "Smali const-string",
                                sourceStartLine = line,
                                sourceEndLine = line
                            )
                        )
                    }
                }
            }

            CodeLanguage.XML_LAYOUT -> {
                Regex("""<(TextView|Button|EditText|Switch|Chip)([^>]*)>""").findAll(code).forEach { m ->
                    val tag = m.groupValues[1]
                    val attrs = m.groupValues[2]
                    val rawValue = Regex("""(?:android:text|android:hint)\s*=\s*"([^"]+)"""").find(attrs)?.groupValues?.get(1)
                        ?: return@forEach
                    val value = unescapeXmlAttr(rawValue)
                    val onClick = Regex("""android:onClick\s*=\s*"([^"]+)"""").find(attrs)?.groupValues?.get(1)?.let { unescapeXmlAttr(it) }
                    val actions = if ((tag == "Button" || tag == "EditText") && onClick != null) parseActionChainPrefix(onClick) else emptyList()
                    val role = if (tag == "EditText") detectInputRole(attrs) else InputFieldRole.TEXT_FORM
                    val checked = !attrs.contains("""android:checked="false"""")
                    val type = when (tag) {
                        "Button" -> UiNodeType.BUTTON
                        "EditText" -> UiNodeType.INPUT
                        "Switch" -> UiNodeType.SWITCH
                        "Chip" -> UiNodeType.CHIP
                        else -> if (idx == 0) UiNodeType.HEADING else UiNodeType.TEXT
                    }
                    val startLine = lineNumberAt(code, m.range.first)
                    val endLine = lineNumberAt(code, m.range.last)
                    nodes.add(
                        makeNodeFromActions(
                            id = "node_${idx++}",
                            type = type,
                            label = value,
                            isChecked = checked,
                            actions = actions,
                            inputRole = role,
                            startLine = startLine,
                            endLine = endLine
                        )
                    )
                }
            }

            CodeLanguage.GRADLE_KTS -> {
                val appId = Regex("""applicationId\s*=\s*"([^"]+)"""").find(code)?.groupValues?.get(1) ?: "com.app"
                val minSdk = Regex("""minSdk\s*=\s*(\d+)""").find(code)?.groupValues?.get(1) ?: "24"
                val targetSdk = Regex("""targetSdk\s*=\s*(\d+)""").find(code)?.groupValues?.get(1) ?: "35"
                val vName = Regex("""versionName\s*=\s*"([^"]+)"""").find(code)?.groupValues?.get(1) ?: "1.0"
                nodes.add(ParsedUiNode("node_${idx++}", UiNodeType.HEADING, appId))
                nodes.add(ParsedUiNode("node_${idx++}", UiNodeType.CARD, "Konfigurasi SDK", secondaryText = "minSdk $minSdk • targetSdk $targetSdk"))
                nodes.add(ParsedUiNode("node_${idx++}", UiNodeType.CHIP, "v$vName"))
            }
        }

        return nodes.take(16)
    }

    fun replaceUiNodeInCode(
        code: String,
        node: ParsedUiNode,
        newSnippet: String
    ): String {
        val lines = code.lines().toMutableList()
        val start = node.sourceStartLine
        val end = node.sourceEndLine
        if (start < 0 || end < start || end >= lines.size) {
            return if (code.isBlank()) newSnippet else "$code\n$newSnippet"
        }
        val indent = lines[start].takeWhile { it == ' ' || it == '\t' }
        val indentedNewLines = newSnippet.lines().mapIndexed { i, l ->
            if (i == 0 || l.isNotBlank()) "$indent$l" else l
        }
        for (i in end downTo start) {
            lines.removeAt(i)
        }
        lines.addAll(start, indentedNewLines)
        return lines.joinToString("\n")
    }

    fun deleteUiNodeInCode(code: String, node: ParsedUiNode): String {
        val lines = code.lines().toMutableList()
        val start = node.sourceStartLine
        val end = node.sourceEndLine
        if (start < 0 || end < start || end >= lines.size) return code
        for (i in end downTo start) {
            lines.removeAt(i)
        }
        return lines.joinToString("\n")
    }

    private fun lineNumberAt(text: String, charIndex: Int): Int {
        var line = 0
        val limit = charIndex.coerceIn(0, text.length)
        for (i in 0 until limit) {
            if (text[i] == '\n') line++
        }
        return line
    }

    private fun makeNodeFromActions(
        id: String,
        type: UiNodeType,
        label: String,
        secondaryText: String? = null,
        isChecked: Boolean = true,
        actions: List<ButtonActionStep>,
        inputRole: InputFieldRole = InputFieldRole.TEXT_FORM,
        startLine: Int = -1,
        endLine: Int = -1
    ): ParsedUiNode {
        val valid = actions.filter { it.actionType != ButtonActionType.NONE }
        val primary = valid.firstOrNull()
        val extras = if (valid.size > 1) valid.drop(1) else emptyList()
        return ParsedUiNode(
            id = id,
            type = type,
            label = label,
            secondaryText = secondaryText,
            isChecked = isChecked,
            actionType = primary?.actionType ?: ButtonActionType.NONE,
            actionTarget = primary?.target ?: "",
            actionPayload = primary?.payload ?: "",
            inputRole = inputRole,
            extraActions = extras,
            sourceStartLine = startLine,
            sourceEndLine = endLine
        )
    }

    private fun detectInputRole(raw: String): InputFieldRole {
        val lower = raw.lowercase()
        return when {
            lower.contains("upload_photo") || lower.contains("uploadphoto") || lower.contains("imageonly") -> InputFieldRole.UPLOAD_PHOTO
            lower.contains("upload_video") || lower.contains("uploadvideo") || lower.contains("videoonly") -> InputFieldRole.UPLOAD_VIDEO
            lower.contains("upload_media_all") || lower.contains("uploadmedia") || lower.contains("imageandvideo") -> InputFieldRole.UPLOAD_MEDIA_ALL
            lower.contains("pos_amount") || lower.contains("numberdecimal") || lower.contains("keyboardtype.number") -> InputFieldRole.POS_AMOUNT
            lower.contains("search_get") || lower.contains("search") || lower.contains("httpget(") -> InputFieldRole.SEARCH_GET
            lower.contains("password_pin") || lower.contains("textpassword") || lower.contains("keyboardtype.password") -> InputFieldRole.PASSWORD_PIN
            lower.contains("email_user") || lower.contains("textemail") || lower.contains("keyboardtype.email") -> InputFieldRole.EMAIL_USER
            lower.contains("url_endpoint") || lower.contains("texturi") || lower.contains("keyboardtype.uri") -> InputFieldRole.URL_ENDPOINT
            else -> InputFieldRole.TEXT_FORM
        }
    }

    private fun extractAllButtonActions(snippet: String): List<ButtonActionStep> {
        val matches = mutableListOf<Pair<Int, ButtonActionStep>>()

        Regex("""toggleOverlay\(\s*(?:size\s*=\s*)?"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.TOGGLE_OVERLAY, m.groupValues[1], ""))
        }
        Regex("""OverlayManager\.toggle\(\s*"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.TOGGLE_OVERLAY, m.groupValues[1], ""))
        }
        Regex("""overlayPlayStop\(\s*(?:target\s*=\s*)?"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_PLAY_STOP, m.groupValues[1], ""))
        }
        Regex("""OverlayManager\.togglePlayStop\(\s*"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_PLAY_STOP, m.groupValues[1], ""))
        }
        Regex("""overlayRemoteControl\(\s*(?:profile\s*=\s*)?"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_REMOTE, m.groupValues[1], ""))
        }
        Regex("""OverlayManager\.openRemote\(\s*"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_REMOTE, m.groupValues[1], ""))
        }
        Regex("""overlayAutoMacro\(\s*(?:interval\s*=\s*)?"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_AUTO_MACRO, m.groupValues[1], "AutoTapScroll"))
        }
        Regex("""OverlayManager\.startAutoMacro\(\s*"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_AUTO_MACRO, m.groupValues[1], "AutoTapScroll"))
        }
        Regex("""overlayQuickApi\(\s*(?:url\s*=\s*)?"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_QUICK_API, m.groupValues[1], ""))
        }
        Regex("""OverlayManager\.triggerQuickApi\(\s*"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.OVERLAY_QUICK_API, m.groupValues[1], ""))
        }
        Regex("""pickVisualMedia\(\s*(?:type\s*=\s*)?"([^"]+)"(?:,\s*(?:uploadUrl\s*=\s*)?"([^"]*)")?""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.UPLOAD_MEDIA, m.groupValues[2], m.groupValues[1]))
        }
        Regex("""MediaPicker\.pickAndUpload\(\s*"([^"]+)"(?:,\s*"([^"]*)")?""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.UPLOAD_MEDIA, m.groupValues[1], m.groupValues[2]))
        }
        Regex("""httpPost\(\s*(?:url\s*=\s*)?"([^"]+)"(?:,\s*(?:body\s*=\s*)?(?:"((?:[^"\\]|\\.)*)"|it))?""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.HTTP_POST, m.groupValues[1], m.groupValues[2].replace("\\\"", "\"")))
        }
        Regex("""ApiClient\.post\(\s*"([^"]+)"(?:,\s*"((?:[^"\\]|\\.)*)")?""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.HTTP_POST, m.groupValues[1], m.groupValues[2].replace("\\\"", "\"")))
        }
        Regex("""httpGet\(\s*(?:url\s*=\s*)?"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.HTTP_GET, m.groupValues[1], ""))
        }
        Regex("""ApiClient\.get\(\s*"([^"]+)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.HTTP_GET, m.groupValues[1], ""))
        }
        Regex("""showPopupDialog\(\s*(?:title\s*=\s*)?"([^"]+)"(?:,\s*(?:message\s*=\s*)?(?:"([^"]*)"|it))?""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.POPUP_DIALOG, m.groupValues[1], m.groupValues[2]))
        }
        Regex("""setTitle\(\s*"([^"]+)"\s*\)\.setMessage\(\s*"([^"]*)"""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.POPUP_DIALOG, m.groupValues[1], m.groupValues[2]))
        }
        Regex("""navigate\(\s*"([^"]+)"\s*\)""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.NAVIGATE_SCREEN, m.groupValues[1], ""))
        }
        Regex("""Intent\([^,]+,\s*(\w+)\.class\)""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.NAVIGATE_SCREEN, m.groupValues[1], ""))
        }
        Regex("""(?:showToast|showSnackbar)\(\s*"([^"]+)"\s*\)|Toast\.makeText\([^,]+,\s*"([^"]+)"""").findAll(snippet).forEach { m ->
            val msg = m.groupValues[1].ifBlank { m.groupValues[2] }
            if (msg.isNotBlank()) matches.add(m.range.first to ButtonActionStep(ButtonActionType.SHOW_MESSAGE, msg, ""))
        }
        Regex("""openUrl\(\s*"([^"]+)"\s*\)|Uri\.parse\(\s*"([^"]+)"\s*\)""").findAll(snippet).forEach { m ->
            val url = m.groupValues[1].ifBlank { m.groupValues[2] }
            if (url.isNotBlank()) matches.add(m.range.first to ButtonActionStep(ButtonActionType.OPEN_URL, url, ""))
        }
        Regex("""runAction\(\s*"([^"]+)"\s*\)""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.RUN_FUNCTION, m.groupValues[1], ""))
        }
        Regex("""->\s*([a-zA-Z0-9_]+)\(\)""").findAll(snippet).forEach { m ->
            matches.add(m.range.first to ButtonActionStep(ButtonActionType.RUN_FUNCTION, m.groupValues[1], ""))
        }

        return matches.sortedBy { it.first }.map { it.second }
    }

    private fun parseActionChainPrefix(rawSpec: String): List<ButtonActionStep> {
        return rawSpec.split("&&")
            .map { parseActionPrefix(it) }
            .filter { it.actionType != ButtonActionType.NONE }
    }

    private fun parseActionPrefix(rawSpec: String): ButtonActionStep {
        val trimmed = rawSpec.trim()
        val mainPart = trimmed.substringBefore("|").trim()
        val payloadPart = if (trimmed.contains("|")) trimmed.substringAfter("|").trim() else ""
        return when {
            mainPart.startsWith("post:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.HTTP_POST, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("get:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.HTTP_GET, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("popup:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.POPUP_DIALOG, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("redirect:", ignoreCase = true) || mainPart.startsWith("navigate:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.NAVIGATE_SCREEN, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("toast:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.SHOW_MESSAGE, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("url:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.OPEN_URL, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("call:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.RUN_FUNCTION, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("overlay:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.TOGGLE_OVERLAY, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("playstop:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.OVERLAY_PLAY_STOP, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("remote:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.OVERLAY_REMOTE, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("macro:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.OVERLAY_AUTO_MACRO, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("api:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.OVERLAY_QUICK_API, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.startsWith("upload:", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.UPLOAD_MEDIA, mainPart.substringAfter(":").trim(), payloadPart)
            mainPart.isNotBlank() && !mainPart.equals("onButtonClick", ignoreCase = true) ->
                ButtonActionStep(ButtonActionType.NAVIGATE_SCREEN, mainPart, payloadPart)
            else -> ButtonActionStep(ButtonActionType.NONE, "", "")
        }
    }

    /**
     * Parses edits made inside Kotlin, Java, Smali, XML, or Gradle back into the live visual snapshot.
     */
    fun parseCodeBackToVisual(code: String, current: ApkProjectSnapshot): ApkProjectSnapshot {
        var next = current

        val appNameMatch = Regex("""(?:appName|APP_NAME|applicationId)\s*=\s*"([^"]+)"""").find(code)
        val xmlAppName = Regex("""<string name="app_name">([^<]+)</string>""").find(code)
        val resolvedAppName = when {
            code.contains("const val appName") || code.contains("APP_NAME") -> appNameMatch?.groupValues?.get(1)
            xmlAppName != null -> xmlAppName.groupValues[1]
            else -> Regex("""const-string v0,\s*"([^"]+)"""").find(code)?.groupValues?.get(1)
        }
        if (!resolvedAppName.isNullOrBlank()) {
            next = next.copy(appName = resolvedAppName.trim())
        }

        val pkgMatch = Regex("""(?:packageName|applicationId|namespace)\s*=\s*"([a-zA-Z0-9_.]+)"""").find(code)
            ?: Regex("""^\s*package\s+([a-zA-Z0-9_.]+)\s*;?""", RegexOption.MULTILINE).find(code)
        pkgMatch?.groupValues?.get(1)?.takeIf { it.contains('.') }?.let { pkg ->
            next = next.copy(packageName = pkg)
        }

        Regex("""(?:versionName|VERSION_NAME)\s*=\s*"([^"]+)"""").find(code)?.groupValues?.get(1)?.let { v ->
            next = next.copy(versionName = v)
        }
        Regex("""(?:versionCode|VERSION_CODE)\s*=\s*(\d+)""").find(code)?.groupValues?.get(1)?.toIntOrNull()?.let { vc ->
            next = next.copy(versionCode = vc)
        }

        parseHexColor(code, listOf("primaryColor", "PRIMARY_COLOR", "colorPrimary"))?.let { c ->
            next = next.copy(primaryColor = c)
        }
        parseHexColor(code, listOf("secondaryColor", "SECONDARY_COLOR", "colorSecondary"))?.let { c ->
            next = next.copy(secondaryColor = c)
        }
        parseHexColor(code, listOf("accentColor", "colorAccent"))?.let { c ->
            next = next.copy(accentColor = c)
        }
        parseHexColor(code, listOf("surfaceColor", "colorSurface"))?.let { c ->
            next = next.copy(surfaceColor = c)
        }

        val radiusMatch = Regex("""cornerRadiusDp\s*=\s*(\d+)""").find(code)
            ?: Regex("""CORNER_RADIUS_DP\s*=\s*(\d+)""").find(code)
            ?: Regex("""canggi_corner_radius">(\d+)dp""").find(code)
        radiusMatch?.groupValues?.get(1)?.toFloatOrNull()?.let { r ->
            next = next.copy(cornerRadiusDp = r.coerceIn(4f, 28f))
        }

        return next
    }

    private fun parseHexColor(code: String, keys: List<String>): Long? {
        for (key in keys) {
            val hexMatch = Regex("""$key[^0-9A-Fa-f#x]*?(?:0x|#)([0-9A-Fa-f]{6,8})""").find(code)
            if (hexMatch != null) {
                val raw = hexMatch.groupValues[1]
                val full = if (raw.length == 6) "FF$raw" else raw
                val parsed = full.toLongOrNull(16)
                if (parsed != null) return parsed
            }
        }
        return null
    }

    private fun formatHex8(color: Long): String {
        val hex = color.toUInt().toString(16).uppercase().padStart(8, '0')
        return "0x$hex"
    }
}
