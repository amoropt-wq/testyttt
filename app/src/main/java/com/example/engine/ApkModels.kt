package com.example.engine

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector

enum class ProjectSourceType(val label: String) {
    IMPORTED_APK("APK Impor"),
    BLUEPRINT_UTILITY("Blueprint Utilitas"),
    BLUEPRINT_COMMERCE("Blueprint Toko POS"),
    BLUEPRINT_MEDIA("Blueprint Media"),
    BLUEPRINT_GAME("Blueprint Game")
}

enum class StudioTool(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    LAYERS("layers", "Lapisan", Icons.Filled.Layers),
    CODE("code", "Kode", Icons.Filled.Code),
    OVERLAY("overlay", "Overlay", Icons.Filled.PictureInPictureAlt),
    SHIELD("shield", "Perisai", Icons.Filled.Lock),
    TERMINAL("terminal", "Terminal", Icons.Filled.Terminal),
    ADJUST("adjust", "Sesuaikan", Icons.Filled.Tune),
    COLOR("color", "Warna", Icons.Filled.Palette),
    ICON("icon", "Ikon", Icons.Filled.Image),
    TRANSLATE("translate", "Terjemah", Icons.Filled.Translate),
    SIGNING("signing", "Tanda Tangan", Icons.Filled.VerifiedUser),
    EXPORT("export", "Ekspor", Icons.Filled.FileDownload)
}

enum class CodeLanguage(val label: String, val extension: String) {
    KOTLIN_COMPOSE("Kotlin", "kt"),
    JAVA_ANDROID("Java", "java"),
    SMALI("Smali", "smali"),
    XML_LAYOUT("XML", "xml"),
    GRADLE_KTS("Gradle", "gradle.kts")
}

enum class SigningMode(val label: String) {
    STUDIO_DEBUG("Debug Studio"),
    CUSTOM_GENERATED("Keystore Baru"),
    IMPORTED_KEYSTORE("Impor Keystore")
}

enum class SigningAlgorithm(val label: String, val jcaName: String, val keyType: String) {
    RSA_2048("RSA 2048 (SHA-256)", "SHA256withRSA", "RSA"),
    RSA_4096("RSA 4096 (SHA-512)", "SHA512withRSA", "RSA"),
    ECDSA_256("ECDSA P-256 (SHA-256)", "SHA256withECDSA", "EC")
}

data class SigningConfig(
    val enabled: Boolean = true,
    val mode: SigningMode = SigningMode.STUDIO_DEBUG,
    val algorithm: SigningAlgorithm = SigningAlgorithm.RSA_2048,
    val keyAlias: String = "canggi_release",
    val commonName: String = "Canggi Studio Developer",
    val organization: String = "Canggi Labs",
    val countryCode: String = "ID",
    val validityYears: Int = 25,
    val v1JarSigning: Boolean = true,
    val v2SchemeEnabled: Boolean = true,
    val v3SchemeEnabled: Boolean = true,
    val sha256Fingerprint: String = "",
    val sha1Fingerprint: String = "",
    val privateKeyPath: String? = null,
    val importedKeystoreLabel: String? = null
)

data class DexSummary(
    val dexPath: String,
    val version: String,
    val fileSizeBytes: Int,
    val stringCount: Int,
    val typeCount: Int,
    val methodCount: Int,
    val classCount: Int,
    val sampleClasses: List<String>
)

data class TerminalEntry(
    val id: String,
    val command: String,
    val output: String,
    val isError: Boolean = false
)

enum class UiNodeType(val label: String) {
    HEADING("Judul"),
    TEXT("Teks"),
    BUTTON("Tombol"),
    INPUT("Input"),
    CARD("Kartu"),
    SWITCH("Saklar"),
    CHIP("Chip")
}

