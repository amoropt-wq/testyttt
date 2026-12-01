package com.example.engine

/**
 * Static code and APK layer explainer that inspects any APK file or source code
 * and produces a clear, structured Indonesian explanation of its role, symbols,
 * and individual code constructs when clicked.
 */
data class CodeLineExplanation(
    val construct: String,
    val meaning: String
)

data class FileExplanation(
    val title: String,
    val roleBadge: String,
    val purposeSummary: String,
    val detectedSymbols: List<String>,
    val lineBreakdown: List<CodeLineExplanation>
)

object CodeExplainerEngine {

    fun explainLayer(layer: ApkLayerEntry, project: ApkProject): FileExplanation {
        val path = layer.path
        val snap = project.current
        if (snap.protectionConfig.isCodeLocked &&
            (layer.category == LayerCategory.CODE || path.endsWith(".kt") || path.endsWith(".java") || path.endsWith(".smali"))
        ) {
            return FileExplanation(
                title = "Berkas Terkunci (Perisai AES-256)",
                roleBadge = "TERLINDUNGI",
                purposeSummary = "Kode dan struktur berkas '$path' sedang disembunyikan di dalam Brankas AES-256-GCM sehingga tidak dapat dibaca, disalin, atau diubah tanpa kata sandi brankas.",
                detectedSymbols = listOf("Status: Terenkripsi AES-256-GCM", "PBKDF2-HMAC-SHA256 Vault Lock"),
                lineBreakdown = listOf(
                    CodeLineExplanation(
                        construct = "Brankas Kode Aktif",
                        meaning = "Buka kunci lewat tab Perisai atau editor Kode untuk melihat analisis lengkap."
                    )
                )
            )
        }

        val content = snap.modifiedFileOverrides[path] ?: layer.previewContent.orEmpty()

        return when {
            path == "AndroidManifest.xml" || path.endsWith("canggi_manifest_patch.xml") ->
                explainManifest(path, content, project)

            path.endsWith(".dex") ->
                explainDexFile(path, content)

            path == "resources.arsc" ->
                explainArsc(content, snap)

            path.endsWith("strings.xml") ->
                explainStringsXml(path, content)

            path.endsWith("colors.xml") ->
                explainColorsXml(path, content)

            path.endsWith(".xml") ->
                explainGenericXml(path, content)

            path.endsWith(".kt") ->
                explainCodeSnippet(content, CodeLanguage.KOTLIN_COMPOSE, path)

            path.endsWith(".java") ->
                explainCodeSnippet(content, CodeLanguage.JAVA_ANDROID, path)

            path.endsWith(".smali") ->
                explainCodeSnippet(content, CodeLanguage.SMALI, path)

            path.endsWith(".gradle") || path.endsWith(".kts") ->
                explainCodeSnippet(content, CodeLanguage.GRADLE_KTS, path)

            path.endsWith(".so") ->
                explainNativeLib(path, content)

            path.startsWith("META-INF/") ->
                explainSignatureEntry(path, content)

            layer.isImage ->
                explainImageAsset(path, content)

            path.endsWith(".json") ->
                explainJsonAsset(path, content)

            else -> FileExplanation(
                title = "Berkas Aset / Konfigurasi APK",
                roleBadge = layer.category.label,
                purposeSummary = "Berkas '$path' menyimpan data pendukung runtime atau konfigurasi internal aplikasi (${layer.uncompressedSize.coerceAtLeast(layer.compressedSize)} byte).",
                detectedSymbols = content.lines().filter { it.isNotBlank() }.take(6),
                lineBreakdown = listOf(
                    CodeLineExplanation(
                        construct = path.substringAfterLast('/'),
                        meaning = "Dimuat oleh AssetManager atau loader internal aplikasi saat berjalan."
                    )
                )
            )
        }
    }

    fun explainCodeSnippet(
        code: String,
        language: CodeLanguage,
        filePathHint: String? = null
    ): FileExplanation {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) {
            return FileExplanation(
                title = "Editor ${language.label} Kosong",
                roleBadge = language.label,
                purposeSummary = "Belum ada kode untuk dianalisis pada tab ${language.label}.",
                detectedSymbols = emptyList(),
                lineBreakdown = emptyList()
            )
        }

        val breakdown = mutableListOf<CodeLineExplanation>()
        val symbols = mutableListOf<String>()

