package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.StudioViewModel
import com.example.ui.screens.EditorWorkspaceScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.theme.CanggiTheme

object CanggiRoutes {
    const val HUB = "hub"
    const val EDITOR = "editor/{projectId}"

    fun editor(projectId: String): String = "editor/$projectId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val hubState by viewModel.hubState.collectAsStateWithLifecycle()
            val editorState by viewModel.editorState.collectAsStateWithLifecycle()
            val navController = rememberNavController()

            CanggiTheme(darkTheme = hubState.isDarkTheme) {
                NavHost(
                    navController = navController,
                    startDestination = CanggiRoutes.HUB
                ) {
                    composable(CanggiRoutes.HUB) {
                        StudioHubScreen(
                            state = hubState,
                            onToggleTheme = viewModel::toggleDarkTheme,
                            onImportApkUri = { uri ->
                                viewModel.importApkFromUri(uri) { projectId ->
                                    navController.navigate(CanggiRoutes.editor(projectId))
                                }
                            },
                            onCreateBlueprint = { title, pkg, type ->
                                viewModel.createNewBlueprint(title, pkg, type) { projectId ->
                                    navController.navigate(CanggiRoutes.editor(projectId))
                                }
                            },
                            onOpenProject = { projectId ->
                                navController.navigate(CanggiRoutes.editor(projectId))
                            },
                            onDeleteProject = viewModel::deleteProject,
                            onDismissError = viewModel::clearHubError
                        )
                    }

                    composable(
                        route = CanggiRoutes.EDITOR,
                        arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val projectId = backStackEntry.arguments?.getString("projectId") ?: return@composable
                        LaunchedEffect(projectId) {
                            viewModel.openProjectInEditor(projectId)
                        }
                        EditorWorkspaceScreen(
                            state = editorState,
                            onBack = { navController.popBackStack() },
                            onSelectTool = viewModel::selectTool,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onToggleSplitView = viewModel::toggleSplitView,
                            onSplitRatioChange = viewModel::updateSplitRatio,
                            onSelectLayerCategory = viewModel::selectLayerCategory,
                            onLayerSearchChange = viewModel::updateLayerSearch,
                            onToggleLayerVisibility = viewModel::toggleLayerVisibility,
                            onInspectLayer = viewModel::openLayerInspector,
                            onSaveLayerText = viewModel::updateLayerTextContent,
                            onOpenLayerInCodeEditor = viewModel::openLayerInCodeEditor,
                            onSelectCodeLanguage = viewModel::selectCodeLanguage,
                            onCodeEditorChange = viewModel::updateCodeEditorText,
                            onSelectOpenedCodeFile = viewModel::selectOpenedCodeFile,
                            onCloseOpenedCodeFile = viewModel::closeOpenedCodeFile,
                            onEnableEditOpenedFile = viewModel::enableEditOnActiveOpenedFile,
                            onSaveCodeFile = viewModel::saveActiveCodeFile,
                            onSyncCodeToVisual = viewModel::syncCodeToVisual,
                            onRegenerateCodeFromVisual = viewModel::regenerateCodeFromVisual,
                            onSetCanvasPreviewMode = viewModel::setCanvasPreviewMode,
                            onToggleLiveCodeSync = viewModel::toggleLiveCodeSync,
                            onInsertButtonWithAction = viewModel::insertButtonWithAction,
                            onInsertInputWithRole = viewModel::insertInputWithRoleAndAction,
                            onInsertStringRule = viewModel::insertStringRuleSnippet,
                            onInsertColorRule = viewModel::insertColorRuleSnippet,
                            onInsertReturnRule = viewModel::insertReturnRuleSnippet,
                            onUpdateParsedNode = viewModel::updateParsedNodeInCode,
                            onDeleteParsedNode = viewModel::deleteParsedNodeFromCode,
                            onExplainCode = viewModel::explainCurrentCode,
                            onDismissCodeExplanation = viewModel::dismissCodeExplanation,
                            onToggleOverlay = viewModel::toggleOverlayEnabled,
                            onUpdateOverlayConfig = viewModel::updateOverlayConfig,
                            onTriggerOverlayPlayStop = { viewModel.triggerOverlayPlayStop(false) },
                            onTriggerOverlayRemoteKey = viewModel::triggerOverlayRemoteKey,
                            onToggleOverlayMacro = { viewModel.toggleOverlayMacroRunning(null) },
                            onSetOverlayMacroInterval = viewModel::setOverlayMacroInterval,
                            onTriggerOverlayQuickApi = viewModel::triggerOverlayQuickApi,
                            onUpdateOverlayNote = viewModel::updateOverlayNoteText,
                            onMediaPicked = viewModel::registerPickedMedia,
                            onUpdateProtection = viewModel::updateProtectionConfig,
                            onApplyProtectionPreset = viewModel::applyProtectionPreset,
                            onLockVault = viewModel::lockCodeVault,
                            onUnlockVault = viewModel::unlockCodeVault,
                            onRunTerminalCommand = viewModel::runTerminalCommand,
                            onClearTerminal = viewModel::clearTerminal,
                            onLaunchTermux = viewModel::launchTermuxApp,
                            onUpdateIdentity = viewModel::updateIdentity,
                            onTogglePermission = viewModel::togglePermission,
                            onApplyPreset = viewModel::applyColorPreset,
                            onUpdateGrading = viewModel::updateColorGrading,
                            onPickCustomIcon = viewModel::importCustomIconFromUri,
                            onResetIcon = viewModel::resetCustomIcon,
                            onUpdateIconStyle = viewModel::updateIconStyling,
                            onSelectLocale = viewModel::selectTargetLocale,
                            onAutoTranslateAll = viewModel::autoTranslateAllStrings,
                            onTogglePreviewTranslated = viewModel::togglePreviewTranslated,
                            onStringSearchChange = viewModel::updateStringSearch,
                            onUpdateString = viewModel::translateSingleString,
                            onUpdateSigningConfig = viewModel::updateSigningConfig,
                            onGenerateNewSigningKey = viewModel::generateNewSigningKey,
                            onImportKeystore = viewModel::importKeystoreUri,
                            onExportToUri = viewModel::exportCurrentProject,
                            onClearStatus = viewModel::clearStatusMessage
                        )
                    }
                }
            }
        }
    }
}