enum class ButtonActionType(val label: String) {
    NONE("Tanpa Aksi"),
    HTTP_POST("POST / POS API"),
    HTTP_GET("GET Ambil Data"),
    NAVIGATE_SCREEN("Redirect / Layar"),
    OPEN_URL("Buka URL"),
    POPUP_DIALOG("Pop-Up Dialog"),
    SHOW_MESSAGE("Toast / Pesan"),
    RUN_FUNCTION("Fungsi Lokal"),
    TOGGLE_OVERLAY("Aktifkan Overlay"),
    OVERLAY_PLAY_STOP("Overlay Play/Stop"),
    OVERLAY_REMOTE("Overlay Remote"),
    OVERLAY_AUTO_MACRO("Overlay Auto-Tap"),
    OVERLAY_QUICK_API("Overlay Webhook API"),
    UPLOAD_MEDIA("Upload Foto/Video")
}

fun ButtonActionType.isOverlayAction(): Boolean =
    this == ButtonActionType.TOGGLE_OVERLAY ||
        this == ButtonActionType.OVERLAY_PLAY_STOP ||
        this == ButtonActionType.OVERLAY_REMOTE ||
        this == ButtonActionType.OVERLAY_AUTO_MACRO ||
        this == ButtonActionType.OVERLAY_QUICK_API

enum class InputFieldRole(val label: String) {
    TEXT_FORM("Teks Formulir"),
    SEARCH_GET("Pencarian (GET)"),
    POS_AMOUNT("POS / Harga & Qty"),
    EMAIL_USER("Email / Akun"),
    PASSWORD_PIN("Password / PIN"),
    URL_ENDPOINT("Alamat URL / API"),
    UPLOAD_PHOTO("Upload Foto"),
    UPLOAD_VIDEO("Upload Video"),
    UPLOAD_MEDIA_ALL("Upload Foto & Video")
}

enum class OverlayControlMode(val label: String) {
    PLAY_STOP("Play / Stop"),
    REMOTE_DPAD("Remote Kontrol"),
    AUTO_MACRO("Auto-Tap & Scroll"),
    QUICK_API("Webhook API"),
    FLOATING_NOTE("Catatan Mengambang"),
    MEDIA_UPLOAD("Upload Media")
}

data class OverlayConfig(
    val enabled: Boolean = false,
    val controlMode: OverlayControlMode = OverlayControlMode.PLAY_STOP,
    val widthDp: Float = 224f,
    val heightDp: Float = 148f,
    val opacity: Float = 0.94f,
    val cornerRadiusDp: Float = 18f,
    val isPlaying: Boolean = false,
    val activeRemoteKey: String = "SIAP",
    val macroIntervalSec: Int = 2,
    val macroRunning: Boolean = false,
    val macroCycleCount: Int = 0,
    val quickApiUrl: String = "https://api.example.com/pos/ping",
    val noteText: String = "Catatan cepat overlay aktif..."
)

data class UploadedMediaItem(
    val id: String,
    val fileName: String,
    val mediaType: String,
    val uriString: String,
    val byteSizeLabel: String
)

data class ButtonActionStep(
    val actionType: ButtonActionType,
    val target: String,
    val payload: String = ""
)

data class ParsedUiNode(
    val id: String,
    val type: UiNodeType,
    val label: String,
    val secondaryText: String? = null,
    val isChecked: Boolean = true,
    val actionType: ButtonActionType = ButtonActionType.NONE,
    val actionTarget: String = "",
    val actionPayload: String = "",
    val inputRole: InputFieldRole = InputFieldRole.TEXT_FORM,
    val extraActions: List<ButtonActionStep> = emptyList(),
    val sourceStartLine: Int = -1,
    val sourceEndLine: Int = -1
) {
    val allActions: List<ButtonActionStep>
        get() = (listOf(ButtonActionStep(actionType, actionTarget, actionPayload)) + extraActions)
            .filter { it.actionType != ButtonActionType.NONE }
}

enum class StringRuleType(val label: String) {
    UI_LABEL("Teks Tampilan UI"),
    API_ENDPOINT("URL / Endpoint API"),
    TOAST_MESSAGE("Pesan Toast / Status"),
    REDIRECT_TARGET("Nama Layar Redirect"),
    JSON_PAYLOAD("Body JSON / POS"),
    PROTECTED_KEY("Kunci / Token Rahasia")
}