        when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> {
                Regex("""package\s+([a-zA-Z0-9_.]+)""").find(code)?.groupValues?.get(1)?.let {
                    symbols.add("Paket: $it")
                    breakdown.add(CodeLineExplanation("package $it", "Menentukan namespace paket utama aplikasi Android ini."))
                }
                Regex("""object\s+(\w+)|class\s+(\w+)""").findAll(code).take(5).forEach { m ->
                    val name = m.groupValues[1].ifBlank { m.groupValues[2] }
                    symbols.add("Kelas/Objek: $name")
                    breakdown.add(CodeLineExplanation(m.value, "Mendefinisikan struktur objek/layar $name (token tema atau komponen UI)."))
                }
                Regex("""@Composable\s+fun\s+(\w+)""").findAll(code).take(5).forEach { m ->
                    val fn = m.groupValues[1]
                    symbols.add("@Composable $fn()")
                    breakdown.add(CodeLineExplanation("fun $fn()", "Fungsi Jetpack Compose yang merender antarmuka layar secara deklaratif."))
                }
                val parsedWidgets = VisualToCodeEngine.parseUiNodesFromCode(code, CodeLanguage.KOTLIN_COMPOSE)
                parsedWidgets.forEach { node ->
                    val roleNote = if (node.type == UiNodeType.INPUT) " [Tipe: ${node.inputRole.label}]" else ""
                    val chain = node.allActions
                    val actionNote = if (chain.isNotEmpty()) {
                        " → ${chain.size} Aksi: " + chain.joinToString(" → ") { "${it.actionType.label} (${it.target})" }
                    } else ""
                    breakdown.add(
                        CodeLineExplanation(
                            construct = "${node.type.label}: \"${node.label}\"",
                            meaning = "Merender komponen ${node.type.label}$roleNote dengan label '${node.label}'$actionNote."
                        )
                    )
                }
                if (code.contains("toggleOverlay") || code.contains("overlayPlayStop") || code.contains("overlayRemoteControl") || code.contains("overlayAutoMacro") || code.contains("overlayQuickApi")) {
                    symbols.add("Kontrol Overlay (Play/Stop, Remote, Auto-Tap & API)")
                    breakdown.add(CodeLineExplanation("Overlay Controller", "Mengaktifkan jendela mengambang dengan kontrol Play/Stop, Remote D-Pad, Auto-Tap Macro, Catatan Mengambang, atau Webhook API yang ukurannya dapat diatur."))
                }
                if (code.contains("pickVisualMedia") || code.contains("UPLOAD_")) {
                    symbols.add("Upload Foto & Video (Photo Picker)")
                    breakdown.add(CodeLineExplanation("pickVisualMedia(...)", "Membuka Android Photo Picker tanpa izin penyimpanan untuk memilih dan mengunggah foto atau video."))
                }
                if (code.contains("CanggiVault") || code.contains("CanggiIntegrityGuard") || code.contains("AES/GCM")) {
                    symbols.add("Proteksi Perisai Aktif (AES-GCM / Anti-Tamper)")
                    breakdown.add(CodeLineExplanation("CanggiVault / Guard", "Melindungi string sensitif dan memeriksa integritas tanda tangan APK."))
                }
            }

            CodeLanguage.JAVA_ANDROID -> {
                Regex("""public\s+class\s+(\w+)""").findAll(code).forEach { m ->
                    symbols.add("Class: ${m.groupValues[1]}")
                    breakdown.add(CodeLineExplanation(m.value, "Activity Java utama yang menjadi titik masuk layar aplikasi."))
                }
                Regex("""protected\s+void\s+(\w+)|public\s+\w+\s+(\w+)\s*\(""").findAll(code).take(6).forEach { m ->
                    val fn = m.groupValues[1].ifBlank { m.groupValues[2] }
                    symbols.add("Method: $fn()")
                }
                if (code.contains("startActivity")) {
                    breakdown.add(CodeLineExplanation("startActivity(Intent)", "Berpindah ke Activity/layar lain di dalam aplikasi."))
                }
                if (code.contains("Toast.makeText")) {
                    breakdown.add(CodeLineExplanation("Toast.makeText(...)", "Menampilkan pesan singkat popup saat tombol ditekan pengguna."))
                }
                if (code.contains("ACTION_VIEW")) {
                    breakdown.add(CodeLineExplanation("Intent.ACTION_VIEW", "Membuka tautan web atau aplikasi eksternal melalui browser."))
                }
                if (code.contains("Cipher.getInstance")) {
                    symbols.add("Kriptografi AES/GCM")
                    breakdown.add(CodeLineExplanation("Cipher.getInstance(...)", "Mendekripsi string terproteksi di memori secara aman saat runtime."))
                }
            }

