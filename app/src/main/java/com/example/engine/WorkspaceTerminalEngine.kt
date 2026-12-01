package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Real workspace shell & Termux bridge operating on materialized project source files
 * inside the app's sandboxed workspace directory.
 */
object WorkspaceTerminalEngine {

    fun isTermuxInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo("com.termux", PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo("com.termux", 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launchTermuxIntent(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage("com.termux") ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    fun syncWorkspaceFiles(context: Context, project: ApkProject): File {
        val ws = File(context.filesDir, "projects/${project.id}/workspace").apply { mkdirs() }
        val pkgDir = project.current.packageName.replace('.', '/')

        File(ws, "AndroidManifest.xml").writeText(project.decodedManifestXml)
        File(ws, "build.gradle.kts").writeText(VisualToCodeEngine.generateCode(project, CodeLanguage.GRADLE_KTS))

        val kotlinDir = File(ws, "src/main/kotlin/$pkgDir").apply { mkdirs() }
        File(kotlinDir, "MainActivity.kt").writeText(VisualToCodeEngine.generateCode(project, CodeLanguage.KOTLIN_COMPOSE))

        val javaDir = File(ws, "src/main/java/$pkgDir").apply { mkdirs() }
        File(javaDir, "MainActivity.java").writeText(VisualToCodeEngine.generateCode(project, CodeLanguage.JAVA_ANDROID))

        val smaliDir = File(ws, "smali/$pkgDir").apply { mkdirs() }
        File(smaliDir, "MainActivity.smali").writeText(VisualToCodeEngine.generateCode(project, CodeLanguage.SMALI))

        val resValues = File(ws, "res/values").apply { mkdirs() }
        File(resValues, "strings_colors.xml").writeText(VisualToCodeEngine.generateCode(project, CodeLanguage.XML_LAYOUT))

        return ws
    }

    fun executeCommand(
        context: Context,
        project: ApkProject,
        rawCommand: String
    ): Pair<String, Boolean> {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return "" to false

        val ws = syncWorkspaceFiles(context, project)
        val parts = cmd.split(Regex("\\s+"))
        val verb = parts.first().lowercase()

        return when (verb) {
            "help" -> """
                Perintah Studio Canggi:
                  ls [subpath]      - Daftar berkas di ruang kerja proyek
                  pwd               - Lokasi direktori proyek saat ini
                  cat <file>        - Baca isi berkas (AndroidManifest.xml, build.gradle.kts, dll.)
                  find              - Tampilkan seluruh pohon sumber daya proyek
                  grep <kata>       - Cari pola teks di semua kode Kotlin/Java/Smali/XML
                  axml              - Ringkasan manifest & izin aktif
                  signinfo          - Status tanda tangan & sidik jari sertifikat
                  sha256 <file>     - Hitung checksum SHA-256 berkas
                  termux-env        - Tampilkan skrip setup untuk Termux
                  clear             - Bersihkan layar terminal
                Atau jalankan perintah shell Linux/Android standar (/system/bin/sh).
            """.trimIndent() to false

            "pwd" -> ws.absolutePath to false

            "ls" -> {
                val target = if (parts.size > 1) resolveSafeFile(ws, parts[1]) else ws
                if (target == null || !target.exists()) {
                    "ls: '${parts.getOrElse(1) { "" }}' tidak ditemukan" to true
                } else {
                    val list = target.listFiles()?.sortedBy { it.name }?.joinToString("\n") { f ->
                        if (f.isDirectory) "[DIR]  ${f.name}/" else "[FILE] ${f.name} (${f.length()} B)"
                    } ?: "(kosong)"
                    list to false
                }
            }

            "find" -> {
                val tree = ws.walkTopDown()
                    .filter { it != ws }
                    .map { it.relativeTo(ws).path }
                    .sorted()
                    .joinToString("\n")
                tree to false
            }

            "cat" -> {
                val pathArg = parts.getOrNull(1) ?: return "Penggunaan: cat <path_relatif>" to true
                val target = resolveSafeFile(ws, pathArg)
                if (target == null || !target.isFile) {
                    "cat: berkas '$pathArg' tidak ditemukan" to true
                } else {
                    target.readText().take(8000) to false
                }
            }

            "grep" -> {
                val query = parts.drop(1).joinToString(" ")
                if (query.isBlank()) return "Penggunaan: grep <teks_dicari>" to true
                val matches = mutableListOf<String>()
                ws.walkTopDown().filter { it.isFile }.forEach { file ->
                    val rel = file.relativeTo(ws).path
                    file.readLines().forEachIndexed { idx, line ->
                        if (line.contains(query, ignoreCase = true)) {
                            matches.add("$rel:${idx + 1}: ${line.trim()}")
                        }
                    }
                }
                if (matches.isEmpty()) "(tidak ada kecocokan untuk '$query')" to false
                else matches.take(40).joinToString("\n") to false
            }

            "axml" -> {
                val snap = project.current
                val perms = snap.permissions.filter { it.isEnabled }.joinToString("\n  - ") { it.permissionName }
                """
                    App Name     : ${snap.appName}
                    Package      : ${snap.packageName}
                    Version      : ${snap.versionName} (${snap.versionCode})
                    SDK Range    : minSdk=${snap.minSdk} -> targetSdk=${snap.targetSdk}
                    Izin Aktif   :
                      - ${perms.ifBlank { "(tidak ada)" }}
                """.trimIndent() to false
            }

            "signinfo" -> {
                val s = project.current.signingConfig
                """
                    Status       : ${if (s.enabled) "AKTIF" else "NONAKTIF"}
                    Mode         : ${s.mode.label}
                    Algoritma    : ${s.algorithm.label}
                    Key Alias    : ${s.keyAlias}
                    Skema APK    : v1=${s.v1JarSigning}, v2=${s.v2SchemeEnabled}, v3=${s.v3SchemeEnabled}
                    SHA-256      : ${s.sha256Fingerprint.ifBlank { "(belum dibuat — buat di tab Tanda Tangan)" }}
                """.trimIndent() to false
            }

            "sha256" -> {
                val pathArg = parts.getOrNull(1) ?: return "Penggunaan: sha256 <path_relatif>" to true
                val target = resolveSafeFile(ws, pathArg)
                if (target == null || !target.isFile) {
                    "sha256: berkas '$pathArg' tidak ditemukan" to true
                } else {
                    val digest = MessageDigest.getInstance("SHA-256").digest(target.readBytes())
                    val hex = digest.joinToString("") { "%02x".format(it) }
                    "$hex  $pathArg" to false
                }
            }

            "termux-env" -> {
                """
                    # Salin dan jalankan di Termux untuk toolkit lanjutan:
                    pkg update && pkg install openjdk-17 apksigner aapt2 apktool git
                    # Setelah ekspor proyek ZIP dari Canggi ke Downloads:
                    cd ~/storage/downloads && unzip -o ${project.current.packageName}_bundle.zip -d canggi_ws
                """.trimIndent() to false
            }

            else -> runSystemShell(ws, cmd)
        }
    }

    private fun resolveSafeFile(workspace: File, relativePath: String): File? {
        val candidate = File(workspace, relativePath).canonicalFile
        val root = workspace.canonicalFile
        return if (candidate.path.startsWith(root.path)) candidate else null
    }

    private fun runSystemShell(workingDir: File, command: String): Pair<String, Boolean> {
        return try {
            val process = ProcessBuilder("/system/bin/sh", "-c", command)
                .directory(workingDir)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(4, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "Waktu eksekusi habis (timeout 4s)." to true
            }
            val out = process.inputStream.bufferedReader().readText().trim()
            val code = process.exitValue()
            (if (out.isEmpty()) "(keluar kode $code)" else out.take(6000)) to (code != 0)
        } catch (e: Exception) {
            "Shell error: ${e.localizedMessage ?: "Perintah tidak dapat dijalankan"}" to true
        }
    }
}
