package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ApkProject
import com.example.engine.ButtonActionStep
import com.example.engine.ButtonActionType
import com.example.engine.CanvasPreviewMode
import com.example.engine.CodeLanguage
import com.example.engine.IconMaskShape
import com.example.engine.IconRenderer
import com.example.engine.InputFieldRole
import com.example.engine.OverlayConfig
import com.example.engine.OverlayControlMode
import com.example.engine.ParsedUiNode
import com.example.engine.UiNodeType
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RoseDanger
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Photo-editor style Before/After Split Comparison Canvas showing a live interactive
 * preview of the APK's icon, color theme, corner radius, and translated UI strings.
 */
@Composable
fun LiveAppCanvas(
    project: ApkProject,
    splitViewEnabled: Boolean,
    splitRatio: Float,
    previewTranslated: Boolean,
    previewMode: CanvasPreviewMode,
    codeLanguage: CodeLanguage,
    parsedUiNodes: List<ParsedUiNode>,
    externalSimulatedNode: Pair<ParsedUiNode, Long>? = null,
    onSplitRatioChange: (Float) -> Unit,
    onClickEditNode: (ParsedUiNode) -> Unit = {},
    onToggleOverlayFromPreview: () -> Unit = {},
    onCloseOverlayFromPreview: () -> Unit = {},
    onUpdateOverlayModeFromPreview: (OverlayControlMode) -> Unit = {},
    onResizeOverlayFromPreview: (Float, Float) -> Unit = { _, _ -> },
    onTriggerOverlayPlayStopFromPreview: () -> Unit = {},
    onSwitchOverlayRemoteFromPreview: () -> Unit = {},
    onTriggerOverlayRemoteKeyFromPreview: (String) -> Unit = {},
    onTriggerOverlayAutoMacroFromPreview: () -> Unit = {},
    onTriggerOverlayQuickApiFromPreview: (String) -> Unit = {},
    onOpenOverlaySettingsFromPreview: () -> Unit = {},
    onMediaPickedFromPreview: (Uri, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val editedSnap = project.current
    val originalBitmap = remember(project.id, project.originalIconPath, project.originalAppName) {
        IconRenderer.renderProjectIconBitmap(
            snapshot = editedSnap.copy(
                appName = project.originalAppName,
                primaryColor = project.originalPrimaryColor,
                secondaryColor = project.originalSecondaryColor,
                iconBgColor = 0xFF1E293B,
                iconMaskShape = IconMaskShape.ROUNDED_SQUARE,
                iconBadge = com.example.engine.IconOverlayBadge.NONE,
                customIconPath = null,
                iconPaddingDp = 8f,
                iconScale = 1f
            ),
            fallbackIconPath = project.originalIconPath,
            sizePx = 192
        )
    }

    val editedBitmap = remember(
        editedSnap.appName,
        editedSnap.primaryColor,
        editedSnap.secondaryColor,
        editedSnap.accentColor,
        editedSnap.iconBgColor,
        editedSnap.iconMaskShape,
        editedSnap.iconScale,
        editedSnap.iconPaddingDp,
        editedSnap.iconBadge,
        editedSnap.customIconPath,
        project.originalIconPath
    ) {
        IconRenderer.renderProjectIconBitmap(
            snapshot = editedSnap,
            fallbackIconPath = project.originalIconPath,
            sizePx = 192
        )
    }

    val checkerDark = MaterialTheme.colorScheme.surfaceContainerLowest
    val checkerLight = MaterialTheme.colorScheme.surfaceContainerLow

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

        // Transparency darkroom checkerboard background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tileSize = 14.dp.toPx()
            val cols = (size.width / tileSize).toInt() + 1
            val rows = (size.height / tileSize).toInt() + 1
            drawRect(checkerDark)
            for (r in 0..rows) {
                for (c in 0..cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = checkerLight,
                            topLeft = Offset(c * tileSize, r * tileSize),
                            size = Size(tileSize, tileSize)
                        )
                    }
                }
            }
        }

        val overlayConfig = editedSnap.overlayConfig

        if (previewMode == CanvasPreviewMode.CODE_TO_VISUAL) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                var phoneSizePx by remember { mutableStateOf(IntSize.Zero) }
                Box(
                    modifier = Modifier
                        .widthIn(max = 340.dp)
                        .fillMaxWidth()
                        .onSizeChanged { phoneSizePx = it }
                ) {
                    CodeToVisualPhoneMockup(
                        appName = editedSnap.appName,
                        codeLanguage = codeLanguage,
                        nodes = parsedUiNodes,
                        isVaultLocked = editedSnap.protectionConfig.isCodeLocked,
                        primaryColor = Color(editedSnap.primaryColor),
                        secondaryColor = Color(editedSnap.secondaryColor),
                        accentColor = Color(editedSnap.accentColor),
                        surfaceColor = Color(editedSnap.surfaceColor),
                        cornerRadiusDp = editedSnap.cornerRadiusDp,
                        iconBitmap = editedBitmap,
                        externalSimulatedNode = externalSimulatedNode,
                        onClickEditNode = onClickEditNode,
                        onToggleOverlayFromPreview = onToggleOverlayFromPreview,
                        onTriggerOverlayPlayStopFromPreview = onTriggerOverlayPlayStopFromPreview,
                        onSwitchOverlayRemoteFromPreview = onSwitchOverlayRemoteFromPreview,
                        onTriggerOverlayAutoMacroFromPreview = onTriggerOverlayAutoMacroFromPreview,
                        onTriggerOverlayQuickApiFromPreview = onTriggerOverlayQuickApiFromPreview,
                        onMediaPickedFromPreview = onMediaPickedFromPreview
                    )
                    if (overlayConfig.enabled && phoneSizePx.width > 0 && phoneSizePx.height > 0) {
                        TargetAppOverlayCard(
                            config = overlayConfig,
                            containerWidthPx = phoneSizePx.width.toFloat(),
                            containerHeightPx = phoneSizePx.height.toFloat(),
                            onUpdateMode = onUpdateOverlayModeFromPreview,
                            onResizeStep = onResizeOverlayFromPreview,
                            onTriggerPlayStop = onTriggerOverlayPlayStopFromPreview,
                            onTriggerRemoteKey = onTriggerOverlayRemoteKeyFromPreview,
                            onToggleMacro = onTriggerOverlayAutoMacroFromPreview,
                            onTriggerQuickApi = onTriggerOverlayQuickApiFromPreview,
                            onOpenNoteEditor = onOpenOverlaySettingsFromPreview,
                            onMediaPicked = onMediaPickedFromPreview,
                            onClose = onCloseOverlayFromPreview
                        )
                    }
                }
            }
        } else {
            // Edited Preview Layer (Full background — target app + optional target overlay)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                var phoneSizePx by remember { mutableStateOf(IntSize.Zero) }
                Box(
                    modifier = Modifier
                        .widthIn(max = 340.dp)
                        .fillMaxWidth()
                        .onSizeChanged { phoneSizePx = it }
                ) {
                    MiniPhoneMockup(
                        appName = editedSnap.appName,
                        packageName = editedSnap.packageName,
                        versionTag = "v${editedSnap.versionName} (${editedSnap.versionCode})",
                        primaryColor = Color(editedSnap.primaryColor),
                        secondaryColor = Color(editedSnap.secondaryColor),
                        accentColor = Color(editedSnap.accentColor),
                        surfaceColor = Color(editedSnap.surfaceColor),
                        cornerRadiusDp = editedSnap.cornerRadiusDp,
                        iconBitmap = editedBitmap,
                        welcomeText = lookupString(project, "welcome_title", previewTranslated, "Selamat Datang"),
                        primaryBtnText = lookupFirstAction(project, previewTranslated),
                        homeTabText = lookupString(project, "nav_home", previewTranslated, "Beranda"),
                        settingsTabText = lookupString(project, "nav_settings", previewTranslated, "Pengaturan"),
                        searchHintText = lookupString(project, "label_search", previewTranslated, "Cari")
                    )
                    if (overlayConfig.enabled && phoneSizePx.width > 0 && phoneSizePx.height > 0) {
                        TargetAppOverlayCard(
                            config = overlayConfig,
                            containerWidthPx = phoneSizePx.width.toFloat(),
                            containerHeightPx = phoneSizePx.height.toFloat(),
                            onUpdateMode = onUpdateOverlayModeFromPreview,
                            onResizeStep = onResizeOverlayFromPreview,
                            onTriggerPlayStop = onTriggerOverlayPlayStopFromPreview,
                            onTriggerRemoteKey = onTriggerOverlayRemoteKeyFromPreview,
                            onToggleMacro = onTriggerOverlayAutoMacroFromPreview,
                            onTriggerQuickApi = onTriggerOverlayQuickApiFromPreview,
                            onOpenNoteEditor = onOpenOverlaySettingsFromPreview,
                            onMediaPicked = onMediaPickedFromPreview,
                            onClose = onCloseOverlayFromPreview
                        )
                    }
                }
            }
        }

        // Original Preview Layer (Clipped to left side when split view is active in APP_STUDIO mode)
        if (previewMode == CanvasPreviewMode.APP_STUDIO && splitViewEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(FractionClipShape(splitRatio))
                    .clipToBounds()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                MiniPhoneMockup(
                    appName = project.originalAppName,
                    packageName = project.originalPackageName,
                    versionTag = "v${project.originalVersionName} (${project.originalVersionCode})",
                    primaryColor = Color(project.originalPrimaryColor),
                    secondaryColor = Color(project.originalSecondaryColor),
                    accentColor = Color(0xFF94A3B8),
                    surfaceColor = Color(0xFF141B26),
                    cornerRadiusDp = 12f,
                    iconBitmap = originalBitmap,
                    welcomeText = project.current.strings.firstOrNull { it.key == "welcome_title" }?.originalValue
                        ?: "Selamat Datang",
                    primaryBtnText = project.current.strings.firstOrNull { it.category == "Aksi" }?.originalValue
                        ?: "Simpan",
                    homeTabText = project.current.strings.firstOrNull { it.key == "nav_home" }?.originalValue
                        ?: "Beranda",
                    settingsTabText = project.current.strings.firstOrNull { it.key == "nav_settings" }?.originalValue
                        ?: "Pengaturan",
                    searchHintText = project.current.strings.firstOrNull { it.key == "label_search" }?.originalValue
                        ?: "Cari"
                )
            }

            // Split Labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "ASLI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "HASIL EDIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Draggable vertical divider & handle
            val dividerOffsetX = (totalWidthPx * splitRatio).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(dividerOffsetX - 18, 0) }
                    .width(36.dp)
                    .fillMaxHeight()
                    .testTag("split_comparison_handle")
                    .pointerInput(totalWidthPx) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val next = splitRatio + (dragAmount / totalWidthPx)
                            onSplitRatioChange(next)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Geser perbandingan asli dan hasil edit",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPhoneMockup(
    appName: String,
    packageName: String,
    versionTag: String,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    cornerRadiusDp: Float,
    iconBitmap: Bitmap,
    welcomeText: String,
    primaryBtnText: String,
    homeTabText: String,
    settingsTabText: String,
    searchHintText: String
) {
    val isLightSurface = ((surfaceColor.red * 0.299f) + (surfaceColor.green * 0.587f) + (surfaceColor.blue * 0.114f)) > 0.58f
    val onSurf = if (isLightSurface) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val subText = if (isLightSurface) Color(0xFF475569) else Color(0xFF94A3B8)
    val cardColor = if (isLightSurface) Color(0xFFF1F5F9) else Color(0xFF1B2434)
    val radius = cornerRadiusDp.coerceIn(4f, 28f).dp

    Surface(
        color = surfaceColor,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .width(340.dp)
            .border(1.5.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // App Header row with live rendered Icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    bitmap = iconBitmap.asImageBitmap(),
                    contentDescription = "Pratinjau ikon aplikasi",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(44.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appName,
                        color = onSurf,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = packageName,
                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                        color = subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = primaryColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(radius / 2)
                ) {
                    Text(
                        text = versionTag,
                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                        color = primaryColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Search Bar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(radius))
                    .background(cardColor)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = subText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$searchHintText...",
                    color = subText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Hero Card + CTA preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(radius))
                    .background(primaryColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(radius))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = welcomeText,
                        color = onSurf,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Radius ${cornerRadiusDp.toInt()}dp",
                        color = accentColor,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    color = secondaryColor,
                    shape = RoundedCornerShape(radius * 0.7f)
                ) {
                    Text(
                        text = primaryBtnText,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Mini bottom bar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(radius))
                    .background(cardColor)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = homeTabText,
                        color = primaryColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = subText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = settingsTabText,
                        color = subText,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private class FractionClipShape(private val fraction: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = (size.width * fraction.coerceIn(0f, 1f))
        return Outline.Generic(Path().apply {
            addRect(Rect(0f, 0f, w, size.height))
        })
    }
}

private fun lookupString(
    project: ApkProject,
    key: String,
    useTranslated: Boolean,
    fallback: String
): String {
    val found = project.current.strings.firstOrNull { it.key == key } ?: return fallback
    return if (useTranslated) found.translatedValue else found.originalValue
}

private fun lookupFirstAction(project: ApkProject, useTranslated: Boolean): String {
    val found = project.current.strings.firstOrNull {
        it.key.startsWith("btn_") || it.category == "Aksi"
    } ?: return "Simpan"
    return if (useTranslated) found.translatedValue else found.originalValue
}

@Composable
private fun CodeToVisualPhoneMockup(
    appName: String,
    codeLanguage: CodeLanguage,
    nodes: List<ParsedUiNode>,
    isVaultLocked: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    cornerRadiusDp: Float,
    iconBitmap: Bitmap,
    externalSimulatedNode: Pair<ParsedUiNode, Long>?,
    onClickEditNode: (ParsedUiNode) -> Unit,
    onToggleOverlayFromPreview: () -> Unit,
    onTriggerOverlayPlayStopFromPreview: () -> Unit,
    onSwitchOverlayRemoteFromPreview: () -> Unit,
    onTriggerOverlayAutoMacroFromPreview: () -> Unit,
    onTriggerOverlayQuickApiFromPreview: (String) -> Unit,
    onMediaPickedFromPreview: (Uri, String) -> Unit
) {
    val isLightSurface = ((surfaceColor.red * 0.299f) + (surfaceColor.green * 0.587f) + (surfaceColor.blue * 0.114f)) > 0.58f
    val onSurf = if (isLightSurface) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val subText = if (isLightSurface) Color(0xFF475569) else Color(0xFF94A3B8)
    val cardColor = if (isLightSurface) Color(0xFFF1F5F9) else Color(0xFF1B2434)
    val radius = cornerRadiusDp.coerceIn(4f, 28f).dp
    var isEditTapMode by remember { mutableStateOf(true) }
    var triggeredBanner by remember(nodes) { mutableStateOf<Pair<String, String>?>(null) }
    var activePopupTitle by remember(nodes) { mutableStateOf<String?>(null) }
    var activePopupMessage by remember(nodes) { mutableStateOf<String>("") }
    val inputValues = remember(nodes) { mutableStateMapOf<String, String>() }
    var pendingUploadTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val (nodeId, kindHint) = pendingUploadTarget ?: ("picker" to "Media")
            val shortName = uri.lastPathSegment?.substringAfterLast('/') ?: "media_terpilih"
            inputValues[nodeId] = shortName
            triggeredBanner = "Upload $kindHint Siap" to "Berkas: $shortName"
            onMediaPickedFromPreview(uri, kindHint)
        }
    }

    val launchMediaPickerFor: (String, InputFieldRole, String) -> Unit = { nodeId, role, payloadHint ->
        val kindHint = when (role) {
            InputFieldRole.UPLOAD_PHOTO -> "Foto"
            InputFieldRole.UPLOAD_VIDEO -> "Video"
            else -> if (payloadHint.equals("VideoOnly", true)) "Video" else "Media"
        }
        pendingUploadTarget = nodeId to kindHint
        val mediaType = when {
            role == InputFieldRole.UPLOAD_PHOTO || payloadHint.equals("ImageOnly", true) ->
                ActivityResultContracts.PickVisualMedia.ImageOnly
            role == InputFieldRole.UPLOAD_VIDEO || payloadHint.equals("VideoOnly", true) ->
                ActivityResultContracts.PickVisualMedia.VideoOnly
            else -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
        }
        mediaPickerLauncher.launch(PickVisualMediaRequest(mediaType))
    }

    val triggerSimulation: (ParsedUiNode, String) -> Unit = { node, userTyped ->
        val chain = node.allActions
        if (chain.isEmpty()) {
            triggeredBanner = "Info Komponen" to "'${node.label}' belum dipasangi aksi"
        } else {
            val logs = mutableListOf<String>()
            chain.forEachIndexed { i, step ->
                val num = i + 1
                when (step.actionType) {
                    ButtonActionType.POPUP_DIALOG -> {
                        activePopupTitle = step.target.ifBlank { node.label }
                        activePopupMessage = userTyped.ifBlank {
                            step.payload.ifBlank { "Konfirmasi aksi '${node.label}' berhasil dipicu!" }
                        }
                        logs.add("$num. Pop-Up: ${activePopupTitle}")
                    }
                    ButtonActionType.HTTP_POST -> {
                        val payloadText = if (userTyped.isNotBlank()) """{"input":"$userTyped"}"""
                        else step.payload.ifBlank { """{"status":"ok"}""" }
                        logs.add("$num. POST 201 → ${step.target} ($payloadText)")
                    }
                    ButtonActionType.HTTP_GET -> {
                        val urlWithQuery = if (userTyped.isNotBlank()) "${step.target}$userTyped" else step.target
                        logs.add("$num. GET 200 OK → $urlWithQuery")
                    }
                    ButtonActionType.NAVIGATE_SCREEN -> {
                        logs.add("$num. Redirect → ${step.target}")
                    }
                    ButtonActionType.OPEN_URL -> {
                        val url = userTyped.ifBlank { step.target }
                        logs.add("$num. Buka URL → $url")
                    }
                    ButtonActionType.SHOW_MESSAGE -> {
                        val msg = userTyped.ifBlank { step.target }
                        logs.add("$num. Toast: \"$msg\"")
                    }
                    ButtonActionType.RUN_FUNCTION -> {
                        logs.add("$num. Fungsi: ${step.target}()")
                    }
                    ButtonActionType.TOGGLE_OVERLAY -> {
                        onToggleOverlayFromPreview()
                        logs.add("$num. Overlay Aktif (${step.target.ifBlank { "224x148dp" }})")
                    }
                    ButtonActionType.OVERLAY_PLAY_STOP -> {
                        onTriggerOverlayPlayStopFromPreview()
                        logs.add("$num. Overlay Play/Stop (${step.target})")
                    }
                    ButtonActionType.OVERLAY_REMOTE -> {
                        onSwitchOverlayRemoteFromPreview()
                        logs.add("$num. Overlay Remote (${step.target})")
                    }
                    ButtonActionType.OVERLAY_AUTO_MACRO -> {
                        onTriggerOverlayAutoMacroFromPreview()
                        logs.add("$num. Overlay Auto-Tap (${step.target})")
                    }
                    ButtonActionType.OVERLAY_QUICK_API -> {
                        onTriggerOverlayQuickApiFromPreview(step.target)
                        logs.add("$num. Overlay Webhook API (${step.target})")
                    }
                    ButtonActionType.UPLOAD_MEDIA -> {
                        launchMediaPickerFor(node.id, node.inputRole, step.payload)
                        logs.add("$num. Buka Photo Picker (${step.target})")
                    }
                    ButtonActionType.NONE -> Unit
                }
            }
            val titleBadge = if (chain.size == 1) {
                chain.first().actionType.label
            } else {
                "Eksekusi ${chain.size} Fungsi Sekaligus"
            }
            triggeredBanner = titleBadge to logs.joinToString("\n")
        }
    }

    LaunchedEffect(externalSimulatedNode?.second) {
        externalSimulatedNode?.first?.let { simNode ->
            triggerSimulation(simNode, "")
        }
    }

    Surface(
        color = surfaceColor,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .width(340.dp)
            .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .testTag("code_to_visual_canvas")
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        bitmap = iconBitmap.asImageBitmap(),
                        contentDescription = "Ikon aplikasi",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = appName,
                        color = onSurf,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (isEditTapMode) primaryColor.copy(alpha = 0.22f) else EmeraldSuccess.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isEditTapMode = !isEditTapMode }
                            .testTag("toggle_visual_tap_mode_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isEditTapMode) Icons.Filled.Edit else Icons.Filled.PlayArrow,
                                contentDescription = "Ganti mode ketuk pratinjau",
                                tint = if (isEditTapMode) primaryColor else EmeraldSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isEditTapMode) "Ketuk: Edit" else "Ketuk: Uji",
                                style = MonoCodeStyle.copy(fontSize = 9.5.sp),
                                color = if (isEditTapMode) primaryColor else EmeraldSuccess
                            )
                        }
                    }
                    Surface(
                        color = accentColor.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isVaultLocked) "TERKUNCI" else "${codeLanguage.label} (${nodes.size})",
                            style = MonoCodeStyle.copy(fontSize = 9.5.sp),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (activePopupTitle != null) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(radius),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, accentColor, RoundedCornerShape(radius))
                        .testTag("simulated_popup_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "POP-UP: ${activePopupTitle}",
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = activePopupMessage,
                            color = onSurf,
                            fontSize = 11.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { activePopupTitle = null }) {
                                Text("Tutup Pop-Up", fontSize = 11.sp, color = primaryColor)
                            }
                        }
                    }
                }
            }

            if (triggeredBanner != null) {
                val (badgeTitle, detailMsg) = triggeredBanner!!
                Surface(
                    color = EmeraldSuccess.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(radius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldSuccess, RoundedCornerShape(radius))
                        .testTag("simulated_action_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = badgeTitle,
                                    color = EmeraldSuccess,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = detailMsg,
                                color = onSurf,
                                style = MonoCodeStyle.copy(fontSize = 10.sp)
                            )
                        }
                        TextButton(onClick = { triggeredBanner = null }) {
                            Text("Tutup", fontSize = 10.sp)
                        }
                    }
                }
            }

            if (isVaultLocked) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(radius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = accentColor)
                        Text(
                            text = "Kode sumber terenkripsi AES-256-GCM. Buka kunci di tab Perisai untuk melihat pratinjau komponen.",
                            color = subText,
                            fontSize = 11.sp
                        )
                    }
                }
            } else if (nodes.isEmpty()) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(radius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tambahkan Text(), Button(), <Button>, atau const-string di editor kode untuk melihat pratinjau visual.",
                        color = subText,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                nodes.forEachIndexed { index, node ->
                    when (node.type) {
                        UiNodeType.HEADING -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onClickEditNode(node) }
                                    .padding(vertical = 2.dp)
                                    .testTag("visual_node_$index"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = node.label,
                                    color = primaryColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit judul",
                                    tint = primaryColor.copy(alpha = 0.65f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        UiNodeType.TEXT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onClickEditNode(node) }
                                    .padding(vertical = 2.dp)
                                    .testTag("visual_node_$index"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = node.label,
                                    color = onSurf,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit teks",
                                    tint = subText.copy(alpha = 0.7f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        UiNodeType.BUTTON -> {
                            val chain = node.allActions
                            val actionDesc = formatNodeActionDesc(chain)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            if (isEditTapMode) {
                                                onClickEditNode(node)
                                            } else {
                                                triggerSimulation(node, "")
                                            }
                                        },
                                        shape = RoundedCornerShape(radius),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = secondaryColor,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("visual_node_$index")
                                    ) {
                                        Text(
                                            text = node.label,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isEditTapMode) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isEditTapMode) triggerSimulation(node, "") else onClickEditNode(node)
                                        },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("visual_node_alt_$index")
                                    ) {
                                        Icon(
                                            imageVector = if (isEditTapMode) Icons.Filled.PlayArrow else Icons.Filled.Edit,
                                            contentDescription = if (isEditTapMode) "Uji fungsi tombol" else "Edit fungsi tombol",
                                            tint = if (isEditTapMode) EmeraldSuccess else accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (chain.isNotEmpty()) {
                                    Text(
                                        text = "↳ $actionDesc",
                                        color = accentColor,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .clickable { onClickEditNode(node) }
                                    )
                                }
                            }
                        }
                        UiNodeType.INPUT -> {
                            val typed = inputValues[node.id] ?: ""
                            val chain = node.allActions
                            val isUploadRole = node.inputRole == InputFieldRole.UPLOAD_PHOTO ||
                                node.inputRole == InputFieldRole.UPLOAD_VIDEO ||
                                node.inputRole == InputFieldRole.UPLOAD_MEDIA_ALL
                            val roleIcon = when (node.inputRole) {
                                InputFieldRole.SEARCH_GET -> Icons.Filled.Search
                                InputFieldRole.POS_AMOUNT -> Icons.Filled.AttachMoney
                                InputFieldRole.EMAIL_USER -> Icons.Filled.Email
                                InputFieldRole.PASSWORD_PIN -> Icons.Filled.Lock
                                InputFieldRole.URL_ENDPOINT -> Icons.Filled.Language
                                InputFieldRole.UPLOAD_PHOTO -> Icons.Filled.AddPhotoAlternate
                                InputFieldRole.UPLOAD_VIDEO -> Icons.Filled.VideoLibrary
                                InputFieldRole.UPLOAD_MEDIA_ALL -> Icons.Filled.PermMedia
                                InputFieldRole.TEXT_FORM -> Icons.Filled.Edit
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(radius))
                                        .background(cardColor)
                                        .border(1.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(radius))
                                        .clickable(enabled = isEditTapMode) { onClickEditNode(node) }
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                        .testTag("visual_node_$index"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = roleIcon,
                                        contentDescription = node.inputRole.label,
                                        tint = primaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (isUploadRole || isEditTapMode) {
                                        Text(
                                            text = if (typed.isBlank()) node.label else "Terpilih: $typed",
                                            color = if (typed.isBlank()) subText else EmeraldSuccess,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isEditTapMode) {
                                            IconButton(
                                                onClick = { onClickEditNode(node) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit input", tint = accentColor, modifier = Modifier.size(14.dp))
                                            }
                                        } else {
                                            TextButton(
                                                onClick = { launchMediaPickerFor(node.id, node.inputRole, "") }
                                            ) {
                                                Text("Pilih", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (typed.isEmpty()) {
                                                Text(
                                                    text = node.label,
                                                    color = subText,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BasicTextField(
                                                value = typed,
                                                onValueChange = { inputValues[node.id] = it },
                                                singleLine = true,
                                                textStyle = TextStyle(color = onSurf, fontSize = 11.sp),
                                                cursorBrush = SolidColor(primaryColor),
                                                visualTransformation = if (node.inputRole == InputFieldRole.PASSWORD_PIN) {
                                                    PasswordVisualTransformation()
                                                } else {
                                                    VisualTransformation.None
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    if (chain.isNotEmpty() && !isEditTapMode) {
                                        IconButton(
                                            onClick = { triggerSimulation(node, typed) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Jalankan aksi input",
                                                tint = secondaryColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("↳ ${node.inputRole.label}")
                                        if (chain.isNotEmpty()) {
                                            append(" • ${formatNodeActionDesc(chain)}")
                                        }
                                    },
                                    color = accentColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .clickable { onClickEditNode(node) }
                                )
                            }
                        }
                        UiNodeType.CARD -> {
                            Surface(
                                color = primaryColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(radius),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radius))
                                    .border(1.dp, primaryColor.copy(alpha = 0.35f), RoundedCornerShape(radius))
                                    .clickable { onClickEditNode(node) }
                                    .testTag("visual_node_$index")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = node.label,
                                            color = onSurf,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                        if (!node.secondaryText.isNullOrBlank()) {
                                            Text(
                                                text = node.secondaryText,
                                                color = subText,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit kartu",
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        UiNodeType.SWITCH -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radius))
                                    .background(cardColor)
                                    .clickable { onClickEditNode(node) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("visual_node_$index"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = node.label,
                                    color = onSurf,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = node.isChecked,
                                    onCheckedChange = { onClickEditNode(node) }
                                )
                            }
                        }
                        UiNodeType.CHIP -> {
                            Surface(
                                color = accentColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { onClickEditNode(node) }
                                    .testTag("visual_node_$index")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = node.label,
                                        color = accentColor,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit chip",
                                        tint = accentColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatNodeActionDesc(actions: List<ButtonActionStep>): String {
    if (actions.isEmpty()) return "Tanpa aksi"
    val first = formatSingleActionDesc(actions.first().actionType, actions.first().target)
    return if (actions.size == 1) {
        first
    } else {
        "${actions.size} Aksi: $first + ${actions.drop(1).joinToString(" + ") { it.actionType.label }}"
    }
}

private fun formatSingleActionDesc(actionType: ButtonActionType, target: String): String {
    return when (actionType) {
        ButtonActionType.HTTP_POST -> "POST → $target"
        ButtonActionType.HTTP_GET -> "GET → $target"
        ButtonActionType.NAVIGATE_SCREEN -> "Redirect → $target"
        ButtonActionType.OPEN_URL -> "URL → $target"
        ButtonActionType.POPUP_DIALOG -> "Pop-Up: $target"
        ButtonActionType.SHOW_MESSAGE -> "Toast: \"$target\""
        ButtonActionType.RUN_FUNCTION -> "Fungsi: $target()"
        ButtonActionType.TOGGLE_OVERLAY -> "Overlay ($target)"
        ButtonActionType.OVERLAY_PLAY_STOP -> "Overlay Play/Stop"
        ButtonActionType.OVERLAY_REMOTE -> "Overlay Remote ($target)"
        ButtonActionType.OVERLAY_AUTO_MACRO -> "Overlay Auto-Tap ($target)"
        ButtonActionType.OVERLAY_QUICK_API -> "Overlay Webhook ($target)"
        ButtonActionType.UPLOAD_MEDIA -> "Upload Foto/Video → $target"
        ButtonActionType.NONE -> "Tanpa aksi"
    }
}

@Composable
private fun TargetAppOverlayCard(
    config: OverlayConfig,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onUpdateMode: (OverlayControlMode) -> Unit,
    onResizeStep: (Float, Float) -> Unit,
    onTriggerPlayStop: () -> Unit,
    onTriggerRemoteKey: (String) -> Unit,
    onToggleMacro: () -> Unit,
    onTriggerQuickApi: (String) -> Unit,
    onOpenNoteEditor: () -> Unit,
    onMediaPicked: (Uri, String) -> Unit,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    val containerWidthDp = with(density) { containerWidthPx.toDp().value }
    val containerHeightDp = with(density) { containerHeightPx.toDp().value }
    val renderWidthDp = config.widthDp.coerceIn(138f, (containerWidthDp - 8f).coerceAtLeast(140f))
    val renderHeightDp = config.heightDp.coerceIn(88f, (containerHeightDp - 8f).coerceAtLeast(92f))

    val renderWidthPx = with(density) { renderWidthDp.dp.toPx() }
    val renderHeightPx = with(density) { renderHeightDp.dp.toPx() }
    val padPx = with(density) { 4.dp.toPx() }
    val maxOffsetX = (containerWidthPx - renderWidthPx - padPx).coerceAtLeast(0f)
    val maxOffsetY = (containerHeightPx - renderHeightPx - padPx).coerceAtLeast(0f)

    var offsetX by remember { mutableFloatStateOf(maxOffsetX.coerceAtLeast(0f)) }
    var offsetY by remember { mutableFloatStateOf(padPx) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(config.isPlaying) {
        if (config.isPlaying) {
            while (true) {
                delay(1000L)
                elapsedSec += 1
            }
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onMediaPicked(it, "Foto") } }
    val videoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onMediaPicked(it, "Video") } }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(config.cornerRadiusDp.dp),
        shadowElevation = 8.dp,
        modifier = Modifier
            .offset {
                IntOffset(
                    offsetX.coerceIn(0f, maxOffsetX).roundToInt(),
                    offsetY.coerceIn(0f, maxOffsetY).roundToInt()
                )
            }
            .width(renderWidthDp.dp)
            .height(renderHeightDp.dp)
            .alpha(config.opacity)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(config.cornerRadiusDp.dp))
            .pointerInput(maxOffsetX, maxOffsetY) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, maxOffsetX)
                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, maxOffsetY)
                }
            }
            .testTag("target_app_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DragIndicator,
                        contentDescription = "Geser overlay aplikasi target",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = config.controlMode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onResizeStep(-20f, -12f) },
                        modifier = Modifier.size(20.dp).testTag("target_overlay_shrink_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Perkecil overlay",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    IconButton(
                        onClick = { onResizeStep(20f, 12f) },
                        modifier = Modifier.size(20.dp).testTag("target_overlay_grow_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Perbesar overlay",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val entries = OverlayControlMode.entries
                            val nextMode = entries[(entries.indexOf(config.controlMode) + 1) % entries.size]
                            onUpdateMode(nextMode)
                        },
                        modifier = Modifier.size(20.dp).testTag("target_overlay_cycle_mode_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SettingsRemote,
                            contentDescription = "Ganti mode overlay",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(20.dp).testTag("close_target_overlay_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Tutup overlay",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            when (config.controlMode) {
                OverlayControlMode.PLAY_STOP -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val min = (elapsedSec / 60).toString().padStart(2, '0')
                        val sec = (elapsedSec % 60).toString().padStart(2, '0')
                        Text(
                            text = if (config.isPlaying) "PLAY $min:$sec" else "STOP $min:$sec",
                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                            color = if (config.isPlaying) EmeraldSuccess else RoseDanger
                        )
                        Surface(
                            color = if (config.isPlaying) RoseDanger else EmeraldSuccess,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onTriggerPlayStop() }
                                .testTag("target_overlay_play_stop_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (config.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (config.isPlaying) "Stop" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (config.isPlaying) "STOP" else "PLAY",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                OverlayControlMode.REMOTE_DPAD -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onTriggerRemoteKey("KIRI") }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Kiri", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onTriggerRemoteKey("ATAS") }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Atas", modifier = Modifier.size(16.dp))
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onTriggerRemoteKey("OK") }
                                .testTag("target_remote_ok_btn")
                        ) {
                            Text(
                                text = "OK",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        IconButton(onClick = { onTriggerRemoteKey("BAWAH") }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Bawah", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onTriggerRemoteKey("KANAN") }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Kanan", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                OverlayControlMode.AUTO_MACRO -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Siklus #${config.macroCycleCount} (${config.macroIntervalSec}d)",
                            style = MonoCodeStyle.copy(fontSize = 9.5.sp),
                            color = if (config.macroRunning) EmeraldSuccess else MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = if (config.macroRunning) RoseDanger else EmeraldSuccess,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleMacro() }
                                .testTag("target_overlay_macro_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (config.macroRunning) Icons.Filled.Stop else Icons.Filled.TouchApp,
                                    contentDescription = "Auto-Tap",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (config.macroRunning) "STOP" else "TAP",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }
                }

                OverlayControlMode.QUICK_API -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onTriggerQuickApi(config.quickApiUrl) }
                                .testTag("target_overlay_post_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Http, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("POST", fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OverlayControlMode.FLOATING_NOTE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenNoteEditor() }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = "Edit catatan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = config.noteText.ifBlank { "Catatan overlay aplikasi..." },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OverlayControlMode.MEDIA_UPLOAD -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    photoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Foto", modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Foto", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    videoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.VideoLibrary, contentDescription = "Video", modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Video", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Text(
                text = "Overlay APK Target • ${config.widthDp.roundToInt()}×${config.heightDp.roundToInt()}dp",
                style = MonoCodeStyle.copy(fontSize = 8.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