            CodeLanguage.SMALI -> {
                Regex("""\.class\s+[^\n]*?(L[^;\s]+;)""").findAll(code).forEach { m ->
                    symbols.add("Kelas DEX: ${m.groupValues[1]}")
                    breakdown.add(CodeLineExplanation(".class ${m.groupValues[1]}", "Deklarasi kelas bytecode Dalvik di dalam classes.dex."))
                }
                Regex("""\.method\s+([^\n]+)""").findAll(code).take(6).forEach { m ->
                    symbols.add("Method: ${m.groupValues[1].trim()}")
                }
                Regex("""const-string\s+([vp]\d+),\s*"((?:[^"\\]|\\.)*)"""").findAll(code).take(6).forEach { m ->
                    breakdown.add(
                        CodeLineExplanation(
                            construct = "const-string ${m.groupValues[1]}, \"${m.groupValues[2]}\"",
                            meaning = "Memuat literal teks '${m.groupValues[2]}' ke register Dalvik ${m.groupValues[1]}."
                        )
                    )
                }
                if (code.contains("const/high16") || code.contains("0x")) {
                    breakdown.add(CodeLineExplanation("const/high16 / hex", "Memuat nilai warna ARGB atau konstanta angka ke register."))
                }
                if (code.contains("return-object") || code.contains("return v") || code.contains("return-void")) {
                    symbols.add("Aturan Return Method (DEX)")
                    breakdown.add(CodeLineExplanation("return / return-void", "Mengakhiri eksekusi metode Dalvik dan mengembalikan hasil (void, boolean, angka, atau objek/redirect)."))
                }
                if (code.contains("packed-switch") || code.contains("goto")) {
                    symbols.add("Control-Flow State Machine")
                    breakdown.add(CodeLineExplanation("packed-switch / goto", "Alur kontrol bercabang/diratakan untuk menyulitkan dekompilasi."))
                }
            }

            CodeLanguage.XML_LAYOUT -> {
                Regex("""<(LinearLayout|ConstraintLayout|RelativeLayout|FrameLayout|ScrollView|TextView|Button|EditText|Switch|ImageView)""").findAll(code).take(8).forEach { m ->
                    symbols.add("Tag <${m.groupValues[1]}>")
                }
                val parsedWidgets = VisualToCodeEngine.parseUiNodesFromCode(code, CodeLanguage.XML_LAYOUT)
                parsedWidgets.forEach { node ->
                    val extra = if (node.actionTarget.isNotBlank()) " → Aksi: ${node.actionTarget}" else ""
                    breakdown.add(
                        CodeLineExplanation(
                            construct = "<${node.type.label}> ${node.label}",
                            meaning = "Elemen layout XML '${node.label}'$extra."
                        )
                    )
                }
                if (code.contains("<resources>")) {
                    breakdown.add(CodeLineExplanation("<resources>", "Menyimpan token warna, sudut membulat, atau string terlokalisasi Android."))
                }
            }