enum class ColorRuleTarget(val label: String) {
    PRIMARY_THEME("Warna Utama & Header"),
    BUTTON_ACCENT("Warna Tombol Aksi"),
    SURFACE_CARD("Warna Latar / Kartu"),
    TEXT_HIGHLIGHT("Warna Teks / Judul"),
    OVERLAY_WIDGET("Warna Overlay Aplikasi"),
    STATUS_BADGE("Indikator Status")
}

enum class ReturnRuleType(val label: String) {
    RETURN_VOID("return-void (Selesai)"),
    RETURN_TRUE("Return TRUE (Izinkan / Aktif)"),
    RETURN_FALSE("Return FALSE (Tolak / Blokir)"),
    RETURN_INT("Return Angka / Kode"),
    RETURN_STRING("Return Teks / String"),
    RETURN_REDIRECT("Return Redirect Layar")
}

data class OpenedCodeFile(
    val path: String,
    val title: String,
    val language: CodeLanguage,
    val content: String,
    val isReadOnly: Boolean,
    val isDirty: Boolean = false
)

data class ProtectionConfig(
    val encryptStringsAesGcm: Boolean = false,
    val obfuscateIdentifiers: Boolean = false,
    val flattenControlFlow: Boolean = false,
    val antiTamperSeal: Boolean = false,
    val stripDebugInfo: Boolean = false,
    val obfuscationStrength: Int = 3,
    val isCodeLocked: Boolean = false,
    val vaultSaltB64: String = "",
    val vaultHashB64: String = "",
    val encryptedCodeVault: Map<CodeLanguage, String> = emptyMap(),
    val encryptedLayerVault: Map<String, String> = emptyMap(),
    val lastProtectedAt: Long = 0L
) {
    val activeLayerCount: Int
        get() = listOf(
            encryptStringsAesGcm,
            obfuscateIdentifiers,
            flattenControlFlow,
            antiTamperSeal,
            stripDebugInfo
        ).count { it } + if (isCodeLocked) 1 else 0

    val protectionScorePercent: Int
        get() = ((activeLayerCount / 6f) * 100f).toInt().coerceIn(0, 100)
}

enum class CanvasPreviewMode(val label: String) {
    APP_STUDIO("Pratinjau APK"),
    CODE_TO_VISUAL("Kode → Visual")
}

enum class LayerCategory(val label: String) {
    ALL("Semua"),
    MANIFEST("Manifest"),
    CODE("Kode & DEX"),
    RESOURCES("Resource"),
    ASSETS("Aset"),
    NATIVE_LIBS("Lib Native"),
    SIGNATURE("Sertifikat")
}

enum class IconMaskShape(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Lingkaran"),
    ROUNDED_SQUARE("Sudut Halus"),
    TEARDROP("Tetesan")
}

enum class IconOverlayBadge(val label: String) {
    NONE("Tanpa Lencana"),
    PRO("PRO"),
    MOD("MOD"),
    BETA("BETA"),
    NEW("BARU")
}

enum class PermissionRisk(val label: String) {
    NORMAL("Normal"),
    SENSITIVE("Sensitif"),
    RESTRICTED("Dibatasi Play")
}

data class ApkLayerEntry(
    val path: String,
    val category: LayerCategory,
    val compressedSize: Long,
    val uncompressedSize: Long,
    val isModified: Boolean = false,
    val isVisible: Boolean = true,
    val previewContent: String? = null,
    val isImage: Boolean = false
)

data class ApkStringEntry(
    val key: String,
    val originalValue: String,
    val translatedValue: String,
    val category: String = "Antarmuka"
) {
    val isModified: Boolean get() = translatedValue != originalValue && translatedValue.isNotBlank()
}

data class ApkPermissionItem(
    val permissionName: String,
    val shortTitle: String,
    val description: String,
    val risk: PermissionRisk,
    val isEnabled: Boolean
)

data class ThemePresetLut(
    val id: String,
    val name: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val surfaceHex: Long,
    val cornerRadiusDp: Float
)

