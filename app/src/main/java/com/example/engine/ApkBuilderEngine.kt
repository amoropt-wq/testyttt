package com.example.engine

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Packages modified APK resources, rendered icons, color palettes, translated strings,
 * and manifest patches into a real downloadable .apk or .zip project bundle via SAF.
 */
object ApkBuilderEngine {

    fun exportPackage(
        context: Context,
        project: ApkProject,
        destUri: Uri,
        fileName: String,
        asSourceBundle: Boolean
    ): ExportResult {
        val snap = project.current
        val iconDensitySizes = listOf(
            "mdpi" to 48,
            "hdpi" to 72,
            "xhdpi" to 96,
            "xxhdpi" to 144,
            "xxxhdpi" to 192
        )

        val colorsXmlBytes = buildColorsXml(snap).toByteArray(StandardCharsets.UTF_8)
        val defaultStringsXmlBytes = buildStringsXml(snap, useTranslated = false).toByteArray(StandardCharsets.UTF_8)
        val localizedStringsXmlBytes = buildStringsXml(snap, useTranslated = true).toByteArray(StandardCharsets.UTF_8)
        val manifestXmlBytes = buildUpdatedManifestXml(snap).toByteArray(StandardCharsets.UTF_8)
        val patchReportBytes = buildPatchReportJson(project).toByteArray(StandardCharsets.UTF_8)

        val overrides = LinkedHashMap<String, ByteArray>()
        iconDensitySizes.forEach { (density, px) ->
            val bmp = IconRenderer.renderProjectIconBitmap(snap, project.originalIconPath, sizePx = px)
            overrides["res/mipmap-$density/ic_launcher.png"] = IconRenderer.toPngBytes(bmp)
            bmp.recycle()
        }
        overrides["res/values/colors.xml"] = colorsXmlBytes
        overrides["res/values/strings.xml"] = defaultStringsXmlBytes
        overrides["res/values-${snap.targetLocale}/strings.xml"] = localizedStringsXmlBytes
        overrides["assets/canggi_patch_report.json"] = patchReportBytes
        if (snap.overlayConfig.enabled) {
            overrides["assets/canggi_overlay_config.json"] = buildOverlayConfigJson(snap.overlayConfig).toByteArray(StandardCharsets.UTF_8)
        }
        if (asSourceBundle || project.sourceUri == null) {
            val pkgPath = snap.packageName.replace('.', '/')
            overrides["AndroidManifest.xml"] = manifestXmlBytes
            overrides["build.gradle.kts"] = VisualToCodeEngine.generateCode(project, CodeLanguage.GRADLE_KTS).toByteArray(StandardCharsets.UTF_8)
            if (snap.protectionConfig.activeLayerCount > 0) {
                val shielded = CodeProtectionEngine.buildProtectedBundle(project)
                overrides["src/main/kotlin/$pkgPath/MainActivity.kt"] = shielded.obfuscatedKotlin.toByteArray(StandardCharsets.UTF_8)
                overrides["src/main/java/$pkgPath/MainActivity.java"] = shielded.obfuscatedJava.toByteArray(StandardCharsets.UTF_8)
                overrides["smali/$pkgPath/MainActivity.smali"] = shielded.obfuscatedSmali.toByteArray(StandardCharsets.UTF_8)
                overrides["proguard-rules.pro"] = shielded.proguardRules.toByteArray(StandardCharsets.UTF_8)
                overrides["assets/canggi_shield_manifest.json"] = shielded.shieldManifestJson.toByteArray(StandardCharsets.UTF_8)
            } else {
                overrides["src/main/kotlin/$pkgPath/MainActivity.kt"] = VisualToCodeEngine.generateCode(project, CodeLanguage.KOTLIN_COMPOSE).toByteArray(StandardCharsets.UTF_8)
                overrides["src/main/java/$pkgPath/MainActivity.java"] = VisualToCodeEngine.generateCode(project, CodeLanguage.JAVA_ANDROID).toByteArray(StandardCharsets.UTF_8)
                overrides["smali/$pkgPath/MainActivity.smali"] = VisualToCodeEngine.generateCode(project, CodeLanguage.SMALI).toByteArray(StandardCharsets.UTF_8)
            }
        } else {
            overrides["assets/canggi_manifest_patch.xml"] = manifestXmlBytes
            if (snap.protectionConfig.activeLayerCount > 0) {
                val shielded = CodeProtectionEngine.buildProtectedBundle(project)
                overrides["assets/canggi_shield_manifest.json"] = shielded.shieldManifestJson.toByteArray(StandardCharsets.UTF_8)
            }
        }
        if (!snap.protectionConfig.isCodeLocked) {
            snap.modifiedFileOverrides.forEach { (path, content) ->
                overrides[path] = content.toByteArray(StandardCharsets.UTF_8)
            }
        }

        val digest = MessageDigest.getInstance("SHA-256")
        var totalWrittenEntries = 0
        val signedEntryMap = LinkedHashMap<String, ByteArray>()

        val archiveBytes = ByteArrayOutputStream()
        ZipOutputStream(archiveBytes).use { zos ->
            val writtenPaths = HashSet<String>()

            // Stream original APK entries if sourceUri is available and exporting APK
            if (!asSourceBundle && project.sourceUri != null) {
                val srcUri = Uri.parse(project.sourceUri)
                context.contentResolver.openInputStream(srcUri)?.use { srcStream ->
                    ZipInputStream(srcStream).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val name = entry.name
                            if (!entry.isDirectory && !name.startsWith("META-INF/")) {
                                val replacement = overrides[name]
                                if (replacement != null) {
                                    writeZipEntry(zos, name, replacement, stored = false)
                                    signedEntryMap[name] = replacement
                                    writtenPaths.add(name)
                                } else {
                                    val origData = zis.readBytes()
                                    val shouldStore = name == "resources.arsc" || name.endsWith(".so")
                                    writeZipEntry(zos, name, origData, stored = shouldStore)
                                    signedEntryMap[name] = origData
                                    writtenPaths.add(name)
                                }
                                totalWrittenEntries++
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
            }

            // Write remaining new/overridden studio layers
            overrides.forEach { (path, data) ->
                if (path !in writtenPaths) {
                    writeZipEntry(zos, path, data, stored = false)
                    signedEntryMap[path] = data
                    writtenPaths.add(path)
                    totalWrittenEntries++
                }
            }

            // Write cryptographic META-INF signature entries when signing is active
            if (!asSourceBundle && snap.signingConfig.enabled) {
                val sigArtifacts = ApkSigningEngine.buildJarSignatureArtifacts(signedEntryMap, snap.signingConfig)
                sigArtifacts.forEach { (sigPath, sigData) ->
                    writeZipEntry(zos, sigPath, sigData, stored = false)
                    totalWrittenEntries++
                }
            }
        }

        val finalBytes = archiveBytes.toByteArray()
        val totalByteCount = finalBytes.size.toLong()
        digest.update(finalBytes)
        val shaShort = digest.digest().take(8).joinToString("") { "%02x".format(it) }

        context.contentResolver.openOutputStream(destUri)?.use { out ->
            out.write(finalBytes)
            out.flush()
        } ?: error("Gagal membuka aliran keluaran untuk menyimpan berkas.")

        val modCount = snap.modifiedFileOverrides.size +
            snap.codeOverrides.size +
            snap.strings.count { it.isModified } +
            (if (snap.appName != project.originalAppName) 1 else 0) +
            (if (snap.customIconPath != null || snap.iconBadge != IconOverlayBadge.NONE) 1 else 0) +
            1

        val signNote = if (!asSourceBundle && snap.signingConfig.enabled) {
            "Ditandatangani dengan ${snap.signingConfig.algorithm.label} (${snap.signingConfig.keyAlias})."
        } else if (!asSourceBundle) {
            "Diekspor tanpa tanda tangan (unsigned)."
        } else {
            "Berisi sumber Kotlin, Java, Smali, XML, dan Gradle."
        }

        return ExportResult(
            fileName = fileName,
            byteSize = totalByteCount,
            totalEntries = totalWrittenEntries,
            modifiedCount = modCount,
            sha256Short = shaShort,
            summaryMessage = if (asSourceBundle) {
                "Bundel proyek Canggi ($totalWrittenEntries berkas) berhasil diekspor. $signNote"
            } else {
                "Paket APK ($totalWrittenEntries entri) berhasil diekspor. $signNote"
            }
        )
    }

    private fun writeZipEntry(zos: ZipOutputStream, name: String, data: ByteArray, stored: Boolean) {
        val entry = ZipEntry(name)
        if (stored) {
            val crc = CRC32().apply { update(data) }
            entry.method = ZipEntry.STORED
            entry.size = data.size.toLong()
            entry.compressedSize = data.size.toLong()
            entry.crc = crc.value
        } else {
            entry.method = ZipEntry.DEFLATED
        }
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
    }

    private fun buildColorsXml(snap: ApkProjectSnapshot): String = buildString {
        appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
        appendLine("<resources>")
        appendLine("    <color name=\"canggi_primary\">#${snap.primaryColor.toUInt().toString(16).uppercase()}</color>")
        appendLine("    <color name=\"canggi_secondary\">#${snap.secondaryColor.toUInt().toString(16).uppercase()}</color>")
        appendLine("    <color name=\"canggi_accent\">#${snap.accentColor.toUInt().toString(16).uppercase()}</color>")
        appendLine("    <color name=\"canggi_surface\">#${snap.surfaceColor.toUInt().toString(16).uppercase()}</color>")
        appendLine("</resources>")
    }

    private fun buildStringsXml(snap: ApkProjectSnapshot, useTranslated: Boolean): String = buildString {
        appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
        appendLine("<resources>")
        snap.strings.forEach { s ->
            val value = if (useTranslated) s.translatedValue else s.originalValue
            val escaped = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            appendLine("    <string name=\"${s.key}\">$escaped</string>")
        }
        appendLine("</resources>")
    }

    private fun buildUpdatedManifestXml(snap: ApkProjectSnapshot): String = buildString {
        appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
        appendLine("<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"")
        appendLine("    package=\"${snap.packageName}\"")
        appendLine("    android:versionCode=\"${snap.versionCode}\"")
        appendLine("    android:versionName=\"${snap.versionName}\">")
        appendLine("    <uses-sdk android:minSdkVersion=\"${snap.minSdk}\" android:targetSdkVersion=\"${snap.targetSdk}\" />")
        snap.permissions.filter { it.isEnabled }.forEach { perm ->
            appendLine("    <uses-permission android:name=\"${perm.permissionName}\" />")
        }
        appendLine("    <application")
        appendLine("        android:label=\"${snap.appName}\"")
        appendLine("        android:icon=\"@mipmap/ic_launcher\">")
        appendLine("        <activity android:name=\".MainActivity\" android:exported=\"true\" />")
        appendLine("    </application>")
        appendLine("</manifest>")
    }

    private fun buildPatchReportJson(project: ApkProject): String {
        val snap = project.current
        return """
            {
              "studio": "Canggi APK Studio",
              "projectId": "${project.id}",
              "sourceType": "${project.sourceType.name}",
              "originalPackage": "${project.originalPackageName}",
              "patchedPackage": "${snap.packageName}",
              "appName": "${snap.appName}",
              "versionName": "${snap.versionName}",
              "versionCode": ${snap.versionCode},
              "targetLocale": "${snap.targetLocale}",
              "translatedStringsCount": ${snap.strings.count { it.isModified }},
              "cornerRadiusDp": ${snap.cornerRadiusDp},
              "iconMaskShape": "${snap.iconMaskShape.name}"
            }
        """.trimIndent()
    }

    private fun buildOverlayConfigJson(ov: OverlayConfig): String = """
        {
          "targetAppOverlay": true,
          "enabled": ${ov.enabled},
          "controlMode": "${ov.controlMode.name}",
          "widthDp": ${ov.widthDp},
          "heightDp": ${ov.heightDp},
          "opacity": ${ov.opacity},
          "cornerRadiusDp": ${ov.cornerRadiusDp},
          "macroIntervalSec": ${ov.macroIntervalSec},
          "quickApiUrl": "${ov.quickApiUrl.replace("\"", "\\\"")}",
          "noteText": "${ov.noteText.replace("\"", "\\\"")}"
        }
    """.trimIndent()
}