            CodeLanguage.GRADLE_KTS -> {
                Regex("""applicationId\s*=\s*"([^"]+)"""").find(code)?.groupValues?.get(1)?.let {
                    symbols.add("applicationId: $it")
                    breakdown.add(CodeLineExplanation("applicationId = \"$it\"", "ID unik aplikasi di sistem Android & Google Play."))
                }
                Regex("""minSdk\s*=\s*(\d+)""").find(code)?.groupValues?.get(1)?.let {
                    breakdown.add(CodeLineExplanation("minSdk = $it", "Versi Android minimum (API $it) yang didukung aplikasi."))
                }
                Regex("""targetSdk\s*=\s*(\d+)""").find(code)?.groupValues?.get(1)?.let {
                    breakdown.add(CodeLineExplanation("targetSdk = $it", "Target API Android $it untuk kompatibilitas perilaku sistem terbaru."))
                }
                if (code.contains("isMinifyEnabled = true")) {
                    symbols.add("R8/ProGuard Minify Aktif")
                    breakdown.add(CodeLineExplanation("isMinifyEnabled = true", "Mengaktifkan pengacakan nama (obfuscation) dan pemangkasan kode R8 saat build rilis."))
                }
            }
        }

        val roleText = when (language) {
            CodeLanguage.KOTLIN_COMPOSE -> "Kode antarmuka modern Jetpack Compose & token tema aplikasi."
            CodeLanguage.JAVA_ANDROID -> "Kode logika Activity Android berbasis Java."
            CodeLanguage.SMALI -> "Representasi assembly Dalvik (bytecode DEX) level rendah di dalam APK."
            CodeLanguage.XML_LAYOUT -> "Deklarasi tampilan XML atau resource tema Android."
            CodeLanguage.GRADLE_KTS -> "Skrip konfigurasi build Android, SDK, dan aturan tanda tangan/R8."
        }

        return FileExplanation(
            title = filePathHint?.substringAfterLast('/') ?: "Kode ${language.label}",
            roleBadge = "${language.label} (.${language.extension})",
            purposeSummary = roleText,
            detectedSymbols = symbols.distinct().take(10),
            lineBreakdown = breakdown.distinctBy { it.construct }.take(10)
        )
    }

    private fun explainManifest(path: String, xml: String, project: ApkProject): FileExplanation {
        val snap = project.current
        val activePerms = snap.permissions.filter { it.isEnabled }
        val activities = Regex("""<activity[^>]*android:name="([^"]+)"""").findAll(xml)
            .map { it.groupValues[1] }.toList()

        val symbols = buildList {
            add("Paket: ${snap.packageName}")
            add("Versi: ${snap.versionName} (code ${snap.versionCode})")
            add("SDK: min ${snap.minSdk} • target ${snap.targetSdk}")
            activities.take(5).forEach { add("Activity: $it") }
            if (activePerms.isNotEmpty()) {
                add("${activePerms.size} Izin Aktif")
            }
        }

        val breakdown = buildList {
            add(CodeLineExplanation("<manifest package=\"...\">", "Mendefinisikan identitas paket unik '${snap.packageName}' dan versi rilis."))
            add(CodeLineExplanation("<uses-sdk>", "Mengatur dukungan perangkat Android dari API ${snap.minSdk} hingga API ${snap.targetSdk}."))
            add(CodeLineExplanation("<application android:label=\"...\">", "Menentukan nama ikon peluncur ('${snap.appName}') dan tema utama."))
            if (activePerms.isNotEmpty()) {
                add(
                    CodeLineExplanation(
                        "<uses-permission> (${activePerms.size})",
                        "Meminta izin sistem: ${activePerms.take(3).joinToString { it.shortTitle }}."
                    )
                )
            }
        }

        return FileExplanation(
            title = "Manifest Utama Aplikasi",
            roleBadge = "XML Manifest",
            purposeSummary = "Berkas '$path' adalah peta induk APK yang dibaca OS Android sebelum menjalankan aplikasi—mengatur nama paket, Activity awal, SDK, dan daftar izin perangkat.",
            detectedSymbols = symbols,
            lineBreakdown = breakdown
        )
    }

    private fun explainDexFile(path: String, preview: String): FileExplanation {
        val lines = preview.lines()
        val version = lines.firstOrNull { it.contains("DEX v") }?.substringAfter("DEX v")?.substringBefore(")") ?: "039"
        val classesLine = lines.firstOrNull { it.contains("Classes") }?.substringAfter(":")?.trim() ?: "-"
        val methodsLine = lines.firstOrNull { it.contains("Methods") }?.substringAfter(":")?.trim() ?: "-"
        val detectedClasses = lines.filter { it.trim().startsWith("L") && it.trim().endsWith(";") }

        val libraries = buildList {
            if (detectedClasses.any { it.contains("compose") }) add("Jetpack Compose UI")
            if (detectedClasses.any { it.contains("okhttp") || it.contains("retrofit") }) add("Networking (OkHttp/Retrofit)")
            if (detectedClasses.any { it.contains("firebase") }) add("Firebase SDK")
            if (detectedClasses.any { it.contains("room") || it.contains("sqlite") }) add("Database Lokal (Room/SQLite)")
            if (detectedClasses.any { it.contains("MainActivity") }) add("Entry Point MainActivity")
        }

        return FileExplanation(
            title = "Bytecode Dalvik ($path)",
            roleBadge = "DEX v$version",
            purposeSummary = "Menyimpan kode program terkompilasi (kelas Kotlin/Java dalam format bytecode Dalvik/ART) dengan $classesLine kelas dan $methodsLine metode.",
            detectedSymbols = (libraries + detectedClasses.take(8)).distinct(),
            lineBreakdown = listOf(
                CodeLineExplanation("Header DEX v$version", "Penanda format Dalvik yang dieksekusi oleh Android Runtime (ART)."),
                CodeLineExplanation("String & Method Pool", "Indeks nama fungsi, teks aplikasi, dan pemanggilan API Android."),
                CodeLineExplanation("Class Definitions", "Daftar kelas logika layar, model data, dan handler tombol aplikasi.")
            )
        )
    }

    private fun explainArsc(content: String, snap: ApkProjectSnapshot): FileExplanation {
        val sampleLines = content.lines().filter { it.trim().startsWith("•") }.take(6)
        return FileExplanation(
            title = "Tabel Resource Terkompilasi",
            roleBadge = "resources.arsc",
            purposeSummary = "Mengindeks seluruh ID resource R.*, teks multi-bahasa, gaya tema, dan referensi drawable/layout agar cepat diakses runtime Android.",
            detectedSymbols = listOf("${snap.strings.size} String Terpetakan", "Locale Target: ${snap.targetLocale.uppercase()}") + sampleLines,
            lineBreakdown = listOf(
                CodeLineExplanation("Resource ID Table", "Menghubungkan kode HEX (0x7f...) ke file XML, PNG, dan string."),
                CodeLineExplanation("String Pool", "Menyimpan teks UI yang dapat diterjemahkan langsung di tab Terjemah.")
            )
        )
    }

    private fun explainStringsXml(path: String, content: String): FileExplanation {
        val matches = Regex("""<string\s+name="([^"]+)"[^>]*>([^<]*)</string>""").findAll(content).toList()
        return FileExplanation(
            title = "Kamus Teks Aplikasi (strings.xml)",
            roleBadge = "${matches.size} String",
            purposeSummary = "Berkas '$path' menyimpan seluruh label tombol, judul layar, dan pesan aplikasi yang bisa diterjemahkan ke berbagai bahasa.",
            detectedSymbols = matches.take(8).map { "${it.groupValues[1]} = \"${it.groupValues[2]}\"" },
            lineBreakdown = matches.take(6).map {
                CodeLineExplanation("<string name=\"${it.groupValues[1]}\">", "Menampilkan teks '${it.groupValues[2]}' pada komponen UI.")
            }
        )
    }

    private fun explainColorsXml(path: String, content: String): FileExplanation {
        val matches = Regex("""<color\s+name="([^"]+)"[^>]*>([^<]+)</color>""").findAll(content).toList()
        return FileExplanation(
            title = "Palet Warna Tema (colors.xml)",
            roleBadge = "${matches.size} Warna",
            purposeSummary = "Berkas '$path' mengatur warna primer, sekunder, aksen, dan permukaan latar UI aplikasi.",
            detectedSymbols = matches.take(8).map { "${it.groupValues[1]} -> ${it.groupValues[2]}" },
            lineBreakdown = matches.take(6).map {
                CodeLineExplanation(it.groupValues[1], "Token warna ${it.groupValues[2]} yang dipakai tombol, header, dan kartu.")
            }
        )
    }

    private fun explainGenericXml(path: String, content: String): FileExplanation {
        val folder = path.substringAfter("res/", path).substringBefore('/')
        val role = when {
            folder.startsWith("layout") -> "Tata Letak Layar (Layout XML)"
            folder.startsWith("drawable") -> "Grafis Vektor / Shape XML"
            folder.startsWith("mipmap") -> "Definisi Ikon Adaptif Peluncur"
            folder.startsWith("xml") -> "Konfigurasi Keamanan / Cadangan XML"
            else -> "Resource XML ($folder)"
        }
        val tags = Regex("""<([A-Za-z0-9_.:]+)""").findAll(content)
            .map { it.groupValues[1] }
            .filter { !it.startsWith("?") }
            .distinct()
            .take(8)
            .toList()
        return FileExplanation(
            title = role,
            roleBadge = "XML Resource",
            purposeSummary = "Berkas '$path' mendefinisikan struktur tampilan atau konfigurasi resource pada folder '$folder'.",
            detectedSymbols = tags.map { "<$it>" },
            lineBreakdown = tags.take(5).map { tag ->
                CodeLineExplanation("<$tag>", "Komponen/elemen XML '$tag' dalam hierarki resource.")
            }
        )
    }

    private fun explainNativeLib(path: String, content: String): FileExplanation {
        val abi = path.substringAfter("lib/", "").substringBefore('/', "ARM/x86")
        val symbols = content.lines().filter { it.contains("JNI/Symbol:") }.map { it.trim() }
        return FileExplanation(
            title = "Library Native C/C++ ($abi)",
            roleBadge = "ELF Native .so",
            purposeSummary = "Kode biner mesin C/C++ terkompilasi khusus arsitektur CPU $abi untuk komputasi cepat, codec media, grafis, atau keamanan NDK via JNI.",
            detectedSymbols = listOf("Arsitektur CPU: $abi") + symbols.take(6),
            lineBreakdown = listOf(
                CodeLineExplanation("Header ELF ($abi)", "Format biner native Linux/Android yang dimuat melalui System.loadLibrary()."),
                CodeLineExplanation("Ekspor JNI", "Fungsi jembatan antara bytecode Java/Kotlin dan kode mesin C/C++.")
            )
        )
    }

    private fun explainSignatureEntry(path: String, content: String): FileExplanation {
        val role = when {
            path.endsWith("MANIFEST.MF", ignoreCase = true) -> "Daftar hash SHA-256 setiap berkas di dalam APK."
            path.endsWith(".SF", ignoreCase = true) -> "File tanda tangan (Signature File) yang memvalidasi MANIFEST.MF."
            else -> "Blok sertifikat publik X.509 & tanda tangan kriptografi pengembang."
        }
        return FileExplanation(
            title = "Sertifikat Digital APK",
            roleBadge = "META-INF Signature",
            purposeSummary = "$role Jika isi APK diubah oleh pihak luar tanpa kunci privat pengembang, verifikasi Android akan gagal.",
            detectedSymbols = content.lines().filter { it.isNotBlank() }.take(5),
            lineBreakdown = listOf(
                CodeLineExplanation(path.substringAfterLast('/'), role)
            )
        )
    }

    private fun explainImageAsset(path: String, content: String): FileExplanation {
        val density = when {
            path.contains("xxxhdpi") -> "xxxhdpi (640 dpi)"
            path.contains("xxhdpi") -> "xxhdpi (480 dpi)"
            path.contains("xhdpi") -> "xhdpi (320 dpi)"
            path.contains("hdpi") -> "hdpi (240 dpi)"
            path.contains("mdpi") -> "mdpi (160 dpi)"
            else -> "Umum"
        }
        return FileExplanation(
            title = "Aset Gambar Aplikasi",
            roleBadge = density,
            purposeSummary = "Aset grafis raster '$path' untuk ikon peluncur atau elemen visual antarmuka.",
            detectedSymbols = content.lines().filter { it.isNotBlank() }.take(4),
            lineBreakdown = listOf(
                CodeLineExplanation("Bucket Kepadatan: $density", "Dipilih otomatis oleh Android sesuai resolusi layar perangkat.")
            )
        )
    }

    private fun explainJsonAsset(path: String, content: String): FileExplanation {
        val keys = Regex(""""([a-zA-Z0-9_]+)"\s*:""").findAll(content).map { it.groupValues[1] }.distinct().take(8).toList()
        return FileExplanation(
            title = "Konfigurasi / Data JSON",
            roleBadge = "JSON Asset",
            purposeSummary = "Menyimpan token desain, metadata patch, atau konfigurasi terstruktur aplikasi dalam format JSON.",
            detectedSymbols = keys.map { "Kunci JSON: \"$it\"" },
            lineBreakdown = keys.take(5).map { k ->
                CodeLineExplanation("\"$k\"", "Properti konfigurasi '$k' yang dibaca parser JSON aplikasi.")
            }
        )
    }
}
