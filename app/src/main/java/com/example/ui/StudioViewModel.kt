package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioRepository
import com.example.engine.ApkLayerEntry
import com.example.engine.ApkProject
import com.example.engine.ApkProjectSnapshot
import com.example.engine.ApkStringEntry
import com.example.engine.ButtonActionStep
import com.example.engine.ButtonActionType
import com.example.engine.CanvasPreviewMode
import com.example.engine.CodeExplainerEngine
import com.example.engine.CodeLanguage
import com.example.engine.CodeProtectionEngine
import com.example.engine.ColorRuleTarget
import com.example.engine.DexInspectorEngine
import com.example.engine.EditHistoryStep
import com.example.engine.ExportResult
import com.example.engine.FileExplanation
import com.example.engine.IconMaskShape
import com.example.engine.IconOverlayBadge
import com.example.engine.InputFieldRole
import com.example.engine.LayerCategory
import com.example.engine.OfflineTranslatorEngine
import com.example.engine.OpenedCodeFile
import com.example.engine.OverlayConfig
import com.example.engine.OverlayControlMode
import com.example.engine.ParsedUiNode
import com.example.engine.ProjectSourceType
import com.example.engine.ProtectionConfig
import com.example.engine.ReturnRuleType
import com.example.engine.SigningConfig
import com.example.engine.StringRuleType
import com.example.engine.StudioTool
import com.example.engine.TerminalEntry
import com.example.engine.ThemePresetLut
import com.example.engine.UiNodeType
import com.example.engine.UploadedMediaItem
import com.example.engine.VisualToCodeEngine
import com.example.engine.isOverlayAction
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class HubUiState(
    val projects: List<ApkProject> = emptyList(),
    val isImporting: Boolean = false,
    val isDarkTheme: Boolean = true,
    val errorMessage: String? = null
)

