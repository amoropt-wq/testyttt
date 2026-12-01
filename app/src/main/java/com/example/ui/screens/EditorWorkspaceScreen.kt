package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ApkLayerEntry
import com.example.engine.ButtonActionStep
import com.example.engine.CanvasPreviewMode
import com.example.engine.CodeLanguage
import com.example.engine.ColorRuleTarget
import com.example.engine.IconMaskShape
import com.example.engine.IconOverlayBadge
import com.example.engine.InputFieldRole
import com.example.engine.LayerCategory
import com.example.engine.OverlayConfig
import com.example.engine.OverlayControlMode
import com.example.engine.ParsedUiNode
import com.example.engine.ProtectionConfig
import com.example.engine.ReturnRuleType
import com.example.engine.SigningConfig
import com.example.engine.StringRuleType
import com.example.engine.StudioTool
import com.example.engine.ThemePresetLut
import com.example.ui.EditorUiState
import com.example.ui.components.LiveAppCanvas
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.tools.AdjustToolPanel
import com.example.ui.tools.CodeToolPanel
import com.example.ui.tools.ColorToolPanel
import com.example.ui.tools.ExportToolPanel
import com.example.ui.tools.IconToolPanel
import com.example.ui.tools.LayersToolPanel
import com.example.ui.tools.OverlayToolPanel
import com.example.ui.tools.ShieldToolPanel
import com.example.ui.tools.SigningToolPanel
import com.example.ui.tools.TerminalToolPanel
import com.example.ui.tools.TranslateToolPanel
import com.example.ui.tools.VisualNodeInspectorDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorWorkspaceScreen(
    state: EditorUiState,
    onBack: () -> Unit,
    onSelectTool: (StudioTool) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleSplitView: () -> Unit,
    onSplitRatioChange: (Float) -> Unit,
    onSelectLayerCategory: (LayerCategory) -> Unit,
    onLayerSearchChange: (String) -> Unit,
    onToggleLayerVisibility: (String) -> Unit,
    onInspectLayer: (ApkLayerEntry?) -> Unit,
    onSaveLayerText: (String, String) -> Unit,
    onOpenLayerInCodeEditor: (ApkLayerEntry, Boolean) -> Unit,
    onSelectCodeLanguage: (CodeLanguage) -> Unit,
    onCodeEditorChange: (String) -> Unit,
    onSelectOpenedCodeFile: (String?) -> Unit,
    onCloseOpenedCodeFile: (String) -> Unit,
    onEnableEditOpenedFile: () -> Unit,
    onSaveCodeFile: () -> Unit,
    onSyncCodeToVisual: () -> Unit,
    onRegenerateCodeFromVisual: () -> Unit,
    onSetCanvasPreviewMode: (CanvasPreviewMode) -> Unit,
    onToggleLiveCodeSync: () -> Unit,
    onInsertButtonWithAction: (String, List<ButtonActionStep>, OverlayConfig?) -> Unit,
    onInsertInputWithRole: (String, InputFieldRole, List<ButtonActionStep>, OverlayConfig?) -> Unit,
    onInsertStringRule: (String, String, StringRuleType, ButtonActionStep?, Boolean, Boolean) -> Unit,
    onInsertColorRule: (String, String, ColorRuleTarget, ButtonActionStep?, Boolean) -> Unit,
    onInsertReturnRule: (String, ReturnRuleType, String, String, ButtonActionStep?) -> Unit,
    onUpdateParsedNode: (ParsedUiNode, String, Boolean, InputFieldRole, List<ButtonActionStep>, OverlayConfig?) -> Unit,
    onDeleteParsedNode: (ParsedUiNode) -> Unit,
    onExplainCode: () -> Unit,
    onDismissCodeExplanation: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onUpdateOverlayConfig: ((OverlayConfig) -> OverlayConfig) -> Unit,
    onTriggerOverlayPlayStop: () -> Unit,
    onTriggerOverlayRemoteKey: (String) -> Unit,
    onToggleOverlayMacro: () -> Unit,
    onSetOverlayMacroInterval: (Int) -> Unit,
    onTriggerOverlayQuickApi: (String, String) -> Unit,
    onUpdateOverlayNote: (String) -> Unit,
    onMediaPicked: (Uri, String) -> Unit,
    onUpdateProtection: ((ProtectionConfig) -> ProtectionConfig) -> Unit,
    onApplyProtectionPreset: (Boolean) -> Unit,
    onLockVault: (String) -> Unit,
    onUnlockVault: (String) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onLaunchTermux: () -> Unit,
    onUpdateIdentity: (String?, String?, String?, Int?, Int?, Int?) -> Unit,
    onTogglePermission: (String) -> Unit,
    onApplyPreset: (ThemePresetLut) -> Unit,
    onUpdateGrading: (Long?, Long?, Long?, Float?, Float?, Float?) -> Unit,
    onPickCustomIcon: (Uri) -> Unit,
    onResetIcon: () -> Unit,
    onUpdateIconStyle: (IconMaskShape?, Float?, Float?, Long?, IconOverlayBadge?) -> Unit,
    onSelectLocale: (String) -> Unit,
    onAutoTranslateAll: () -> Unit,
    onTogglePreviewTranslated: () -> Unit,
    onStringSearchChange: (String) -> Unit,
    onUpdateString: (String, String) -> Unit,
    onUpdateSigningConfig: ((SigningConfig) -> SigningConfig) -> Unit,
    onGenerateNewSigningKey: () -> Unit,
    onImportKeystore: (Uri, String, String, String) -> Unit,
    onExportToUri: (Uri, String, Boolean) -> Unit,
    onClearStatus: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var canvasExpanded by remember { mutableStateOf(true) }
    var inspectedVisualNode by remember { mutableStateOf<ParsedUiNode?>(null) }
    var externalSimulatedNode by remember { mutableStateOf<Pair<ParsedUiNode, Long>?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val cleanSelectTool: (StudioTool) -> Unit = { tool ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSelectTool(tool)
    }

    val cleanBack: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearStatus()
        }
    }

    val project = state.project

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            )
        },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = cleanBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke daftar proyek"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = project?.current?.appName ?: "Memuat...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.activeTool.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onUndo,
                        enabled = state.undoStack.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Urungkan perubahan")
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = state.redoStack.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Ulangi perubahan")
                    }
                    IconButton(
                        onClick = { onToggleOverlay(!((project?.current?.overlayConfig?.enabled) == true)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topbar_toggle_overlay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureInPictureAlt,
                            contentDescription = "Aktifkan atau matikan Overlay Aplikasi Target",
                            tint = if (project?.current?.overlayConfig?.enabled == true) EmeraldSuccess
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleSplitView,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_split_view_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Compare,
                            contentDescription = "Aktifkan perbandingan asli dan hasil edit",
                            tint = if (state.splitViewEnabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (state.isLoading || project == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 720.dp

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .verticalScroll(rememberScrollState())
                    ) {
                        StudioTool.entries.forEach { tool ->
                            NavigationRailItem(
                                selected = state.activeTool == tool,
                                onClick = { cleanSelectTool(tool) },
                                icon = { Icon(tool.icon, contentDescription = tool.label) },
                                label = { Text(tool.label, maxLines = 1) },
                                modifier = Modifier.testTag("tool_tab_${tool.id}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CanvasModeSwitcher(
                                previewMode = state.canvasPreviewMode,
                                nodeCount = state.parsedCodeUiNodes.size,
                                onSelectMode = onSetCanvasPreviewMode
                            )
                            LiveAppCanvas(
                                project = project,
                                splitViewEnabled = state.splitViewEnabled,
                                splitRatio = state.splitRatio,
                                previewTranslated = state.previewTranslatedStrings,
                                previewMode = state.canvasPreviewMode,
                                codeLanguage = state.selectedCodeLanguage,
                                parsedUiNodes = state.parsedCodeUiNodes,
                                externalSimulatedNode = externalSimulatedNode,
                                onSplitRatioChange = onSplitRatioChange,
                                onClickEditNode = { node -> inspectedVisualNode = node },
                                onToggleOverlayFromPreview = { onToggleOverlay(true) },
                                onCloseOverlayFromPreview = { onToggleOverlay(false) },
                                onUpdateOverlayModeFromPreview = { mode ->
                                    onUpdateOverlayConfig { it.copy(controlMode = mode) }
                                },
                                onResizeOverlayFromPreview = { dw, dh ->
                                    onUpdateOverlayConfig {
                                        it.copy(
                                            widthDp = (it.widthDp + dw).coerceIn(160f, 320f),
                                            heightDp = (it.heightDp + dh).coerceIn(104f, 220f)
                                        )
                                    }
                                },
                                onTriggerOverlayPlayStopFromPreview = onTriggerOverlayPlayStop,
                                onSwitchOverlayRemoteFromPreview = {
                                    onUpdateOverlayConfig { it.copy(enabled = true, controlMode = OverlayControlMode.REMOTE_DPAD) }
                                },
                                onTriggerOverlayRemoteKeyFromPreview = onTriggerOverlayRemoteKey,
                                onTriggerOverlayAutoMacroFromPreview = onToggleOverlayMacro,
                                onTriggerOverlayQuickApiFromPreview = { url -> onTriggerOverlayQuickApi(url, "POST") },
                                onOpenOverlaySettingsFromPreview = { cleanSelectTool(StudioTool.OVERLAY) },
                                onMediaPickedFromPreview = onMediaPicked,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                        ) {
                            ActiveToolContent(
                                state = state,
                                onSelectLayerCategory = onSelectLayerCategory,
                                onLayerSearchChange = onLayerSearchChange,
                                onToggleLayerVisibility = onToggleLayerVisibility,
                                onInspectLayer = onInspectLayer,
                                onSaveLayerText = onSaveLayerText,
                                onOpenLayerInCodeEditor = onOpenLayerInCodeEditor,
                                onSelectCodeLanguage = onSelectCodeLanguage,
                                onCodeEditorChange = onCodeEditorChange,
                                onSelectOpenedCodeFile = onSelectOpenedCodeFile,
                                onCloseOpenedCodeFile = onCloseOpenedCodeFile,
                                onEnableEditOpenedFile = onEnableEditOpenedFile,
                                onSaveCodeFile = onSaveCodeFile,
                                onSyncCodeToVisual = onSyncCodeToVisual,
                                onRegenerateCodeFromVisual = onRegenerateCodeFromVisual,
                                onToggleLiveCodeSync = onToggleLiveCodeSync,
                                onOpenCodeToVisualView = {
                                    canvasExpanded = true
                                    onSetCanvasPreviewMode(CanvasPreviewMode.CODE_TO_VISUAL)
                                },
                                onInsertButtonWithAction = onInsertButtonWithAction,
                                onInsertInputWithRole = onInsertInputWithRole,
                                onInsertStringRule = onInsertStringRule,
                                onInsertColorRule = onInsertColorRule,
                                onInsertReturnRule = onInsertReturnRule,
                                onExplainCode = onExplainCode,
                                onDismissCodeExplanation = onDismissCodeExplanation,
                                onToggleOverlay = onToggleOverlay,
                                onUpdateOverlayConfig = onUpdateOverlayConfig,
                                onTriggerOverlayPlayStop = onTriggerOverlayPlayStop,
                                onTriggerOverlayRemoteKey = onTriggerOverlayRemoteKey,
                                onToggleOverlayMacro = onToggleOverlayMacro,
                                onSetOverlayMacroInterval = onSetOverlayMacroInterval,
                                onTriggerOverlayQuickApi = onTriggerOverlayQuickApi,
                                onUpdateOverlayNote = onUpdateOverlayNote,
                                onMediaPicked = onMediaPicked,
                                onUpdateProtection = onUpdateProtection,
                                onApplyProtectionPreset = onApplyProtectionPreset,
                                onLockVault = onLockVault,
                                onUnlockVault = onUnlockVault,
                                onRunTerminalCommand = onRunTerminalCommand,
                                onClearTerminal = onClearTerminal,
                                onLaunchTermux = onLaunchTermux,
                                onUpdateIdentity = onUpdateIdentity,
                                onTogglePermission = onTogglePermission,
                                onApplyPreset = onApplyPreset,
                                onUpdateGrading = onUpdateGrading,
                                onPickCustomIcon = onPickCustomIcon,
                                onResetIcon = onResetIcon,
                                onUpdateIconStyle = onUpdateIconStyle,
                                onSelectLocale = onSelectLocale,
                                onAutoTranslateAll = onAutoTranslateAll,
                                onTogglePreviewTranslated = onTogglePreviewTranslated,
                                onStringSearchChange = onStringSearchChange,
                                onUpdateString = onUpdateString,
                                onUpdateSigningConfig = onUpdateSigningConfig,
                                onGenerateNewSigningKey = onGenerateNewSigningKey,
                                onImportKeystore = onImportKeystore,
                                onExportToUri = onExportToUri
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CanvasModeSwitcher(
                            previewMode = state.canvasPreviewMode,
                            nodeCount = state.parsedCodeUiNodes.size,
                            onSelectMode = { mode ->
                                canvasExpanded = true
                                onSetCanvasPreviewMode(mode)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { canvasExpanded = !canvasExpanded },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_canvas_collapse")
                        ) {
                            Icon(
                                imageVector = if (canvasExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (canvasExpanded) "Kecilkan pratinjau" else "Tampilkan pratinjau"
                            )
                        }
                    }

                    AnimatedVisibility(visible = canvasExpanded) {
                        LiveAppCanvas(
                            project = project,
                            splitViewEnabled = state.splitViewEnabled,
                            splitRatio = state.splitRatio,
                            previewTranslated = state.previewTranslatedStrings,
                            previewMode = state.canvasPreviewMode,
                            codeLanguage = state.selectedCodeLanguage,
                            parsedUiNodes = state.parsedCodeUiNodes,
                            externalSimulatedNode = externalSimulatedNode,
                            onSplitRatioChange = onSplitRatioChange,
                            onClickEditNode = { node -> inspectedVisualNode = node },
                            onToggleOverlayFromPreview = { onToggleOverlay(true) },
                            onCloseOverlayFromPreview = { onToggleOverlay(false) },
                            onUpdateOverlayModeFromPreview = { mode ->
                                onUpdateOverlayConfig { it.copy(controlMode = mode) }
                            },
                            onResizeOverlayFromPreview = { dw, dh ->
                                onUpdateOverlayConfig {
                                    it.copy(
                                        widthDp = (it.widthDp + dw).coerceIn(160f, 320f),
                                        heightDp = (it.heightDp + dh).coerceIn(104f, 220f)
                                    )
                                }
                            },
                            onTriggerOverlayPlayStopFromPreview = onTriggerOverlayPlayStop,
                            onSwitchOverlayRemoteFromPreview = {
                                onUpdateOverlayConfig { it.copy(enabled = true, controlMode = OverlayControlMode.REMOTE_DPAD) }
                            },
                            onTriggerOverlayRemoteKeyFromPreview = onTriggerOverlayRemoteKey,
                            onTriggerOverlayAutoMacroFromPreview = onToggleOverlayMacro,
                            onTriggerOverlayQuickApiFromPreview = { url -> onTriggerOverlayQuickApi(url, "POST") },
                            onOpenOverlaySettingsFromPreview = { cleanSelectTool(StudioTool.OVERLAY) },
                            onMediaPickedFromPreview = onMediaPicked,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(225.dp)
                                .padding(horizontal = 14.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .imePadding()
                            .padding(top = 6.dp)
                    ) {
                        ActiveToolContent(
                            state = state,
                            onSelectLayerCategory = onSelectLayerCategory,
                            onLayerSearchChange = onLayerSearchChange,
                            onToggleLayerVisibility = onToggleLayerVisibility,
                            onInspectLayer = onInspectLayer,
                            onSaveLayerText = onSaveLayerText,
                            onOpenLayerInCodeEditor = onOpenLayerInCodeEditor,
                            onSelectCodeLanguage = onSelectCodeLanguage,
                            onCodeEditorChange = onCodeEditorChange,
                            onSelectOpenedCodeFile = onSelectOpenedCodeFile,
                            onCloseOpenedCodeFile = onCloseOpenedCodeFile,
                            onEnableEditOpenedFile = onEnableEditOpenedFile,
                            onSaveCodeFile = onSaveCodeFile,
                            onSyncCodeToVisual = onSyncCodeToVisual,
                            onRegenerateCodeFromVisual = onRegenerateCodeFromVisual,
                            onToggleLiveCodeSync = onToggleLiveCodeSync,
                            onOpenCodeToVisualView = {
                                canvasExpanded = true
                                onSetCanvasPreviewMode(CanvasPreviewMode.CODE_TO_VISUAL)
                            },
                            onInsertButtonWithAction = onInsertButtonWithAction,
                            onInsertInputWithRole = onInsertInputWithRole,
                            onInsertStringRule = onInsertStringRule,
                            onInsertColorRule = onInsertColorRule,
                            onInsertReturnRule = onInsertReturnRule,
                            onExplainCode = onExplainCode,
                            onDismissCodeExplanation = onDismissCodeExplanation,
                            onToggleOverlay = onToggleOverlay,
                            onUpdateOverlayConfig = onUpdateOverlayConfig,
                            onTriggerOverlayPlayStop = onTriggerOverlayPlayStop,
                            onTriggerOverlayRemoteKey = onTriggerOverlayRemoteKey,
                            onToggleOverlayMacro = onToggleOverlayMacro,
                            onSetOverlayMacroInterval = onSetOverlayMacroInterval,
                            onTriggerOverlayQuickApi = onTriggerOverlayQuickApi,
                            onUpdateOverlayNote = onUpdateOverlayNote,
                            onMediaPicked = onMediaPicked,
                            onUpdateProtection = onUpdateProtection,
                            onApplyProtectionPreset = onApplyProtectionPreset,
                            onLockVault = onLockVault,
                            onUnlockVault = onUnlockVault,
                            onRunTerminalCommand = onRunTerminalCommand,
                            onClearTerminal = onClearTerminal,
                            onLaunchTermux = onLaunchTermux,
                            onUpdateIdentity = onUpdateIdentity,
                            onTogglePermission = onTogglePermission,
                            onApplyPreset = onApplyPreset,
                            onUpdateGrading = onUpdateGrading,
                            onPickCustomIcon = onPickCustomIcon,
                            onResetIcon = onResetIcon,
                            onUpdateIconStyle = onUpdateIconStyle,
                            onSelectLocale = onSelectLocale,
                            onAutoTranslateAll = onAutoTranslateAll,
                            onTogglePreviewTranslated = onTogglePreviewTranslated,
                            onStringSearchChange = onStringSearchChange,
                            onUpdateString = onUpdateString,
                            onUpdateSigningConfig = onUpdateSigningConfig,
                            onGenerateNewSigningKey = onGenerateNewSigningKey,
                            onImportKeystore = onImportKeystore,
                            onExportToUri = onExportToUri
                        )
                    }

                    // Scrollable Photo-Editor / Android Studio Tool Dock with safe navigation bar insets
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(StudioTool.entries, key = { it.id }) { tool ->
                                val selected = state.activeTool == tool
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent
                                        )
                                        .clickable { cleanSelectTool(tool) }
                                        .minimumInteractiveComponentSize()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("tool_tab_${tool.id}")
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.label,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = tool.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Overlay Aplikasi Target dirender langsung di dalam layar pratinjau aplikasi pada LiveAppCanvas.

            val targetNode = inspectedVisualNode
            if (targetNode != null) {
                VisualNodeInspectorDialog(
                    node = targetNode,
                    currentOverlay = project.current.overlayConfig,
                    onDismiss = { inspectedVisualNode = null },
                    onSave = { newLabel, newChecked, newRole, actions, overlayOverride ->
                        inspectedVisualNode = null
                        onUpdateParsedNode(targetNode, newLabel, newChecked, newRole, actions, overlayOverride)
                    },
                    onTestSimulate = { simNode ->
                        inspectedVisualNode = null
                        externalSimulatedNode = simNode to System.currentTimeMillis()
                    },
                    onDelete = {
                        inspectedVisualNode = null
                        onDeleteParsedNode(targetNode)
                    }
                )
            }
        }
    }
}

@Composable
private fun ActiveToolContent(
    state: EditorUiState,
    onSelectLayerCategory: (LayerCategory) -> Unit,
    onLayerSearchChange: (String) -> Unit,
    onToggleLayerVisibility: (String) -> Unit,
    onInspectLayer: (ApkLayerEntry?) -> Unit,
    onSaveLayerText: (String, String) -> Unit,
    onOpenLayerInCodeEditor: (ApkLayerEntry, Boolean) -> Unit,
    onSelectCodeLanguage: (CodeLanguage) -> Unit,
    onCodeEditorChange: (String) -> Unit,
    onSelectOpenedCodeFile: (String?) -> Unit,
    onCloseOpenedCodeFile: (String) -> Unit,
    onEnableEditOpenedFile: () -> Unit,
    onSaveCodeFile: () -> Unit,
    onSyncCodeToVisual: () -> Unit,
    onRegenerateCodeFromVisual: () -> Unit,
    onToggleLiveCodeSync: () -> Unit,
    onOpenCodeToVisualView: () -> Unit,
    onInsertButtonWithAction: (String, List<ButtonActionStep>, OverlayConfig?) -> Unit,
    onInsertInputWithRole: (String, InputFieldRole, List<ButtonActionStep>, OverlayConfig?) -> Unit,
    onInsertStringRule: (String, String, StringRuleType, ButtonActionStep?, Boolean, Boolean) -> Unit,
    onInsertColorRule: (String, String, ColorRuleTarget, ButtonActionStep?, Boolean) -> Unit,
    onInsertReturnRule: (String, ReturnRuleType, String, String, ButtonActionStep?) -> Unit,
    onExplainCode: () -> Unit,
    onDismissCodeExplanation: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onUpdateOverlayConfig: ((OverlayConfig) -> OverlayConfig) -> Unit,
    onTriggerOverlayPlayStop: () -> Unit,
    onTriggerOverlayRemoteKey: (String) -> Unit,
    onToggleOverlayMacro: () -> Unit,
    onSetOverlayMacroInterval: (Int) -> Unit,
    onTriggerOverlayQuickApi: (String, String) -> Unit,
    onUpdateOverlayNote: (String) -> Unit,
    onMediaPicked: (Uri, String) -> Unit,
    onUpdateProtection: ((ProtectionConfig) -> ProtectionConfig) -> Unit,
    onApplyProtectionPreset: (Boolean) -> Unit,
    onLockVault: (String) -> Unit,
    onUnlockVault: (String) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onClearTerminal: () -> Unit,
    onLaunchTermux: () -> Unit,
    onUpdateIdentity: (String?, String?, String?, Int?, Int?, Int?) -> Unit,
    onTogglePermission: (String) -> Unit,
    onApplyPreset: (ThemePresetLut) -> Unit,
    onUpdateGrading: (Long?, Long?, Long?, Float?, Float?, Float?) -> Unit,
    onPickCustomIcon: (Uri) -> Unit,
    onResetIcon: () -> Unit,
    onUpdateIconStyle: (IconMaskShape?, Float?, Float?, Long?, IconOverlayBadge?) -> Unit,
    onSelectLocale: (String) -> Unit,
    onAutoTranslateAll: () -> Unit,
    onTogglePreviewTranslated: () -> Unit,
    onStringSearchChange: (String) -> Unit,
    onUpdateString: (String, String) -> Unit,
    onUpdateSigningConfig: ((SigningConfig) -> SigningConfig) -> Unit,
    onGenerateNewSigningKey: () -> Unit,
    onImportKeystore: (Uri, String, String, String) -> Unit,
    onExportToUri: (Uri, String, Boolean) -> Unit
) {
    when (state.activeTool) {
        StudioTool.LAYERS -> LayersToolPanel(
            state = state,
            onSelectCategory = onSelectLayerCategory,
            onSearchChange = onLayerSearchChange,
            onToggleVisibility = onToggleLayerVisibility,
            onInspectLayer = onInspectLayer,
            onSaveLayerText = onSaveLayerText,
            onOpenInCodeEditor = onOpenLayerInCodeEditor
        )
        StudioTool.CODE -> CodeToolPanel(
            state = state,
            onSelectLanguage = onSelectCodeLanguage,
            onCodeChange = onCodeEditorChange,
            onSelectOpenedFile = onSelectOpenedCodeFile,
            onCloseOpenedFile = onCloseOpenedCodeFile,
            onEnableEditOpenedFile = onEnableEditOpenedFile,
            onSaveFile = onSaveCodeFile,
            onSyncToVisual = onSyncCodeToVisual,
            onRegenerateFromVisual = onRegenerateCodeFromVisual,
            onToggleLiveSync = onToggleLiveCodeSync,
            onOpenCodeToVisualView = onOpenCodeToVisualView,
            onInsertButtonWithAction = onInsertButtonWithAction,
            onInsertInputWithRole = onInsertInputWithRole,
            onInsertStringRule = onInsertStringRule,
            onInsertColorRule = onInsertColorRule,
            onInsertReturnRule = onInsertReturnRule,
            onExplainCode = onExplainCode,
            onDismissCodeExplanation = onDismissCodeExplanation,
            onLockVault = onLockVault,
            onUnlockVault = onUnlockVault
        )
        StudioTool.OVERLAY -> OverlayToolPanel(
            state = state,
            onToggleOverlay = onToggleOverlay,
            onUpdateOverlayConfig = onUpdateOverlayConfig,
            onTriggerPlayStop = onTriggerOverlayPlayStop,
            onTriggerRemoteKey = onTriggerOverlayRemoteKey,
            onToggleMacro = onToggleOverlayMacro,
            onSetMacroInterval = onSetOverlayMacroInterval,
            onTriggerQuickApi = onTriggerOverlayQuickApi,
            onUpdateNoteText = onUpdateOverlayNote,
            onMediaPicked = onMediaPicked
        )
        StudioTool.SHIELD -> ShieldToolPanel(
            state = state,
            onUpdateProtection = onUpdateProtection,
            onApplyPreset = onApplyProtectionPreset,
            onLockVault = onLockVault,
            onUnlockVault = onUnlockVault
        )
        StudioTool.TERMINAL -> TerminalToolPanel(
            state = state,
            onRunCommand = onRunTerminalCommand,
            onClearTerminal = onClearTerminal,
            onLaunchTermux = onLaunchTermux
        )
        StudioTool.ADJUST -> AdjustToolPanel(
            state = state,
            onUpdateIdentity = onUpdateIdentity,
            onTogglePermission = onTogglePermission
        )
        StudioTool.COLOR -> ColorToolPanel(
            state = state,
            onApplyPreset = onApplyPreset,
            onUpdateGrading = onUpdateGrading
        )
        StudioTool.ICON -> IconToolPanel(
            state = state,
            onPickCustomImage = onPickCustomIcon,
            onResetIcon = onResetIcon,
            onUpdateIconStyle = onUpdateIconStyle
        )
        StudioTool.TRANSLATE -> TranslateToolPanel(
            state = state,
            onSelectLocale = onSelectLocale,
            onAutoTranslateAll = onAutoTranslateAll,
            onTogglePreviewTranslated = onTogglePreviewTranslated,
            onSearchChange = onStringSearchChange,
            onUpdateString = onUpdateString
        )
        StudioTool.SIGNING -> SigningToolPanel(
            state = state,
            onUpdateSigningConfig = onUpdateSigningConfig,
            onGenerateNewKey = onGenerateNewSigningKey,
            onImportKeystore = onImportKeystore
        )
        StudioTool.EXPORT -> ExportToolPanel(
            state = state,
            onExportToUri = onExportToUri
        )
    }
}

@Composable
private fun CanvasModeSwitcher(
    previewMode: CanvasPreviewMode,
    nodeCount: Int,
    onSelectMode: (CanvasPreviewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isAppPreview = previewMode == CanvasPreviewMode.APP_STUDIO
        val isCodeVisual = previewMode == CanvasPreviewMode.CODE_TO_VISUAL

        Surface(
            color = if (isAppPreview) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectMode(CanvasPreviewMode.APP_STUDIO) }
                .minimumInteractiveComponentSize()
                .testTag("canvas_mode_app_studio")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Smartphone,
                    contentDescription = null,
                    tint = if (isAppPreview) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Pratinjau APK",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isAppPreview) FontWeight.Bold else FontWeight.Medium,
                    color = if (isAppPreview) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        Surface(
            color = if (isCodeVisual) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectMode(CanvasPreviewMode.CODE_TO_VISUAL) }
                .minimumInteractiveComponentSize()
                .testTag("canvas_mode_code_to_visual")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Code,
                    contentDescription = null,
                    tint = if (isCodeVisual) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Kode → Visual ($nodeCount)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isCodeVisual) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCodeVisual) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}