data class EditHistoryStep(
    val id: String,
    val timestamp: Long,
    val tool: StudioTool,
    val summary: String
)

data class ApkProjectSnapshot(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Int,
    val minSdk: Int,
    val targetSdk: Int,
    val primaryColor: Long,
    val secondaryColor: Long,
    val accentColor: Long,
    val surfaceColor: Long,
    val hueShift: Float,
    val saturation: Float,
    val cornerRadiusDp: Float,
    val iconMaskShape: IconMaskShape,
    val iconScale: Float,
    val iconPaddingDp: Float,
    val iconBgColor: Long,
    val iconBadge: IconOverlayBadge,
    val customIconPath: String?,
    val targetLocale: String,
    val strings: List<ApkStringEntry>,
    val permissions: List<ApkPermissionItem>,
    val modifiedFileOverrides: Map<String, String>,
    val signingConfig: SigningConfig = SigningConfig(),
    val codeOverrides: Map<CodeLanguage, String> = emptyMap(),
    val protectionConfig: ProtectionConfig = ProtectionConfig(),
    val overlayConfig: OverlayConfig = OverlayConfig()
)

data class ApkProject(
    val id: String,
    val sourceType: ProjectSourceType,
    val sourceUri: String?,
    val totalSizeBytes: Long,
    val originalAppName: String,
    val originalPackageName: String,
    val originalVersionName: String,
    val originalVersionCode: Int,
    val originalMinSdk: Int,
    val originalTargetSdk: Int,
    val originalPrimaryColor: Long,
    val originalSecondaryColor: Long,
    val originalIconPath: String?,
    val decodedManifestXml: String,
    val layers: List<ApkLayerEntry>,
    val current: ApkProjectSnapshot,
    val updatedAt: Long
)

data class ExportResult(
    val fileName: String,
    val byteSize: Long,
    val totalEntries: Int,
    val modifiedCount: Int,
    val sha256Short: String,
    val summaryMessage: String
)

object PresetLutCatalog {
    val presets = listOf(
        ThemePresetLut(
            id = "darkroom_cyan",
            name = "Darkroom Cyan",
            primaryHex = 0xFF22D3EE,
            secondaryHex = 0xFFFB923C,
            accentHex = 0xFF818CF8,
            surfaceHex = 0xFF111824,
            cornerRadiusDp = 16f
        ),
        ThemePresetLut(
            id = "sunset_coral",
            name = "Sunset Coral",
            primaryHex = 0xFFF97316,
            secondaryHex = 0xFFF43F5E,
            accentHex = 0xFFFACC15,
            surfaceHex = 0xFF1F1418,
            cornerRadiusDp = 22f
        ),
        ThemePresetLut(
            id = "emerald_minimal",
            name = "Emerald Minimal",
            primaryHex = 0xFF10B981,
            secondaryHex = 0xFF34D399,
            accentHex = 0xFF38BDF8,
            surfaceHex = 0xFF0E1B18,
            cornerRadiusDp = 14f
        ),
        ThemePresetLut(
            id = "neon_cyber",
            name = "Neon Cyber",
            primaryHex = 0xFFE879F9,
            secondaryHex = 0xFF22D3EE,
            accentHex = 0xFFA3E635,
            surfaceHex = 0xFF160F24,
            cornerRadiusDp = 8f
        ),
        ThemePresetLut(
            id = "royal_indigo",
            name = "Royal Indigo",
            primaryHex = 0xFF6366F1,
            secondaryHex = 0xFFEC4899,
            accentHex = 0xFF2DD4BF,
            surfaceHex = 0xFF121426,
            cornerRadiusDp = 20f
        ),
        ThemePresetLut(
            id = "daylight_clean",
            name = "Daylight Clean",
            primaryHex = 0xFF0284C7,
            secondaryHex = 0xFFEA580C,
            accentHex = 0xFF4F46E5,
            surfaceHex = 0xFFFFFFFF,
            cornerRadiusDp = 18f
        )
    )
}
