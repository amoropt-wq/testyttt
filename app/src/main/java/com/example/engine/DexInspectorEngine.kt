package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * Parses Dalvik Executable (DEX) headers (magic "dex\n035".."040") and extracts
 * string/class metadata for Smali & APK inspection without executing external code.
 */
object DexInspectorEngine {

    fun parseDexHeader(dexPath: String, bytes: ByteArray): DexSummary? {
        if (bytes.size < 112) return null
        val magic = String(bytes, 0, 8, StandardCharsets.US_ASCII)
        if (!magic.startsWith("dex\n")) return null

        val version = magic.substring(4, 7)
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val fileSize = buf.getInt(32)
        val stringIdsSize = buf.getInt(56)
        val stringIdsOff = buf.getInt(60)
        val typeIdsSize = buf.getInt(64)
        val methodIdsSize = buf.getInt(88)
        val classDefsSize = buf.getInt(96)

        val sampleClasses = extractClassDescriptors(bytes, stringIdsOff, minOf(stringIdsSize, 8000))
        return DexSummary(
            dexPath = dexPath,
            version = version,
            fileSizeBytes = fileSize,
            stringCount = maxOf(0, stringIdsSize),
            typeCount = maxOf(0, typeIdsSize),
            methodCount = maxOf(0, methodIdsSize),
            classCount = maxOf(0, classDefsSize),
            sampleClasses = sampleClasses
        )
    }

    private fun extractClassDescriptors(bytes: ByteArray, stringIdsOff: Int, limit: Int): List<String> {
        if (stringIdsOff <= 0 || stringIdsOff >= bytes.size) return emptyList()
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val classes = mutableListOf<String>()
        for (i in 0 until limit) {
            val idOffsetPos = stringIdsOff + i * 4
            if (idOffsetPos + 4 > bytes.size) break
            val dataOff = buf.getInt(idOffsetPos)
            if (dataOff <= 0 || dataOff >= bytes.size) continue
            // Skip ULEB128 utf16_size
            var p = dataOff
            while (p < bytes.size && (bytes[p].toInt() and 0x80) != 0) p++
            p++
            if (p >= bytes.size) continue
            var end = p
            while (end < bytes.size && bytes[end] != 0.toByte() && (end - p) < 160) end++
            val str = String(bytes, p, end - p, StandardCharsets.UTF_8)
            if (str.startsWith("L") && str.endsWith(";") && !str.startsWith("Landroid/os/") && !str.startsWith("Ljava/lang/")) {
                classes.add(str)
                if (classes.size >= 32) break
            }
        }
        return classes
    }

    fun buildEditableDexSmali(
        dexPath: String,
        existingContent: String?,
        project: ApkProject
    ): String {
        val snap = project.current
        val override = snap.modifiedFileOverrides[dexPath]
        if (!override.isNullOrBlank()) return override
        if (!existingContent.isNullOrBlank() && existingContent.contains(".class ")) {
            return existingContent
        }

        val smaliPkg = "L" + snap.packageName.replace('.', '/')
        val primaryHex = "0x" + snap.primaryColor.toUInt().toString(16).uppercase().padStart(8, '0')
        val secondaryHex = "0x" + snap.secondaryColor.toUInt().toString(16).uppercase().padStart(8, '0')
        val welcome = snap.strings.firstOrNull { it.key == "welcome_title" }?.translatedValue ?: "Selamat Datang"
        val actionBtn = snap.strings.firstOrNull { it.key.startsWith("btn_") }?.translatedValue ?: "Simpan"

        val detectedSection = existingContent
            ?.lines()
            ?.filter { it.isNotBlank() }
            ?.joinToString("\n") { line ->
                if (line.startsWith("//") || line.startsWith("#")) "# ${line.removePrefix("//").trim()}"
                else "# Class DEX: $line"
            }
            ?: "# Dalvik Bytecode Layer ($dexPath)"

        return buildString {
            appendLine(".class public $smaliPkg/MainActivity;")
            appendLine(".super Landroidx/appcompat/app/AppCompatActivity;")
            appendLine(".source \"$dexPath\"")
            appendLine()
            appendLine("# --- Informasi DEX ($dexPath) ---")
            appendLine(detectedSection)
            appendLine()
            appendLine(".field public static final APP_NAME:Ljava/lang/String; = \"${snap.appName}\"")
            appendLine(".field public static final PRIMARY_COLOR:I = $primaryHex")
            appendLine(".field public static final SECONDARY_COLOR:I = $secondaryHex")
            appendLine()
            appendLine(".method protected onCreate(Landroid/os/Bundle;)V")
            appendLine("    .locals 4")
            appendLine("    .param p1, \"savedInstanceState\"    # Landroid/os/Bundle;")
            appendLine()
            appendLine("    invoke-super {p0, p1}, Landroidx/appcompat/app/AppCompatActivity;->onCreate(Landroid/os/Bundle;)V")
            appendLine("    const-string v0, \"${snap.appName}\"")
            appendLine("    const-string v1, \"$welcome\"")
            appendLine("    const-string v2, \"$actionBtn -> redirect:DetailScreen\"")
            appendLine("    const/high16 v3, $primaryHex")
            appendLine("    return-void")
            appendLine(".end method")
        }.trimEnd()
    }
}