data class EditorUiState(
    val project: ApkProject? = null,
    val isLoading: Boolean = false,
    val activeTool: StudioTool = StudioTool.COLOR,
    val layerCategory: LayerCategory = LayerCategory.ALL,
    val layerSearchQuery: String = "",
    val stringSearchQuery: String = "",
    val inspectedLayer: ApkLayerEntry? = null,
    val layerExplanation: FileExplanation? = null,
    val codeExplanation: FileExplanation? = null,
    val apkScanSummary: String? = null,
    val splitViewEnabled: Boolean = true,
    val splitRatio: Float = 0.45f,
    val previewTranslatedStrings: Boolean = true,
    val undoStack: List<ApkProjectSnapshot> = emptyList(),
    val redoStack: List<ApkProjectSnapshot> = emptyList(),
    val historySteps: List<EditHistoryStep> = emptyList(),
    val isExporting: Boolean = false,
    val lastExportResult: ExportResult? = null,
    val statusMessage: String? = null,
    val selectedCodeLanguage: CodeLanguage = CodeLanguage.KOTLIN_COMPOSE,
    val codeEditorText: String = "",
    val isCodeDirty: Boolean = false,
    val openedFiles: List<OpenedCodeFile> = emptyList(),
    val activeOpenedFilePath: String? = null,
    val liveCodeSyncEnabled: Boolean = true,
    val canvasPreviewMode: CanvasPreviewMode = CanvasPreviewMode.APP_STUDIO,
    val parsedCodeUiNodes: List<ParsedUiNode> = emptyList(),
    val terminalEntries: List<TerminalEntry> = emptyList(),
    val isTermuxInstalled: Boolean = false,
    val isRunningTerminal: Boolean = false,
    val isSigningBusy: Boolean = false,
    val uploadedMediaItems: List<UploadedMediaItem> = emptyList(),
    val overlayLogs: List<String> = emptyList()
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioRepository(application)

    private val _hubState = MutableStateFlow(HubUiState())
    val hubState: StateFlow<HubUiState> = _hubState.asStateFlow()

    private val _editorState = MutableStateFlow(EditorUiState())
    val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

    private var macroTickerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureStarterBlueprints()
            repository.observeProjects().collect { list ->
                _hubState.update { it.copy(projects = list) }
            }
        }
    }

    fun toggleDarkTheme() {
        _hubState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun clearHubError() {
        _hubState.update { it.copy(errorMessage = null) }
    }

    fun importApkFromUri(uri: Uri, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _hubState.update { it.copy(isImporting = true, errorMessage = null) }
            runCatching {
                repository.importApkOrZip(uri)
            }.onSuccess { project ->
                _hubState.update { it.copy(isImporting = false) }
                onOpened(project.id)
            }.onFailure { err ->
                _hubState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = "Gagal membaca APK/ZIP: ${err.localizedMessage ?: "Format tidak didukung"}"
                    )
                }
            }
        }
    }

    fun createNewBlueprint(
        title: String,
        packageName: String,
        type: ProjectSourceType,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val cleanTitle = title.trim().ifBlank { "Aplikasi Baru" }
            val cleanPkg = packageName.trim().ifBlank { "com.canggi.appbaru" }
            val project = repository.createNewBlueprint(cleanTitle, cleanPkg, type)
            onCreated(project.id)
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
        }
    }

    fun openProjectInEditor(projectId: String) {
        viewModelScope.launch {
            _editorState.update { EditorUiState(isLoading = true) }
            val loaded = repository.getProject(projectId)
            val termuxReady = repository.isTermuxInstalled()
            val isLocked = loaded?.current?.protectionConfig?.isCodeLocked == true
            val initialCode = if (isLocked || loaded == null) "" else {
                VisualToCodeEngine.generateCode(loaded, CodeLanguage.KOTLIN_COMPOSE)
            }
            val scanSummary = loaded?.let { proj ->
                val dexCount = proj.layers.count { it.path.endsWith(".dex") }
                val resCount = proj.layers.count { it.category == LayerCategory.RESOURCES }
                val nativeCount = proj.layers.count { it.category == LayerCategory.NATIVE_LIBS }
                "Sistem membaca ${proj.layers.size} berkas ($dexCount DEX • $resCount Resource • $nativeCount Native). Ketuk berkas apa saja untuk penjelasan fungsi kode."
            }
            val welcomeTerminal = if (loaded != null) {
                listOf(
                    TerminalEntry(
                        id = UUID.randomUUID().toString(),
                        command = "canggi --init ${loaded.current.packageName}",
                        output = "Ruang kerja siap (${loaded.layers.size} lapisan). Ketik 'help' untuk daftar perintah studio & Termux."
                    )
                )
            } else emptyList()

            val initialNodes = VisualToCodeEngine.parseUiNodesFromCode(initialCode, CodeLanguage.KOTLIN_COMPOSE)
            _editorState.update {
                EditorUiState(
                    project = loaded,
                    isLoading = false,
                    apkScanSummary = scanSummary,
                    codeEditorText = initialCode,
                    parsedCodeUiNodes = initialNodes,
                    isTermuxInstalled = termuxReady,
                    terminalEntries = welcomeTerminal,
                    historySteps = if (loaded != null) {
                        listOf(
                            EditHistoryStep(
                                id = UUID.randomUUID().toString(),
                                timestamp = System.currentTimeMillis(),
                                tool = StudioTool.LAYERS,
                                summary = "Sesi studio dibuka (${loaded.layers.size} lapisan)"
                            )
                        )
                    } else emptyList()
                )
            }
        }
    }

    fun selectTool(tool: StudioTool) {
        val currentProj = _editorState.value.project
        if (tool == StudioTool.CODE && currentProj != null) {
            val activeFile = _editorState.value.openedFiles
                .firstOrNull { it.path == _editorState.value.activeOpenedFilePath }
            val isLocked = currentProj.current.protectionConfig.isCodeLocked
            if (activeFile != null && !isLocked) {
                val nodes = VisualToCodeEngine.parseUiNodesFromCode(activeFile.content, activeFile.language)
                _editorState.update {
                    it.copy(
                        activeTool = tool,
                        selectedCodeLanguage = activeFile.language,
                        codeEditorText = activeFile.content,
                        parsedCodeUiNodes = nodes,
                        isCodeDirty = activeFile.isDirty,
                        canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL
                    )
                }
            } else {
                val lang = _editorState.value.selectedCodeLanguage
                val code = if (isLocked) "" else if (!_editorState.value.isCodeDirty) {
                    VisualToCodeEngine.generateCode(currentProj, lang)
                } else {
                    _editorState.value.codeEditorText
                }
                val nodes = if (isLocked) emptyList() else VisualToCodeEngine.parseUiNodesFromCode(code, lang)
                _editorState.update {
                    it.copy(
                        activeTool = tool,
                        activeOpenedFilePath = null,
                        codeEditorText = code,
                        parsedCodeUiNodes = nodes,
                        canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL
                    )
                }
            }
        } else {
            val nextPreviewMode = if (tool in setOf(StudioTool.COLOR, StudioTool.ICON, StudioTool.TRANSLATE, StudioTool.ADJUST)) {
                CanvasPreviewMode.APP_STUDIO
            } else {
                _editorState.value.canvasPreviewMode
            }
            _editorState.update { it.copy(activeTool = tool, canvasPreviewMode = nextPreviewMode) }
        }
    }

    fun setCanvasPreviewMode(mode: CanvasPreviewMode) {
        _editorState.update { it.copy(canvasPreviewMode = mode) }
    }

    fun toggleLiveCodeSync() {
        _editorState.update { it.copy(liveCodeSyncEnabled = !it.liveCodeSyncEnabled) }
    }

    fun toggleSplitView() {
        _editorState.update { it.copy(splitViewEnabled = !it.splitViewEnabled) }
    }

    fun updateSplitRatio(ratio: Float) {
        _editorState.update { it.copy(splitRatio = ratio.coerceIn(0.08f, 0.92f)) }
    }

    fun togglePreviewTranslated() {
        _editorState.update { it.copy(previewTranslatedStrings = !it.previewTranslatedStrings) }
    }

    fun selectLayerCategory(category: LayerCategory) {
        _editorState.update { it.copy(layerCategory = category) }
    }

    fun updateLayerSearch(query: String) {
        _editorState.update { it.copy(layerSearchQuery = query) }
    }

    fun updateStringSearch(query: String) {
        _editorState.update { it.copy(stringSearchQuery = query) }
    }

    fun openLayerInspector(layer: ApkLayerEntry?) {
        val proj = _editorState.value.project
        val explanation = if (layer != null && proj != null) {
            CodeExplainerEngine.explainLayer(layer, proj)
        } else null
        _editorState.update {
            it.copy(
                inspectedLayer = layer,
                layerExplanation = explanation
            )
        }
    }

    fun toggleLayerVisibility(path: String) {
        val currentProject = _editorState.value.project ?: return
        val updatedLayers = currentProject.layers.map {
            if (it.path == path) it.copy(isVisible = !it.isVisible) else it
        }
        val updated = currentProject.copy(layers = updatedLayers)
        _editorState.update { it.copy(project = updated) }
        persistProject(updated)
    }

    fun updateLayerTextContent(path: String, newContent: String) {
        applySnapshotChange(
            tool = StudioTool.LAYERS,
            summary = "Edit berkas ${path.substringAfterLast('/')}",
            recordHistory = true
        ) { snap ->
            val map = snap.modifiedFileOverrides.toMutableMap()
            map[path] = newContent
            snap.copy(modifiedFileOverrides = map)
        }
        val currentProject = _editorState.value.project ?: return
        val updatedLayers = currentProject.layers.map {
            if (it.path == path) it.copy(isModified = true, previewContent = newContent) else it
        }
        val updated = currentProject.copy(layers = updatedLayers)
        _editorState.update {
            it.copy(
                project = updated,
                inspectedLayer = updatedLayers.firstOrNull { l -> l.path == path }
            )
        }
        persistProject(updated)
    }

    fun updateIdentity(
        appName: String? = null,
        packageName: String? = null,
        versionName: String? = null,
        versionCode: Int? = null,
        minSdk: Int? = null,
        targetSdk: Int? = null
    ) {
        applySnapshotChange(
            tool = StudioTool.ADJUST,
            summary = "Sesuaikan identitas & SDK",
            recordHistory = false
        ) { snap ->
            val updatedStrings = if (appName != null) {
                snap.strings.map { s ->
                    if (s.key == "app_name") s.copy(translatedValue = appName) else s
                }
            } else snap.strings

            snap.copy(
                appName = appName ?: snap.appName,
                packageName = packageName ?: snap.packageName,
                versionName = versionName ?: snap.versionName,
                versionCode = versionCode ?: snap.versionCode,
                minSdk = minSdk ?: snap.minSdk,
                targetSdk = targetSdk ?: snap.targetSdk,
                strings = updatedStrings
            )
        }
    }

    fun commitIdentityStep() {
        recordManualStep(StudioTool.ADJUST, "Simpan penyesuaian identitas & manifest")
    }

    fun togglePermission(permissionName: String) {
        applySnapshotChange(
            tool = StudioTool.ADJUST,
            summary = "Ubah izin ${permissionName.substringAfterLast('.')}",
            recordHistory = true
        ) { snap ->
            snap.copy(
                permissions = snap.permissions.map {
                    if (it.permissionName == permissionName) it.copy(isEnabled = !it.isEnabled) else it
                }
            )
        }
    }

    fun applyColorPreset(lut: ThemePresetLut) {
        applySnapshotChange(
            tool = StudioTool.COLOR,
            summary = "Terapkan LUT ${lut.name}",
            recordHistory = true
        ) { snap ->
            snap.copy(
                primaryColor = lut.primaryHex,
                secondaryColor = lut.secondaryHex,
                accentColor = lut.accentHex,
                surfaceColor = lut.surfaceHex,
                cornerRadiusDp = lut.cornerRadiusDp,
                iconBgColor = lut.surfaceHex
            )
        }
    }

    fun updateColorGrading(
        primaryColor: Long? = null,
        secondaryColor: Long? = null,
        accentColor: Long? = null,
        cornerRadiusDp: Float? = null,
        hueShift: Float? = null,
        saturation: Float? = null
    ) {
        applySnapshotChange(
            tool = StudioTool.COLOR,
            summary = "Gradasi warna & gaya UI",
            recordHistory = false
        ) { snap ->
            snap.copy(
                primaryColor = primaryColor ?: snap.primaryColor,
                secondaryColor = secondaryColor ?: snap.secondaryColor,
                accentColor = accentColor ?: snap.accentColor,
                cornerRadiusDp = cornerRadiusDp ?: snap.cornerRadiusDp,
                hueShift = hueShift ?: snap.hueShift,
                saturation = saturation ?: snap.saturation
            )
        }
    }

    fun updateIconStyling(
        maskShape: IconMaskShape? = null,
        scale: Float? = null,
        paddingDp: Float? = null,
        bgColor: Long? = null,
        badge: IconOverlayBadge? = null
    ) {
        applySnapshotChange(
            tool = StudioTool.ICON,
            summary = "Ubah gaya ikon adaptif",
            recordHistory = maskShape != null || badge != null || bgColor != null
        ) { snap ->
            snap.copy(
                iconMaskShape = maskShape ?: snap.iconMaskShape,
                iconScale = scale ?: snap.iconScale,
                iconPaddingDp = paddingDp ?: snap.iconPaddingDp,
                iconBgColor = bgColor ?: snap.iconBgColor,
                iconBadge = badge ?: snap.iconBadge
            )
        }
    }

    fun importCustomIconFromUri(uri: Uri) {
        val proj = _editorState.value.project ?: return
        viewModelScope.launch {
            val savedPath = repository.importCustomIcon(proj.id, uri)
            if (savedPath != null) {
                applySnapshotChange(
                    tool = StudioTool.ICON,
                    summary = "Ganti gambar ikon dari galeri",
                    recordHistory = true
                ) { snap ->
                    snap.copy(customIconPath = savedPath)
                }
            } else {
                _editorState.update { it.copy(statusMessage = "Gagal memuat gambar ikon.") }
            }
        }
    }

    fun resetCustomIcon() {
        applySnapshotChange(
            tool = StudioTool.ICON,
            summary = "Reset ke ikon asli",
            recordHistory = true
        ) { snap ->
            snap.copy(
                customIconPath = null,
                iconScale = 1f,
                iconPaddingDp = 8f,
                iconBadge = IconOverlayBadge.NONE
            )
        }
    }

    fun selectTargetLocale(localeCode: String) {
        applySnapshotChange(
            tool = StudioTool.TRANSLATE,
            summary = "Pilih bahasa target ($localeCode)",
            recordHistory = true
        ) { snap ->
            snap.copy(targetLocale = localeCode)
        }
    }

    fun translateSingleString(key: String, newValue: String) {
        applySnapshotChange(
            tool = StudioTool.TRANSLATE,
            summary = "Ubah teks $key",
            recordHistory = false
        ) { snap ->
            snap.copy(
                strings = snap.strings.map { entry ->
                    if (entry.key == key) entry.copy(translatedValue = newValue) else entry
                },
                appName = if (key == "app_name" && newValue.isNotBlank()) newValue else snap.appName
            )
        }
    }

    fun autoTranslateAllStrings() {
        val snap = _editorState.value.project?.current ?: return
        val locale = snap.targetLocale
        applySnapshotChange(
            tool = StudioTool.TRANSLATE,
            summary = "Terjemah otomatis semua string ($locale)",
            recordHistory = true
        ) { current ->
            val translated = current.strings.map { entry ->
                if (entry.key == "app_name") {
                    entry
                } else {
                    val result = OfflineTranslatorEngine.translateText(entry.originalValue, locale)
                    entry.copy(translatedValue = result)
                }
            }
            current.copy(strings = translated)
        }
        _editorState.update {
            it.copy(
                previewTranslatedStrings = true,
                statusMessage = "Terjemahan otomatis ($locale) diterapkan ke pratinjau."
            )
        }
    }

    fun undo() {
        val state = _editorState.value
        val project = state.project ?: return
        val prev = state.undoStack.lastOrNull() ?: return
        val newUndo = state.undoStack.dropLast(1)
        val newRedo = state.redoStack + project.current
        val restored = project.copy(current = prev)
        _editorState.update {
            it.copy(
                project = restored,
                undoStack = newUndo,
                redoStack = newRedo,
                historySteps = it.historySteps + EditHistoryStep(
                    id = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    tool = state.activeTool,
                    summary = "Urungkan perubahan"
                )
            )
        }
        persistProject(restored)
    }

    fun redo() {
        val state = _editorState.value
        val project = state.project ?: return
        val next = state.redoStack.lastOrNull() ?: return
        val newRedo = state.redoStack.dropLast(1)
        val newUndo = state.undoStack + project.current
        val restored = project.copy(current = next)
        _editorState.update {
            it.copy(
                project = restored,
                undoStack = newUndo,
                redoStack = newRedo,
                historySteps = it.historySteps + EditHistoryStep(
                    id = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    tool = state.activeTool,
                    summary = "Ulangi perubahan"
                )
            )
        }
        persistProject(restored)
    }

    fun exportCurrentProject(destUri: Uri, fileName: String, asSourceBundle: Boolean) {
        val project = _editorState.value.project ?: return
        viewModelScope.launch {
            _editorState.update { it.copy(isExporting = true, statusMessage = null) }
            runCatching {
                repository.exportProject(project, destUri, fileName, asSourceBundle)
            }.onSuccess { result ->
                _editorState.update {
                    it.copy(
                        isExporting = false,
                        lastExportResult = result,
                        statusMessage = result.summaryMessage
                    )
                }
            }.onFailure { err ->
                _editorState.update {
                    it.copy(
                        isExporting = false,
                        statusMessage = "Ekspor gagal: ${err.localizedMessage ?: "Kesalahan I/O"}"
                    )
                }
            }
        }
    }

    fun openLayerInCodeEditor(layer: ApkLayerEntry, readOnly: Boolean) {
        val proj = _editorState.value.project ?: return
        val isCodeProtected = proj.current.protectionConfig.isCodeLocked && (
            layer.category == LayerCategory.CODE ||
                layer.path.endsWith(".dex") ||
                layer.path.endsWith(".smali") ||
                layer.path.endsWith(".kt") ||
                layer.path.endsWith(".java")
            )
        if (isCodeProtected) {
            _editorState.update {
                it.copy(
                    inspectedLayer = null,
                    layerExplanation = null,
                    statusMessage = "Berkas dilindungi Brankas AES-256. Buka kunci terlebih dahulu di tab Perisai atau Kode."
                )
            }
            return
        }

        val targetLang = when {
            layer.path.endsWith(".dex") || layer.path.endsWith(".smali") -> CodeLanguage.SMALI
            layer.path.endsWith(".java") -> CodeLanguage.JAVA_ANDROID
            layer.path.endsWith(".kt") -> CodeLanguage.KOTLIN_COMPOSE
            layer.path.endsWith(".gradle") || layer.path.endsWith(".kts") -> CodeLanguage.GRADLE_KTS
            else -> CodeLanguage.XML_LAYOUT
        }

        val existingOpened = _editorState.value.openedFiles.firstOrNull { it.path == layer.path }
        val resolvedContent = existingOpened?.content ?: when {
            layer.path.endsWith(".dex") ->
                DexInspectorEngine.buildEditableDexSmali(layer.path, layer.previewContent, proj)
            else ->
                proj.current.modifiedFileOverrides[layer.path]
                    ?: layer.previewContent
                    ?: "// Konten berkas ${layer.path}\n// Ukuran: ${layer.uncompressedSize} byte"
        }

        val entry = OpenedCodeFile(
            path = layer.path,
            title = layer.path.substringAfterLast('/'),
            language = targetLang,
            content = resolvedContent,
            isReadOnly = readOnly,
            isDirty = existingOpened?.isDirty ?: false
        )

        val updatedOpened = _editorState.value.openedFiles
            .filterNot { it.path == layer.path } + entry
        val nodes = VisualToCodeEngine.parseUiNodesFromCode(resolvedContent, targetLang)

        _editorState.update {
            it.copy(
                activeTool = StudioTool.CODE,
                inspectedLayer = null,
                layerExplanation = null,
                openedFiles = updatedOpened,
                activeOpenedFilePath = layer.path,
                selectedCodeLanguage = targetLang,
                codeEditorText = resolvedContent,
                parsedCodeUiNodes = nodes,
                isCodeDirty = entry.isDirty,
                canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL,
                statusMessage = if (readOnly) {
                    "Melihat '${entry.title}' di halaman Kode (Mode Baca Saja)."
                } else {
                    "Mengedit '${entry.title}' di halaman Kode. Tekan 'Simpan File' setelah selesai."
                }
            )
        }
    }

    fun selectOpenedCodeFile(path: String?) {
        val state = _editorState.value
        val proj = state.project ?: return
        if (path == null) {
            val lang = state.selectedCodeLanguage
            val code = if (proj.current.protectionConfig.isCodeLocked) "" else VisualToCodeEngine.generateCode(proj, lang)
            val nodes = if (proj.current.protectionConfig.isCodeLocked) emptyList() else VisualToCodeEngine.parseUiNodesFromCode(code, lang)
            _editorState.update {
                it.copy(
                    activeOpenedFilePath = null,
                    codeEditorText = code,
                    parsedCodeUiNodes = nodes,
                    isCodeDirty = false
                )
            }
        } else {
            val file = state.openedFiles.firstOrNull { it.path == path } ?: return
            val nodes = VisualToCodeEngine.parseUiNodesFromCode(file.content, file.language)
            _editorState.update {
                it.copy(
                    activeOpenedFilePath = file.path,
                    selectedCodeLanguage = file.language,
                    codeEditorText = file.content,
                    parsedCodeUiNodes = nodes,
                    isCodeDirty = file.isDirty
                )
            }
        }
    }

    fun enableEditOnActiveOpenedFile() {
        val activePath = _editorState.value.activeOpenedFilePath ?: return
        _editorState.update { state ->
            state.copy(
                openedFiles = state.openedFiles.map { f ->
                    if (f.path == activePath) f.copy(isReadOnly = false) else f
                },
                statusMessage = "Mode Edit diaktifkan untuk '${activePath.substringAfterLast('/')}'."
            )
        }
    }

    fun closeOpenedCodeFile(path: String) {
        val state = _editorState.value
        val remaining = state.openedFiles.filterNot { it.path == path }
        if (state.activeOpenedFilePath == path) {
            val fallback = remaining.lastOrNull()
            if (fallback != null) {
                val nodes = VisualToCodeEngine.parseUiNodesFromCode(fallback.content, fallback.language)
                _editorState.update {
                    it.copy(
                        openedFiles = remaining,
                        activeOpenedFilePath = fallback.path,
                        selectedCodeLanguage = fallback.language,
                        codeEditorText = fallback.content,
                        parsedCodeUiNodes = nodes,
                        isCodeDirty = fallback.isDirty
                    )
                }
            } else {
                _editorState.update { it.copy(openedFiles = remaining, activeOpenedFilePath = null) }
                selectOpenedCodeFile(null)
            }
        } else {
            _editorState.update { it.copy(openedFiles = remaining) }
        }
    }

    fun saveActiveCodeFile() {
        val state = _editorState.value
        val proj = state.project ?: return
        if (proj.current.protectionConfig.isCodeLocked) return

        val activePath = state.activeOpenedFilePath
        if (activePath != null) {
            val contentToSave = state.codeEditorText
            val updatedOverrides = proj.current.modifiedFileOverrides.toMutableMap().apply {
                put(activePath, contentToSave)
            }
            val updatedLayers = proj.layers.map { layer ->
                if (layer.path == activePath) {
                    layer.copy(isModified = true, previewContent = contentToSave)
                } else {
                    layer
                }
            }
            val updatedProj = proj.copy(
                layers = updatedLayers,
                current = proj.current.copy(modifiedFileOverrides = updatedOverrides)
            )
            val updatedFiles = state.openedFiles.map { f ->
                if (f.path == activePath) f.copy(content = contentToSave, isDirty = false) else f
            }
            val fileName = activePath.substringAfterLast('/')
            _editorState.update {
                it.copy(
                    project = updatedProj,
                    openedFiles = updatedFiles,
                    isCodeDirty = false,
                    historySteps = it.historySteps + EditHistoryStep(
                        id = UUID.randomUUID().toString(),
                        timestamp = System.currentTimeMillis(),
                        tool = StudioTool.CODE,
                        summary = "Simpan file $fileName"
                    ),
                    statusMessage = "File '$fileName' berhasil disimpan ke proyek APK!"
                )
            }
            persistProject(updatedProj)
        } else {
            val lang = state.selectedCodeLanguage
            val code = state.codeEditorText
            val nodes = VisualToCodeEngine.parseUiNodesFromCode(code, lang)
            applySnapshotChange(
                tool = StudioTool.CODE,
                summary = "Simpan file MainActivity.${lang.extension}",
                recordHistory = true
            ) { snap ->
                val parsed = VisualToCodeEngine.parseCodeBackToVisual(code, snap)
                val updatedOverrides = parsed.codeOverrides.toMutableMap().apply { put(lang, code) }
                parsed.copy(codeOverrides = updatedOverrides)
            }
            _editorState.update {
                it.copy(
                    isCodeDirty = false,
                    parsedCodeUiNodes = nodes,
                    statusMessage = "File 'MainActivity.${lang.extension}' berhasil disimpan!"
                )
            }
        }
    }

    fun selectCodeLanguage(language: CodeLanguage) {
        val proj = _editorState.value.project ?: return
        if (proj.current.protectionConfig.isCodeLocked) {
            _editorState.update {
                it.copy(
                    selectedCodeLanguage = language,
                    activeOpenedFilePath = null,
                    codeEditorText = "",
                    parsedCodeUiNodes = emptyList(),
                    statusMessage = "Kode sedang dikunci di Brankas AES-256. Buka kunci di tab Perisai atau Kode."
                )
            }
            return
        }
        val generated = VisualToCodeEngine.generateCode(proj, language)
        val nodes = VisualToCodeEngine.parseUiNodesFromCode(generated, language)
        _editorState.update {
            it.copy(
                selectedCodeLanguage = language,
                activeOpenedFilePath = null,
                codeEditorText = generated,
                parsedCodeUiNodes = nodes,
                isCodeDirty = false
            )
        }
    }

    fun updateCodeEditorText(newText: String) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        val lang = state.selectedCodeLanguage
        val activePath = state.activeOpenedFilePath
        if (activePath != null) {
            val activeFile = state.openedFiles.firstOrNull { it.path == activePath }
            if (activeFile?.isReadOnly == true) return
            val nodes = VisualToCodeEngine.parseUiNodesFromCode(newText, lang)
            _editorState.update { cur ->
                cur.copy(
                    codeEditorText = newText,
                    parsedCodeUiNodes = nodes,
                    isCodeDirty = true,
                    openedFiles = cur.openedFiles.map { f ->
                        if (f.path == activePath) f.copy(content = newText, isDirty = true) else f
                    }
                )
            }
            return
        }

        val nodes = VisualToCodeEngine.parseUiNodesFromCode(newText, lang)
        if (state.liveCodeSyncEnabled && state.project != null) {
            val prevProj = state.project
            val parsedSnap = VisualToCodeEngine.parseCodeBackToVisual(newText, prevProj.current)
            val updatedOverrides = parsedSnap.codeOverrides.toMutableMap().apply { put(lang, newText) }
            val updatedProject = prevProj.copy(current = parsedSnap.copy(codeOverrides = updatedOverrides))
            _editorState.update {
                it.copy(
                    project = updatedProject,
                    codeEditorText = newText,
                    parsedCodeUiNodes = nodes,
                    isCodeDirty = false,
                    canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL
                )
            }
            persistProject(updatedProject)
        } else {
            _editorState.update {
                it.copy(
                    codeEditorText = newText,
                    parsedCodeUiNodes = nodes,
                    isCodeDirty = true
                )
            }
        }
    }

    fun insertStringRuleSnippet(
        keyOrReg: String,
        value: String,
        ruleType: StringRuleType,
        boundAction: ButtonActionStep?,
        syncToStringsXml: Boolean,
        protectFlag: Boolean
    ) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        if (state.activeOpenedFilePath != null) {
            enableEditOnActiveOpenedFile()
        }
        val snippet = VisualToCodeEngine.buildStringRuleSnippet(
            language = state.selectedCodeLanguage,
            keyOrReg = keyOrReg,
            value = value,
            ruleType = ruleType,
            boundAction = boundAction,
            protectFlag = protectFlag
        )
        val nextText = if (state.codeEditorText.isBlank()) snippet else "${state.codeEditorText}\n$snippet"
        updateCodeEditorText(nextText)
        if (syncToStringsXml) {
            val strKey = keyOrReg.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").ifBlank { "str_custom" }
            applySnapshotChange(
                tool = StudioTool.CODE,
                summary = "Tambah string '$strKey' (${ruleType.label})",
                recordHistory = true
            ) { snap ->
                val exists = snap.strings.any { it.key == strKey }
                val nextStrings = if (exists) {
                    snap.strings.map { if (it.key == strKey) it.copy(translatedValue = value) else it }
                } else {
                    snap.strings + ApkStringEntry(strKey, value, value, ruleType.label)
                }
                snap.copy(strings = nextStrings)
            }
        }
        _editorState.update {
            it.copy(
                canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL,
                statusMessage = "Aturan String (${ruleType.label}) ditambahkan."
            )
        }
    }

    fun insertColorRuleSnippet(
        keyOrReg: String,
        hexColor: String,
        targetRule: ColorRuleTarget,
        boundAction: ButtonActionStep?,
        applyToTheme: Boolean
    ) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        if (state.activeOpenedFilePath != null) {
            enableEditOnActiveOpenedFile()
        }
        val snippet = VisualToCodeEngine.buildColorRuleSnippet(
            language = state.selectedCodeLanguage,
            keyOrReg = keyOrReg,
            hexColor = hexColor,
            targetRule = targetRule,
            boundAction = boundAction
        )
        val nextText = if (state.codeEditorText.isBlank()) snippet else "${state.codeEditorText}\n$snippet"
        updateCodeEditorText(nextText)
        if (applyToTheme) {
            val cleanHex = hexColor.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
                .uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
                .let { if (it.length == 6) "FF$it" else it.padStart(8, 'F').take(8) }
            val parsedColor = cleanHex.toLongOrNull(16)
            if (parsedColor != null) {
                applySnapshotChange(
                    tool = StudioTool.CODE,
                    summary = "Terapkan warna ${targetRule.label} (#$cleanHex)",
                    recordHistory = true
                ) { snap ->
                    when (targetRule) {
                        ColorRuleTarget.PRIMARY_THEME -> snap.copy(primaryColor = parsedColor)
                        ColorRuleTarget.BUTTON_ACCENT -> snap.copy(secondaryColor = parsedColor)
                        ColorRuleTarget.SURFACE_CARD -> snap.copy(surfaceColor = parsedColor)
                        else -> snap.copy(accentColor = parsedColor)
                    }
                }
            }
        }
        _editorState.update {
            it.copy(
                statusMessage = "Aturan Warna (${targetRule.label}) disisipkan."
            )
        }
    }

    fun insertReturnRuleSnippet(
        methodName: String,
        returnType: ReturnRuleType,
        returnValue: String,
        conditionRule: String,
        preReturnAction: ButtonActionStep?
    ) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        if (state.activeOpenedFilePath != null) {
            enableEditOnActiveOpenedFile()
        }
        val snippet = VisualToCodeEngine.buildReturnRuleSnippet(
            language = state.selectedCodeLanguage,
            methodName = methodName,
            returnType = returnType,
            returnValue = returnValue,
            conditionRule = conditionRule,
            preReturnAction = preReturnAction
        )
        val nextText = if (state.codeEditorText.isBlank()) snippet else "${state.codeEditorText}\n$snippet"
        updateCodeEditorText(nextText)
        _editorState.update {
            it.copy(
                statusMessage = "Aturan Return (${returnType.label}) ditambahkan ke kode."
            )
        }
    }

    fun insertButtonWithAction(
        label: String,
        actions: List<ButtonActionStep>,
        overlayOverride: OverlayConfig? = null
    ) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        if (state.activeOpenedFilePath != null) {
            enableEditOnActiveOpenedFile()
        }
        val snippet = VisualToCodeEngine.buildButtonSnippetForActions(
            language = state.selectedCodeLanguage,
            label = label,
            actions = actions
        )
        val nextText = if (state.codeEditorText.isBlank()) snippet else "${state.codeEditorText}\n$snippet"
        updateCodeEditorText(nextText)
        if (overlayOverride != null && actions.any { it.actionType.isOverlayAction() }) {
            updateOverlayConfig { overlayOverride }
        }
        val activeCount = actions.count { it.actionType != ButtonActionType.NONE }
        _editorState.update {
            it.copy(
                canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL,
                statusMessage = "Tombol '$label' ditambahkan ($activeCount fungsi)."
            )
        }
    }

    fun insertInputWithRoleAndAction(
        label: String,
        inputRole: InputFieldRole,
        actions: List<ButtonActionStep>,
        overlayOverride: OverlayConfig? = null
    ) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        if (state.activeOpenedFilePath != null) {
            enableEditOnActiveOpenedFile()
        }
        val snippet = VisualToCodeEngine.buildInputSnippetForActions(
            language = state.selectedCodeLanguage,
            label = label,
            inputRole = inputRole,
            actions = actions
        )
        val nextText = if (state.codeEditorText.isBlank()) snippet else "${state.codeEditorText}\n$snippet"
        updateCodeEditorText(nextText)
        if (overlayOverride != null && actions.any { it.actionType.isOverlayAction() }) {
            updateOverlayConfig { overlayOverride }
        }
        val activeCount = actions.count { it.actionType != ButtonActionType.NONE }
        _editorState.update {
            it.copy(
                canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL,
                statusMessage = "Input '${inputRole.label}' ditambahkan ($activeCount fungsi)."
            )
        }
    }

    fun updateParsedNodeInCode(
        oldNode: ParsedUiNode,
        newLabel: String,
        newChecked: Boolean,
        newInputRole: InputFieldRole,
        actions: List<ButtonActionStep>,
        overlayOverride: OverlayConfig? = null
    ) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        if (state.activeOpenedFilePath != null) {
            enableEditOnActiveOpenedFile()
        }
        val lang = state.selectedCodeLanguage
        val snippet = when (oldNode.type) {
            UiNodeType.BUTTON -> VisualToCodeEngine.buildButtonSnippetForActions(lang, newLabel, actions)
            UiNodeType.INPUT -> VisualToCodeEngine.buildInputSnippetForActions(lang, newLabel, newInputRole, actions)
            else -> VisualToCodeEngine.buildSimpleNodeSnippet(lang, oldNode.type, newLabel, newChecked)
        }
        val replaced = VisualToCodeEngine.replaceUiNodeInCode(state.codeEditorText, oldNode, snippet)
        updateCodeEditorText(replaced)
        if (overlayOverride != null && actions.any { it.actionType.isOverlayAction() }) {
            updateOverlayConfig { overlayOverride }
        }
        recordManualStep(StudioTool.CODE, "Edit ${oldNode.type.label} '$newLabel' dari pratinjau visual")
        _editorState.update {
            it.copy(
                canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL,
                statusMessage = "${oldNode.type.label} '$newLabel' diperbarui ke kode ${lang.label}."
            )
        }
    }

    fun deleteParsedNodeFromCode(node: ParsedUiNode) {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        if (state.activeOpenedFilePath != null) {
            enableEditOnActiveOpenedFile()
        }
        val nextCode = VisualToCodeEngine.deleteUiNodeInCode(state.codeEditorText, node)
        updateCodeEditorText(nextCode)
        recordManualStep(StudioTool.CODE, "Hapus ${node.type.label} '${node.label}' dari kode")
        _editorState.update {
            it.copy(statusMessage = "${node.type.label} '${node.label}' dihapus dari kode.")
        }
    }

    fun explainCurrentCode() {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) {
            _editorState.update { it.copy(statusMessage = "Buka kunci Brankas Kode terlebih dahulu untuk menganalisis kode.") }
            return
        }
        val explanation = CodeExplainerEngine.explainCodeSnippet(state.codeEditorText, state.selectedCodeLanguage)
        _editorState.update { it.copy(codeExplanation = explanation) }
    }

    fun dismissCodeExplanation() {
        _editorState.update { it.copy(codeExplanation = null) }
    }

    fun syncCodeToVisual() {
        val state = _editorState.value
        if (state.project?.current?.protectionConfig?.isCodeLocked == true) return
        val lang = state.selectedCodeLanguage
        val code = state.codeEditorText
        val nodes = VisualToCodeEngine.parseUiNodesFromCode(code, lang)
        applySnapshotChange(
            tool = StudioTool.CODE,
            summary = "Sinkron kode ${lang.label} ke Visual Canvas",
            recordHistory = true
        ) { snap ->
            val parsed = VisualToCodeEngine.parseCodeBackToVisual(code, snap)
            val updatedOverrides = parsed.codeOverrides.toMutableMap().apply { put(lang, code) }
            parsed.copy(codeOverrides = updatedOverrides)
        }
        _editorState.update {
            it.copy(
                isCodeDirty = false,
                parsedCodeUiNodes = nodes,
                canvasPreviewMode = CanvasPreviewMode.CODE_TO_VISUAL,
                statusMessage = "Kode ${lang.label} disinkronkan (${nodes.size} elemen visual)."
            )
        }
    }

    fun regenerateCodeFromVisual() {
        val proj = _editorState.value.project ?: return
        if (proj.current.protectionConfig.isCodeLocked) return
        val lang = _editorState.value.selectedCodeLanguage
        val fresh = VisualToCodeEngine.generateFreshCode(proj, lang)
        val nodes = VisualToCodeEngine.parseUiNodesFromCode(fresh, lang)
        applySnapshotChange(
            tool = StudioTool.CODE,
            summary = "Muat ulang kode ${lang.label} dari Visual",
            recordHistory = true
        ) { snap ->
            val map = snap.codeOverrides.toMutableMap().apply { remove(lang) }
            snap.copy(codeOverrides = map)
        }
        _editorState.update {
            it.copy(
                codeEditorText = fresh,
                parsedCodeUiNodes = nodes,
                isCodeDirty = false,
                statusMessage = "Kode ${lang.label} diperbarui dari tampilan visual."
            )
        }
    }

    fun updateProtectionConfig(transform: (ProtectionConfig) -> ProtectionConfig) {
        applySnapshotChange(
            tool = StudioTool.SHIELD,
            summary = "Perbarui lapisan Perisai Kode",
            recordHistory = false
        ) { snap ->
            snap.copy(protectionConfig = transform(snap.protectionConfig))
        }
    }

    fun applyProtectionPreset(maximumParanoid: Boolean) {
        applySnapshotChange(
            tool = StudioTool.SHIELD,
            summary = if (maximumParanoid) "Aktifkan Perisai Maksimal (5 Lapis)" else "Aktifkan Perisai Standar",
            recordHistory = true
        ) { snap ->
            val curr = snap.protectionConfig
            snap.copy(
                protectionConfig = if (maximumParanoid) {
                    curr.copy(
                        encryptStringsAesGcm = true,
                        obfuscateIdentifiers = true,
                        flattenControlFlow = true,
                        antiTamperSeal = true,
                        stripDebugInfo = true,
                        obfuscationStrength = 3,
                        lastProtectedAt = System.currentTimeMillis()
                    )
                } else {
                    curr.copy(
                        encryptStringsAesGcm = true,
                        obfuscateIdentifiers = true,
                        flattenControlFlow = false,
                        antiTamperSeal = true,
                        stripDebugInfo = true,
                        obfuscationStrength = 2,
                        lastProtectedAt = System.currentTimeMillis()
                    )
                }
            )
        }
        _editorState.update {
            it.copy(statusMessage = if (maximumParanoid) "Seluruh 5 lapisan Perisai Kode aktif." else "Preset Perisai Standar diaktifkan.")
        }
    }

    fun lockCodeVault(passphrase: String) {
        val proj = _editorState.value.project ?: return
        runCatching {
            CodeProtectionEngine.lockCodeVault(passphrase, proj, proj.current.protectionConfig)
        }.onSuccess { lockedConfig ->
            val redactedLayers = proj.layers.map { layer ->
                if (layer.category == LayerCategory.CODE || layer.path.endsWith(".kt") || layer.path.endsWith(".java") || layer.path.endsWith(".smali")) {
                    layer.copy(previewContent = "// [TERSEMBUNYI • BRANKAS AES-256-GCM TERKUNCI]")
                } else {
                    layer
                }
            }
            val nextSnap = proj.current.copy(
                codeOverrides = emptyMap(),
                protectionConfig = lockedConfig
            )
            val updated = proj.copy(layers = redactedLayers, current = nextSnap)
            _editorState.update {
                it.copy(
                    project = updated,
                    codeEditorText = "",
                    parsedCodeUiNodes = emptyList(),
                    inspectedLayer = null,
                    layerExplanation = null,
                    codeExplanation = null,
                    statusMessage = "Kode berhasil disembunyikan & dikunci dengan enkripsi AES-256-GCM."
                )
            }
            recordManualStep(StudioTool.SHIELD, "Kunci & sembunyikan kode di Brankas AES-256")
            persistProject(updated)
        }.onFailure { err ->
            _editorState.update {
                it.copy(statusMessage = err.localizedMessage ?: "Gagal mengunci kode.")
            }
        }
    }

    fun unlockCodeVault(passphrase: String) {
        val proj = _editorState.value.project ?: return
        runCatching {
            CodeProtectionEngine.unlockCodeVault(passphrase, proj.current.protectionConfig)
        }.onSuccess { (unlockedConfig, restoredCodes, restoredLayers) ->
            val restoredProjectLayers = proj.layers.map { layer ->
                val plain = restoredLayers[layer.path]
                if (plain != null) layer.copy(previewContent = plain) else layer
            }
            val nextSnap = proj.current.copy(
                codeOverrides = restoredCodes,
                protectionConfig = unlockedConfig
            )
            val updated = proj.copy(layers = restoredProjectLayers, current = nextSnap)
            val lang = _editorState.value.selectedCodeLanguage
            val visibleCode = VisualToCodeEngine.generateCode(updated, lang)
            val nodes = VisualToCodeEngine.parseUiNodesFromCode(visibleCode, lang)
            _editorState.update {
                it.copy(
                    project = updated,
                    codeEditorText = visibleCode,
                    parsedCodeUiNodes = nodes,
                    statusMessage = "Brankas kode berhasil dibuka."
                )
            }
            recordManualStep(StudioTool.SHIELD, "Buka kunci Brankas Kode AES-256")
            persistProject(updated)
        }.onFailure { err ->
            _editorState.update {
                it.copy(statusMessage = err.localizedMessage ?: "Kata sandi brankas salah.")
            }
        }
    }

    fun runTerminalCommand(rawCommand: String) {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return
        if (trimmed.equals("clear", ignoreCase = true)) {
            _editorState.update { it.copy(terminalEntries = emptyList()) }
            return
        }
        val proj = _editorState.value.project ?: return
        viewModelScope.launch {
            _editorState.update { it.copy(isRunningTerminal = true) }
            val (output, isError) = repository.runTerminalCommand(proj, trimmed)
            val entry = TerminalEntry(
                id = UUID.randomUUID().toString(),
                command = trimmed,
                output = output,
                isError = isError
            )
            _editorState.update {
                it.copy(
                    isRunningTerminal = false,
                    terminalEntries = (it.terminalEntries + entry).takeLast(50)
                )
            }
        }
    }

    fun clearTerminal() {
        _editorState.update { it.copy(terminalEntries = emptyList()) }
    }

    fun launchTermuxApp() {
        val launched = repository.launchTermux()
        if (!launched) {
            _editorState.update {
                it.copy(statusMessage = "Termux belum terpasang di perangkat. Gunakan Terminal Studio bawaan atau ketik 'termux-env'.")
            }
        }
    }

    fun updateSigningConfig(transform: (SigningConfig) -> SigningConfig) {
        applySnapshotChange(
            tool = StudioTool.SIGNING,
            summary = "Perbarui konfigurasi tanda tangan",
            recordHistory = false
        ) { snap ->
            snap.copy(signingConfig = transform(snap.signingConfig))
        }
    }

    fun generateNewSigningKey() {
        val proj = _editorState.value.project ?: return
        viewModelScope.launch {
            _editorState.update { it.copy(isSigningBusy = true) }
            runCatching {
                repository.generateSigningKey(proj.id, proj.current.signingConfig)
            }.onSuccess { updatedSign ->
                applySnapshotChange(
                    tool = StudioTool.SIGNING,
                    summary = "Buat kunci tanda tangan ${updatedSign.algorithm.label}",
                    recordHistory = true
                ) { snap ->
                    snap.copy(signingConfig = updatedSign)
                }
                _editorState.update {
                    it.copy(
                        isSigningBusy = false,
                        statusMessage = "Kunci ${updatedSign.keyAlias} (${updatedSign.algorithm.label}) berhasil dibuat."
                    )
                }
            }.onFailure { err ->
                _editorState.update {
                    it.copy(
                        isSigningBusy = false,
                        statusMessage = "Gagal membuat kunci: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun importKeystoreUri(uri: Uri, storePass: String, alias: String, keyPass: String) {
        val proj = _editorState.value.project ?: return
        viewModelScope.launch {
            _editorState.update { it.copy(isSigningBusy = true) }
            runCatching {
                repository.importKeystore(proj.id, uri, storePass, alias, keyPass, proj.current.signingConfig)
            }.onSuccess { updatedSign ->
                applySnapshotChange(
                    tool = StudioTool.SIGNING,
                    summary = "Impor keystore (${updatedSign.keyAlias})",
                    recordHistory = true
                ) { snap ->
                    snap.copy(signingConfig = updatedSign)
                }
                _editorState.update {
                    it.copy(
                        isSigningBusy = false,
                        statusMessage = "Keystore '${updatedSign.keyAlias}' berhasil dimuat."
                    )
                }
            }.onFailure { err ->
                _editorState.update {
                    it.copy(
                        isSigningBusy = false,
                        statusMessage = err.localizedMessage ?: "Gagal mengimpor keystore."
                    )
                }
            }
        }
    }

    fun toggleOverlayEnabled(enabled: Boolean? = null) {
        val curr = _editorState.value.project?.current?.overlayConfig ?: return
        val nextEnabled = enabled ?: !curr.enabled
        if (!nextEnabled) {
            macroTickerJob?.cancel()
        }
        applySnapshotChange(
            tool = StudioTool.OVERLAY,
            summary = if (nextEnabled) "Aktifkan Overlay Mengambang" else "Nonaktifkan Overlay",
            recordHistory = true
        ) { snap ->
            snap.copy(
                overlayConfig = snap.overlayConfig.copy(
                    enabled = nextEnabled,
                    macroRunning = if (nextEnabled) snap.overlayConfig.macroRunning else false
                )
            )
        }
        appendOverlayLog(if (nextEnabled) "Overlay diaktifkan (${curr.widthDp.toInt()}x${curr.heightDp.toInt()}dp)" else "Overlay dinonaktifkan")
        _editorState.update {
            it.copy(
                statusMessage = if (nextEnabled) {
                    "Overlay diaktifkan (${curr.controlMode.label}). Geser jendela overlay di layar."
                } else {
                    "Overlay dinonaktifkan."
                }
            )
        }
    }

    fun updateOverlayConfig(transform: (OverlayConfig) -> OverlayConfig) {
        applySnapshotChange(
            tool = StudioTool.OVERLAY,
            summary = "Atur ukuran & mode Overlay",
            recordHistory = false
        ) { snap ->
            snap.copy(overlayConfig = transform(snap.overlayConfig))
        }
    }

    fun triggerOverlayPlayStop(forceModeSwitch: Boolean = false) {
        val curr = _editorState.value.project?.current?.overlayConfig ?: return
        val nextPlaying = !curr.isPlaying
        applySnapshotChange(
            tool = StudioTool.OVERLAY,
            summary = if (nextPlaying) "Overlay Play" else "Overlay Stop",
            recordHistory = false
        ) { snap ->
            snap.copy(
                overlayConfig = snap.overlayConfig.copy(
                    enabled = true,
                    controlMode = if (forceModeSwitch) OverlayControlMode.PLAY_STOP else snap.overlayConfig.controlMode,
                    isPlaying = nextPlaying
                )
            )
        }
        val msg = if (nextPlaying) "Overlay: PLAY aktif" else "Overlay: STOP / Dijeda"
        appendOverlayLog(msg)
        _editorState.update { it.copy(statusMessage = msg) }
    }

    fun triggerOverlayRemoteKey(keyName: String) {
        applySnapshotChange(
            tool = StudioTool.OVERLAY,
            summary = "Remote Overlay: $keyName",
            recordHistory = false
        ) { snap ->
            snap.copy(
                overlayConfig = snap.overlayConfig.copy(
                    enabled = true,
                    controlMode = OverlayControlMode.REMOTE_DPAD,
                    activeRemoteKey = keyName
                )
            )
        }
        appendOverlayLog("Remote Key -> $keyName")
    }

    fun toggleOverlayMacroRunning(forceStart: Boolean? = null) {
        val curr = _editorState.value.project?.current?.overlayConfig ?: return
        val nextRunning = forceStart ?: !curr.macroRunning
        macroTickerJob?.cancel()
        applySnapshotChange(
            tool = StudioTool.OVERLAY,
            summary = if (nextRunning) "Mulai Auto-Tap Macro" else "Hentikan Auto-Tap Macro",
            recordHistory = false
        ) { snap ->
            snap.copy(
                overlayConfig = snap.overlayConfig.copy(
                    enabled = true,
                    controlMode = OverlayControlMode.AUTO_MACRO,
                    macroRunning = nextRunning
                )
            )
        }
        if (nextRunning) {
            appendOverlayLog("Auto-Tap Macro dimulai (interval ${curr.macroIntervalSec}d)")
            macroTickerJob = viewModelScope.launch {
                while (isActive) {
                    val intervalMs = (_editorState.value.project?.current?.overlayConfig?.macroIntervalSec ?: 2)
                        .coerceIn(1, 15) * 1000L
                    delay(intervalMs)
                    val latest = _editorState.value.project?.current?.overlayConfig
                    if (latest == null || !latest.enabled || !latest.macroRunning) break
                    val nextCount = latest.macroCycleCount + 1
                    updateOverlayConfig { it.copy(macroCycleCount = nextCount) }
                    appendOverlayLog("Auto-Tap Siklus #$nextCount dieksekusi")
                }
            }
        } else {
            appendOverlayLog("Auto-Tap Macro dihentikan (${curr.macroCycleCount} siklus)")
        }
    }

    fun setOverlayMacroInterval(sec: Int) {
        val clamped = sec.coerceIn(1, 10)
        updateOverlayConfig { it.copy(macroIntervalSec = clamped) }
        appendOverlayLog("Interval Auto-Tap diubah ke ${clamped}d")
    }

    fun triggerOverlayQuickApi(url: String, method: String = "POST") {
        val targetUrl = url.trim().ifBlank { "https://api.example.com/pos/ping" }
        applySnapshotChange(
            tool = StudioTool.OVERLAY,
            summary = "Webhook $method dari Overlay",
            recordHistory = false
        ) { snap ->
            snap.copy(
                overlayConfig = snap.overlayConfig.copy(
                    enabled = true,
                    controlMode = OverlayControlMode.QUICK_API,
                    quickApiUrl = targetUrl
                )
            )
        }
        val statusCode = if (method == "POST") "201 Created" else "200 OK"
        val logText = "Overlay $method $statusCode → $targetUrl"
        appendOverlayLog(logText)
        _editorState.update { it.copy(statusMessage = logText) }
    }

    fun updateOverlayNoteText(text: String) {
        updateOverlayConfig { it.copy(noteText = text) }
    }

    fun registerPickedMedia(uri: Uri, mediaKindHint: String) {
        val app = getApplication<Application>()
        var fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "media_item"
        var byteSizeLabel = "Siap unggah"
        runCatching {
            app.contentResolver.query(
                uri,
                arrayOf(
                    android.provider.OpenableColumns.DISPLAY_NAME,
                    android.provider.OpenableColumns.SIZE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        fileName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        val bytes = cursor.getLong(sizeIdx)
                        byteSizeLabel = when {
                            bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024f * 1024f))
                            bytes >= 1024 -> "${bytes / 1024} KB"
                            else -> "$bytes B"
                        }
                    }
                }
            }
        }
        val mime = runCatching { app.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val resolvedType = when {
            mime.startsWith("video") || fileName.endsWith(".mp4", true) || fileName.endsWith(".mkv", true) || mediaKindHint.equals("Video", true) -> "Video"
            else -> "Foto"
        }
        val item = UploadedMediaItem(
            id = UUID.randomUUID().toString(),
            fileName = fileName,
            mediaType = resolvedType,
            uriString = uri.toString(),
            byteSizeLabel = byteSizeLabel
        )
        _editorState.update {
            it.copy(
                uploadedMediaItems = listOf(item) + it.uploadedMediaItems.take(14),
                statusMessage = "$resolvedType '$fileName' ($byteSizeLabel) dipilih & siap diunggah."
            )
        }
        appendOverlayLog("Upload $resolvedType: $fileName ($byteSizeLabel)")
    }

    private fun appendOverlayLog(entry: String) {
        _editorState.update {
            it.copy(overlayLogs = (listOf(entry) + it.overlayLogs).take(12))
        }
    }

    fun clearStatusMessage() {
        _editorState.update { it.copy(statusMessage = null) }
    }

    private fun applySnapshotChange(
        tool: StudioTool,
        summary: String,
        recordHistory: Boolean,
        transform: (ApkProjectSnapshot) -> ApkProjectSnapshot
    ) {
        val state = _editorState.value
        val project = state.project ?: return
        val prevSnapshot = project.current
        val nextSnapshot = transform(prevSnapshot)
        if (nextSnapshot == prevSnapshot) return

        val updatedProject = project.copy(current = nextSnapshot)
        val updatedUndo = if (recordHistory) (state.undoStack + prevSnapshot).takeLast(25) else state.undoStack
        val updatedLog = if (recordHistory) {
            state.historySteps + EditHistoryStep(
                id = UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
                tool = tool,
                summary = summary
            )
        } else {
            state.historySteps
        }

        _editorState.update {
            it.copy(
                project = updatedProject,
                undoStack = updatedUndo,
                redoStack = if (recordHistory) emptyList() else it.redoStack,
                historySteps = updatedLog
            )
        }
        persistProject(updatedProject)
    }

    private fun recordManualStep(tool: StudioTool, summary: String) {
        _editorState.update {
            it.copy(
                historySteps = it.historySteps + EditHistoryStep(
                    id = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    tool = tool,
                    summary = summary
                )
            )
        }
    }

    private fun persistProject(project: ApkProject) {
        viewModelScope.launch {
            repository.saveProject(project)
        }
    }
}
