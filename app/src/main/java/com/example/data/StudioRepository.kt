package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.engine.ApkBuilderEngine
import com.example.engine.ApkInspectorEngine
import com.example.engine.ApkProject
import com.example.engine.ApkSigningEngine
import com.example.engine.ExportResult
import com.example.engine.IconRenderer
import com.example.engine.ProjectSourceType
import com.example.engine.SigningConfig
import com.example.engine.WorkspaceTerminalEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class StudioRepository(private val context: Context) {

    private val dao = StudioDatabase.getInstance(context).projectDao()

    fun observeProjects(): Flow<List<ApkProject>> {
        return dao.observeAll().map { entities ->
            entities.mapNotNull { entity ->
                runCatching { ProjectSerializer.fromJson(entity.payloadJson) }.getOrNull()
            }
        }
    }

    suspend fun ensureStarterBlueprints() = withContext(Dispatchers.IO) {
        if (dao.count() == 0) {
            val pos = ApkInspectorEngine.createBlueprintProject(
                title = "Kasir Kilat POS",
                packageName = "com.canggi.kasirkilat",
                sourceType = ProjectSourceType.BLUEPRINT_COMMERCE
            )
            val media = ApkInspectorEngine.createBlueprintProject(
                title = "Lensa Galeri",
                packageName = "com.canggi.lensagaleri",
                sourceType = ProjectSourceType.BLUEPRINT_MEDIA
            )
            saveProject(pos)
            saveProject(media)
        }
    }

    suspend fun getProject(id: String): ApkProject? = withContext(Dispatchers.IO) {
        dao.getById(id)?.let { runCatching { ProjectSerializer.fromJson(it.payloadJson) }.getOrNull() }
    }

    suspend fun saveProject(project: ApkProject) = withContext(Dispatchers.IO) {
        val updated = project.copy(updatedAt = System.currentTimeMillis())
        dao.upsert(
            ProjectEntity(
                id = updated.id,
                appName = updated.current.appName,
                packageName = updated.current.packageName,
                updatedAt = updated.updatedAt,
                payloadJson = ProjectSerializer.toJson(updated)
            )
        )
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
        File(context.filesDir, "projects/$id").deleteRecursively()
    }

    suspend fun importApkOrZip(uri: Uri): ApkProject = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri)
        val project = ApkInspectorEngine.inspectFromUri(context, uri, displayName)
        saveProject(project)
        project
    }

    suspend fun createNewBlueprint(
        title: String,
        packageName: String,
        type: ProjectSourceType
    ): ApkProject = withContext(Dispatchers.IO) {
        val project = ApkInspectorEngine.createBlueprintProject(title, packageName, type)
        saveProject(project)
        project
    }

    suspend fun importCustomIcon(projectId: String, imageUri: Uri): String? = withContext(Dispatchers.IO) {
        val destFile = File(context.filesDir, "projects/$projectId/custom_icon_${System.currentTimeMillis()}.png")
        IconRenderer.decodeUriToInternalFile(context, imageUri, destFile)
    }

    suspend fun generateSigningKey(projectId: String, config: SigningConfig): SigningConfig = withContext(Dispatchers.IO) {
        ApkSigningEngine.generateStudioKeyPair(context, projectId, config)
    }

    suspend fun importKeystore(
        projectId: String,
        uri: Uri,
        storePassword: String,
        aliasHint: String,
        keyPassword: String,
        current: SigningConfig
    ): SigningConfig = withContext(Dispatchers.IO) {
        ApkSigningEngine.importKeystoreFromUri(context, projectId, uri, storePassword, aliasHint, keyPassword, current)
    }

    suspend fun runTerminalCommand(project: ApkProject, command: String): Pair<String, Boolean> = withContext(Dispatchers.IO) {
        WorkspaceTerminalEngine.executeCommand(context, project, command)
    }

    fun isTermuxInstalled(): Boolean = WorkspaceTerminalEngine.isTermuxInstalled(context)

    fun launchTermux(): Boolean = WorkspaceTerminalEngine.launchTermuxIntent(context)

    suspend fun exportProject(
        project: ApkProject,
        destUri: Uri,
        fileName: String,
        asSourceBundle: Boolean
    ): ExportResult = withContext(Dispatchers.IO) {
        ApkBuilderEngine.exportPackage(context, project, destUri, fileName, asSourceBundle)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment
    }
}
