package com.example.engine

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * Inspects real .apk and .zip files via ContentResolver + ZipInputStream + PackageManager,
 * extracting manifest, permissions, binary/text resources, icon bitmaps, and arsc strings.
 * Also synthesizes rich editable App Blueprints when creating a new project from scratch.
 */
object ApkInspectorEngine {

    fun inspectFromUri(context: Context, uri: Uri, displayName: String?): ApkProject {
        val projectId = UUID.randomUUID().toString()
        val projectDir = File(context.filesDir, "projects/$projectId").apply { mkdirs() }

        // Copy to temporary cache file so PackageManager.getPackageArchiveInfo can read it cleanly
        val tempApkFile = File(projectDir, "source_inspect.apk")
        var totalFileBytes = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempApkFile).use { out ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    out.write(buf, 0, read)
                    totalFileBytes += read
                }
            }
        }

        var manifestBytes: ByteArray? = null
        var bestIconBytes: ByteArray? = null
        var bestIconScore = -1
        var arscStrings: List<String> = emptyList()
        val layers = mutableListOf<ApkLayerEntry>()
        val extractedXmlStrings = mutableListOf<ApkStringEntry>()

        tempApkFile.inputStream().use { fis ->
            ZipInputStream(fis).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        val isLargeBinaryFormat = name.endsWith(".dex") || name == "resources.arsc"
                        val isTextOrCode = name.endsWith(".xml") ||
                            name.endsWith(".json") ||
                            name.endsWith(".txt") ||
                            name.endsWith(".properties") ||
                            name.endsWith(".kt") ||
                            name.endsWith(".java") ||
                            name.endsWith(".smali") ||
                            name.endsWith(".gradle") ||
                            name.endsWith(".kts") ||
                            name.endsWith(".pro") ||
                            name.endsWith(".mf", ignoreCase = true) ||
                            name.endsWith(".sf", ignoreCase = true) ||
                            name.endsWith(".html") ||
                            name.endsWith(".js") ||
                            name.endsWith(".css") ||
                            name.endsWith(".cfg")
                        val isImageFile = name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".webp")
                        val isNativeOrSig = name.endsWith(".so") || name.startsWith("META-INF/")

                        val maxRead = when {
                            isLargeBinaryFormat -> 4 * 1024 * 1024
                            isTextOrCode || isImageFile -> 512 * 1024
                            isNativeOrSig -> 64 * 1024
                            else -> 32 * 1024
                        }
                        val rawBytes = readEntryBytesLimited(zis, maxBytes = maxRead)

                        if (name == "AndroidManifest.xml") {
                            manifestBytes = rawBytes
                        }
                        if (name == "resources.arsc") {
                            arscStrings = extractReadableStringsFromArsc(rawBytes)
                        }
                        if (name.endsWith("strings.xml")) {
                            val text = rawBytes.toString(StandardCharsets.UTF_8)
                            extractedXmlStrings.addAll(parseXmlStrings(text))
                        }
                        if (name.contains("ic_launcher") && (name.endsWith(".png") || name.endsWith(".webp"))) {
                            val score = when {
                                name.contains("xxxhdpi") -> 5
                                name.contains("xxhdpi") -> 4
                                name.contains("xhdpi") -> 3
                                name.contains("hdpi") -> 2
                                else -> 1
                            }
                            if (score > bestIconScore) {
                                bestIconScore = score
                                bestIconBytes = rawBytes
                            }
                        }

                        val previewText = buildEntryPreviewText(
                            name = name,
                            rawBytes = rawBytes,
                            uncompressedSize = maxOf(0L, entry.size),
                            arscStrings = arscStrings
                        )

                        layers.add(
                            ApkLayerEntry(
                                path = name,
                                category = categorizeEntry(name),
                                compressedSize = maxOf(0L, entry.compressedSize),
                                uncompressedSize = maxOf(0L, entry.size),
                                isModified = false,
                                isVisible = true,
                                previewContent = previewText,
                                isImage = isImageFile
                            )
                        )
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        // Parse AXML manifest
        val parsedManifest = manifestBytes?.let { AxmlBinaryParser.parse(it) }

        // Supplement via PackageManager.getPackageArchiveInfo (no special permission required!)
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_META_DATA
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(tempApkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(tempApkFile.absolutePath, flags)
        }

        var pmLabel: String? = null
        var savedIconPath: String? = null

        if (pkgInfo != null) {
            pkgInfo.applicationInfo?.let { appInfo ->
                appInfo.sourceDir = tempApkFile.absolutePath
                appInfo.publicSourceDir = tempApkFile.absolutePath
                pmLabel = runCatching { appInfo.loadLabel(pm).toString() }.getOrNull()
                val drawable = runCatching { appInfo.loadIcon(pm) }.getOrNull()
                if (drawable != null) {
                    val bmp = drawableToBitmap(drawable)
                    savedIconPath = IconRenderer.saveBitmapToFile(bmp, File(projectDir, "original_icon.png"))
                }
            }
        }

        if (savedIconPath == null && bestIconBytes != null) {
            val decoded = BitmapFactory.decodeByteArray(bestIconBytes, 0, bestIconBytes.size)
            if (decoded != null) {
                savedIconPath = IconRenderer.saveBitmapToFile(decoded, File(projectDir, "original_icon.png"))
            }
        }

        // Clean up temp inspection copy if we have URI; keep project lightweight
        tempApkFile.delete()

        val cleanBaseName = displayName?.substringBeforeLast('.')?.ifBlank { null } ?: "Aplikasi Impor"
        val resolvedAppName = pmLabel?.takeIf { it.isNotBlank() }
            ?: parsedManifest?.appLabel?.takeIf { it.isNotBlank() }
            ?: cleanBaseName
        val resolvedPackage = pkgInfo?.packageName?.takeIf { it.isNotBlank() }
            ?: parsedManifest?.packageName?.takeIf { it.isNotBlank() }
            ?: "com.imported.${cleanBaseName.lowercase().replace(Regex("[^a-z0-9]"), "")}"
        val resolvedVersionName = pkgInfo?.versionName ?: parsedManifest?.versionName ?: "1.0.0"
        val resolvedVersionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode.toInt()
            else @Suppress("DEPRECATION") pkgInfo.versionCode
        } else {
            parsedManifest?.versionCode ?: 1
        }
        val resolvedMinSdk = pkgInfo?.applicationInfo?.minSdkVersion ?: parsedManifest?.minSdk ?: 24
        val resolvedTargetSdk = pkgInfo?.applicationInfo?.targetSdkVersion ?: parsedManifest?.targetSdk ?: 35

        val manifestPermissions = (pkgInfo?.requestedPermissions?.toList().orEmpty() +
            parsedManifest?.permissions.orEmpty()).distinct()
        val permissionsList = buildPermissionMatrix(manifestPermissions)

        val decodedXml = parsedManifest?.xmlText?.takeIf { it.isNotBlank() }
            ?: buildFallbackManifestXml(resolvedPackage, resolvedAppName, resolvedVersionName, resolvedVersionCode, resolvedMinSdk, resolvedTargetSdk, manifestPermissions)

        val updatedLayers = layers.map { layer ->
            if (layer.path == "AndroidManifest.xml") {
                layer.copy(previewContent = decodedXml)
            } else {
                layer
            }
        }

        val combinedStrings = buildList {
            add(ApkStringEntry("app_name", resolvedAppName, resolvedAppName, "Identitas"))
            if (extractedXmlStrings.isNotEmpty()) {
                addAll(extractedXmlStrings.filter { it.key != "app_name" }.take(30))
            } else if (arscStrings.isNotEmpty()) {
                arscStrings.take(24).forEachIndexed { idx, value ->
                    add(ApkStringEntry("res_str_${idx + 1}", value, value, "Resource ARSC"))
                }
            } else {
                addAll(defaultBlueprintStrings(ProjectSourceType.IMPORTED_APK, resolvedAppName).drop(1))
            }
        }

        val snapshot = ApkProjectSnapshot(
            appName = resolvedAppName,
            packageName = resolvedPackage,
            versionName = resolvedVersionName,
            versionCode = resolvedVersionCode,
            minSdk = resolvedMinSdk,
            targetSdk = resolvedTargetSdk,
            primaryColor = 0xFF22D3EE,
            secondaryColor = 0xFFFB923C,
            accentColor = 0xFF818CF8,
            surfaceColor = 0xFF111824,
            hueShift = 0f,
            saturation = 1f,
            cornerRadiusDp = 16f,
            iconMaskShape = IconMaskShape.SQUIRCLE,
            iconScale = 1f,
            iconPaddingDp = 8f,
            iconBgColor = 0xFF0F172A,
            iconBadge = IconOverlayBadge.NONE,
            customIconPath = null,
            targetLocale = "en",
            strings = combinedStrings,
            permissions = permissionsList,
            modifiedFileOverrides = emptyMap()
        )

        return ApkProject(
            id = projectId,
            sourceType = ProjectSourceType.IMPORTED_APK,
            sourceUri = uri.toString(),
            totalSizeBytes = totalFileBytes,
            originalAppName = resolvedAppName,
            originalPackageName = resolvedPackage,
            originalVersionName = resolvedVersionName,
            originalVersionCode = resolvedVersionCode,
            originalMinSdk = resolvedMinSdk,
            originalTargetSdk = resolvedTargetSdk,
            originalPrimaryColor = 0xFF22D3EE,
            originalSecondaryColor = 0xFFFB923C,
            originalIconPath = savedIconPath,
            decodedManifestXml = decodedXml,
            layers = updatedLayers.sortedBy { it.category.ordinal },
            current = snapshot,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun createBlueprintProject(
        title: String,
        packageName: String,
        sourceType: ProjectSourceType
    ): ApkProject {
        val projectId = UUID.randomUUID().toString()
        val preset = when (sourceType) {
            ProjectSourceType.BLUEPRINT_COMMERCE -> PresetLutCatalog.presets[1]
            ProjectSourceType.BLUEPRINT_MEDIA -> PresetLutCatalog.presets[3]
            ProjectSourceType.BLUEPRINT_GAME -> PresetLutCatalog.presets[4]
            else -> PresetLutCatalog.presets[0]
        }

        val defaultPerms = when (sourceType) {
            ProjectSourceType.BLUEPRINT_COMMERCE -> listOf("android.permission.INTERNET", "android.permission.CAMERA")
            ProjectSourceType.BLUEPRINT_MEDIA -> listOf("android.permission.INTERNET", "android.permission.VIBRATE")
            else -> listOf("android.permission.INTERNET")
        }

        val manifestXml = buildFallbackManifestXml(
            pkg = packageName,
            label = title,
            vName = "1.0.0",
            vCode = 1,
            minSdk = 24,
            targetSdk = 35,
            perms = defaultPerms
        )

        val strings = defaultBlueprintStrings(sourceType, title)
        val stringsXmlPreview = buildString {
            appendLine("<resources>")
            strings.forEach { entry ->
                appendLine("    <string name=\"${entry.key}\">${entry.originalValue}</string>")
            }
            appendLine("</resources>")
        }

        val colorsXmlPreview = """
            <resources>
                <color name="colorPrimary">#${preset.primaryHex.toUInt().toString(16).uppercase()}</color>
                <color name="colorSecondary">#${preset.secondaryHex.toUInt().toString(16).uppercase()}</color>
                <color name="colorAccent">#${preset.accentHex.toUInt().toString(16).uppercase()}</color>
            </resources>
        """.trimIndent()

        val layers = listOf(
            ApkLayerEntry("AndroidManifest.xml", LayerCategory.MANIFEST, 1240, 2890, previewContent = manifestXml),
            ApkLayerEntry("classes.dex", LayerCategory.CODE, 482000, 914000, previewContent = "// Dalvik Bytecode Layer (DEX v039)\n// Kelas utama: $packageName.MainActivity\n// Metode terindeks: 1,420"),
            ApkLayerEntry("resources.arsc", LayerCategory.RESOURCES, 94500, 182400, previewContent = "// Compiled Resource Table\n// Paket: $packageName\n// String terindeks: ${strings.size}"),
            ApkLayerEntry("res/values/strings.xml", LayerCategory.RESOURCES, 1180, 2400, previewContent = stringsXmlPreview),
            ApkLayerEntry("res/values/colors.xml", LayerCategory.RESOURCES, 420, 780, previewContent = colorsXmlPreview),
            ApkLayerEntry("res/mipmap-xxxhdpi/ic_launcher.png", LayerCategory.RESOURCES, 18400, 18400, isImage = true),
            ApkLayerEntry("res/drawable/hero_cover.png", LayerCategory.RESOURCES, 64200, 64200, isImage = true),
            ApkLayerEntry("assets/theme_tokens.json", LayerCategory.ASSETS, 560, 1120, previewContent = "{\n  \"preset\": \"${preset.name}\",\n  \"cornerRadiusDp\": ${preset.cornerRadiusDp.toInt()}\n}"),
            ApkLayerEntry("META-INF/CANGGI.RSA", LayerCategory.SIGNATURE, 1920, 2048, previewContent = "Debug / Studio Blueprint Certificate\nAlgorithm: SHA256withRSA")
        )

        val snapshot = ApkProjectSnapshot(
            appName = title,
            packageName = packageName,
            versionName = "1.0.0",
            versionCode = 1,
            minSdk = 24,
            targetSdk = 35,
            primaryColor = preset.primaryHex,
            secondaryColor = preset.secondaryHex,
            accentColor = preset.accentHex,
            surfaceColor = preset.surfaceHex,
            hueShift = 0f,
            saturation = 1f,
            cornerRadiusDp = preset.cornerRadiusDp,
            iconMaskShape = IconMaskShape.SQUIRCLE,
            iconScale = 1f,
            iconPaddingDp = 8f,
            iconBgColor = preset.surfaceHex,
            iconBadge = IconOverlayBadge.NONE,
            customIconPath = null,
            targetLocale = "en",
            strings = strings,
            permissions = buildPermissionMatrix(defaultPerms),
            modifiedFileOverrides = emptyMap()
        )

        return ApkProject(
            id = projectId,
            sourceType = sourceType,
            sourceUri = null,
            totalSizeBytes = layers.sumOf { it.compressedSize },
            originalAppName = title,
            originalPackageName = packageName,
            originalVersionName = "1.0.0",
            originalVersionCode = 1,
            originalMinSdk = 24,
            originalTargetSdk = 35,
            originalPrimaryColor = preset.primaryHex,
            originalSecondaryColor = preset.secondaryHex,
            originalIconPath = null,
            decodedManifestXml = manifestXml,
            layers = layers,
            current = snapshot,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun defaultBlueprintStrings(type: ProjectSourceType, title: String): List<ApkStringEntry> {
        val base = listOf(
            ApkStringEntry("app_name", title, title, "Identitas"),
            ApkStringEntry("welcome_title", "Selamat Datang", "Selamat Datang", "Beranda"),
            ApkStringEntry("nav_home", "Beranda", "Beranda", "Navigasi"),
            ApkStringEntry("nav_settings", "Pengaturan", "Pengaturan", "Navigasi"),
            ApkStringEntry("btn_save", "Simpan", "Simpan", "Aksi"),
            ApkStringEntry("btn_cancel", "Batal", "Batal", "Aksi"),
            ApkStringEntry("btn_share", "Bagikan", "Bagikan", "Aksi"),
            ApkStringEntry("label_search", "Cari", "Cari", "Antarmuka")
        )
        val extra = when (type) {
            ProjectSourceType.BLUEPRINT_COMMERCE -> listOf(
                ApkStringEntry("nav_cart", "Keranjang", "Keranjang", "Navigasi"),
                ApkStringEntry("btn_checkout", "Bayar Sekarang", "Bayar Sekarang", "Aksi"),
                ApkStringEntry("label_orders", "Pesanan", "Pesanan", "Antarmuka")
            )
            ProjectSourceType.BLUEPRINT_MEDIA -> listOf(
                ApkStringEntry("nav_gallery", "Galeri", "Galeri", "Navigasi"),
                ApkStringEntry("btn_play", "Putar", "Putar", "Aksi"),
                ApkStringEntry("label_filters", "Filter", "Filter", "Antarmuka")
            )
            ProjectSourceType.BLUEPRINT_GAME -> listOf(
                ApkStringEntry("btn_play_game", "Mainkan", "Mainkan", "Aksi"),
                ApkStringEntry("label_high_score", "Skor Tertinggi", "Skor Tertinggi", "Antarmuka"),
                ApkStringEntry("btn_continue", "Lanjutkan", "Lanjutkan", "Aksi")
            )
            else -> listOf(
                ApkStringEntry("btn_export", "Ekspor", "Ekspor", "Aksi"),
                ApkStringEntry("label_dark_mode", "Mode Gelap", "Mode Gelap", "Pengaturan"),
                ApkStringEntry("label_history", "Riwayat", "Riwayat", "Antarmuka")
            )
        }
        return base + extra
    }

    private fun buildPermissionMatrix(activePermissions: List<String>): List<ApkPermissionItem> {
        val catalog = listOf(
            Triple("android.permission.INTERNET", "Akses Internet", PermissionRisk.NORMAL),
            Triple("android.permission.ACCESS_NETWORK_STATE", "Status Jaringan", PermissionRisk.NORMAL),
            Triple("android.permission.VIBRATE", "Getar Haptik", PermissionRisk.NORMAL),
            Triple("android.permission.CAMERA", "Kamera", PermissionRisk.SENSITIVE),
            Triple("android.permission.RECORD_AUDIO", "Mikrofon", PermissionRisk.SENSITIVE),
            Triple("android.permission.ACCESS_COARSE_LOCATION", "Lokasi Perkiraan", PermissionRisk.SENSITIVE),
            Triple("android.permission.POST_NOTIFICATIONS", "Notifikasi", PermissionRisk.SENSITIVE),
            Triple("android.permission.SYSTEM_ALERT_WINDOW", "Overlay Sistem", PermissionRisk.RESTRICTED)
        )
        val activeSet = activePermissions.toSet()
        val baseItems = catalog.map { (perm, title, risk) ->
            ApkPermissionItem(
                permissionName = perm,
                shortTitle = title,
                description = perm,
                risk = risk,
                isEnabled = perm in activeSet
            )
        }
        val extraPerms = activePermissions
            .filter { perm -> catalog.none { it.first == perm } }
            .take(8)
            .map { perm ->
                val short = perm.substringAfterLast('.')
                ApkPermissionItem(
                    permissionName = perm,
                    shortTitle = short,
                    description = perm,
                    risk = if (perm.contains("STORAGE") || perm.contains("INSTALL") || perm.contains("QUERY_ALL")) {
                        PermissionRisk.RESTRICTED
                    } else {
                        PermissionRisk.SENSITIVE
                    },
                    isEnabled = true
                )
            }
        return baseItems + extraPerms
    }

    private fun categorizeEntry(path: String): LayerCategory {
        return when {
            path == "AndroidManifest.xml" -> LayerCategory.MANIFEST
            path.endsWith(".dex") -> LayerCategory.CODE
            path.startsWith("res/") || path == "resources.arsc" -> LayerCategory.RESOURCES
            path.startsWith("assets/") -> LayerCategory.ASSETS
            path.startsWith("lib/") -> LayerCategory.NATIVE_LIBS
            path.startsWith("META-INF/") -> LayerCategory.SIGNATURE
            else -> LayerCategory.ASSETS
        }
    }

    private fun buildEntryPreviewText(
        name: String,
        rawBytes: ByteArray,
        uncompressedSize: Long,
        arscStrings: List<String>
    ): String? {
        if (name == "AndroidManifest.xml") return null // Filled after full AXML parse

        if (name.endsWith(".dex")) {
            return DexInspectorEngine.parseDexHeader(name, rawBytes)?.let { dex ->
                buildString {
                    appendLine("// Dalvik Bytecode Header (DEX v${dex.version})")
                    appendLine("// Ukuran File : ${dex.fileSizeBytes} bytes")
                    appendLine("// Strings     : ${dex.stringCount}")
                    appendLine("// Types       : ${dex.typeCount}")
                    appendLine("// Methods     : ${dex.methodCount}")
                    appendLine("// Classes     : ${dex.classCount}")
                    if (dex.sampleClasses.isNotEmpty()) {
                        appendLine("\n// Kelas Utama Terdeteksi:")
                        dex.sampleClasses.forEach { appendLine(it) }
                    }
                }
            }
        }

        if (name == "resources.arsc") {
            return buildString {
                appendLine("// Compiled Resource Table (ARSC)")
                appendLine("// Ukuran: ${maxOf(uncompressedSize, rawBytes.size.toLong())} bytes")
                if (arscStrings.isNotEmpty()) {
                    appendLine("// Cuplikan String Terindeks (${arscStrings.size}):")
                    arscStrings.take(20).forEach { appendLine("• $it") }
                }
            }
        }

        val isPlainTextExt = name.endsWith(".json") ||
            name.endsWith(".txt") ||
            name.endsWith(".properties") ||
            name.endsWith(".kt") ||
            name.endsWith(".java") ||
            name.endsWith(".smali") ||
            name.endsWith(".gradle") ||
            name.endsWith(".kts") ||
            name.endsWith(".pro") ||
            name.endsWith(".mf", ignoreCase = true) ||
            name.endsWith(".sf", ignoreCase = true) ||
            name.endsWith(".html") ||
            name.endsWith(".js") ||
            name.endsWith(".css") ||
            name.endsWith(".cfg")

        if (isPlainTextExt) {
            return rawBytes.toString(StandardCharsets.UTF_8).take(12000)
        }

        if (name.endsWith(".xml")) {
            val asText = rawBytes.toString(StandardCharsets.UTF_8).trimStart()
            return if (asText.startsWith("<")) {
                asText.take(12000)
            } else {
                // Binary AXML resource file (res/layout/*.xml, res/drawable/*.xml, etc.)
                val strings = extractReadableStringsFromArsc(rawBytes)
                buildString {
                    appendLine("// Compiled Binary Android XML (${name})")
                    appendLine("// Token & Tag Terbaca (${strings.size}):")
                    strings.forEach { appendLine("  <$it>") }
                }
            }
        }

        if (name.endsWith(".so")) {
            val abi = name.substringAfter("lib/", "").substringBefore('/', "unknown")
            val isElf = rawBytes.size >= 4 &&
                rawBytes[0] == 0x7F.toByte() &&
                rawBytes[1] == 'E'.code.toByte() &&
                rawBytes[2] == 'L'.code.toByte() &&
                rawBytes[3] == 'F'.code.toByte()
            val bits = if (rawBytes.size > 4 && rawBytes[4].toInt() == 2) "64-bit ELF" else "32-bit ELF"
            return buildString {
                appendLine("// Native Shared Library ($abi)")
                appendLine("// Format: ${if (isElf) bits else "Binary Library"}")
                appendLine("// Ukuran: ${maxOf(uncompressedSize, rawBytes.size.toLong())} bytes")
                val exportedHints = extractReadableStringsFromArsc(rawBytes).filter { it.contains("_") || it.length > 6 }.take(12)
                if (exportedHints.isNotEmpty()) {
                    appendLine("// Simbol Native Terdeteksi:")
                    exportedHints.forEach { appendLine("  JNI/Symbol: $it") }
                }
            }
        }

        if (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".webp")) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
            return buildString {
                appendLine("// Aset Gambar (${opts.outMimeType ?: name.substringAfterLast('.')})")
                appendLine("// Dimensi: ${opts.outWidth} x ${opts.outHeight} px")
                appendLine("// Ukuran : ${maxOf(uncompressedSize, rawBytes.size.toLong())} bytes")
            }
        }

        if (name.startsWith("META-INF/")) {
            val sha = runCatching {
                val d = java.security.MessageDigest.getInstance("SHA-256").digest(rawBytes)
                d.take(12).joinToString(":") { "%02X".format(it) }
            }.getOrDefault("-")
            return buildString {
                appendLine("// Blok Sertifikat / Signature APK ($name)")
                appendLine("// SHA-256 Prefix: $sha")
                appendLine("// Ukuran: ${maxOf(uncompressedSize, rawBytes.size.toLong())} bytes")
            }
        }

        val strings = extractReadableStringsFromArsc(rawBytes).take(15)
        return if (strings.isNotEmpty()) {
            buildString {
                appendLine("// Berkas Biner / Aset ($name)")
                appendLine("// Cuplikan Konten Terbaca:")
                strings.forEach { appendLine("  $it") }
            }
        } else null
    }

    private fun readEntryBytesLimited(zis: ZipInputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val count = zis.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (count <= 0) break
            out.write(buf, 0, count)
            total += count
        }
        return out.toByteArray()
    }

    private fun parseXmlStrings(xml: String): List<ApkStringEntry> {
        val regex = Regex("""<string\s+name="([^"]+)"[^>]*>(.*?)</string>""")
        return regex.findAll(xml).map { match ->
            val key = match.groupValues[1]
            val value = match.groupValues[2].trim()
            ApkStringEntry(key = key, originalValue = value, translatedValue = value, category = "Strings XML")
        }.toList()
    }

    /**
     * Scans UTF-8/ASCII printable phrases inside compiled resources.arsc string pool chunks.
     */
    private fun extractReadableStringsFromArsc(bytes: ByteArray): List<String> {
        val found = LinkedHashSet<String>()
        val sb = StringBuilder()
        for (b in bytes) {
            val ch = b.toInt() and 0xFF
            if (ch in 32..126) {
                sb.append(ch.toChar())
            } else {
                if (sb.length in 3..42) {
                    val candidate = sb.toString().trim()
                    if (
                        candidate.any { it.isLetter() } &&
                        !candidate.startsWith("res/") &&
                        !candidate.contains(".png") &&
                        !candidate.contains(".xml") &&
                        !candidate.contains("androidx.") &&
                        !candidate.contains("http")
                    ) {
                        found.add(candidate)
                    }
                }
                sb.clear()
                if (found.size >= 40) break
            }
        }
        return found.toList()
    }

    private fun drawableToBitmap(drawable: android.graphics.drawable.Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val w = maxOf(128, drawable.intrinsicWidth)
        val h = maxOf(128, drawable.intrinsicHeight)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun buildFallbackManifestXml(
        pkg: String,
        label: String,
        vName: String,
        vCode: Int,
        minSdk: Int,
        targetSdk: Int,
        perms: List<String>
    ): String = buildString {
        appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
        appendLine("<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"")
        appendLine("    package=\"$pkg\"")
        appendLine("    android:versionCode=\"$vCode\"")
        appendLine("    android:versionName=\"$vName\">")
        appendLine("    <uses-sdk android:minSdkVersion=\"$minSdk\" android:targetSdkVersion=\"$targetSdk\" />")
        perms.forEach { p ->
            appendLine("    <uses-permission android:name=\"$p\" />")
        }
        appendLine("    <application")
        appendLine("        android:label=\"$label\"")
        appendLine("        android:icon=\"@mipmap/ic_launcher\">")
        appendLine("        <activity android:name=\".MainActivity\" android:exported=\"true\" />")
        appendLine("    </application>")
        appendLine("</manifest>")
    }
}
