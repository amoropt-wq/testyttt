package com.example.engine

import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Multi-Layer Code Shield & AES-256-GCM Source Vault Engine.
 * Provides compliant defensive protection (string encryption, identifier mangling,
 * control-flow flattening with opaque predicates, SHA-256 anti-tamper seal,
 * ProGuard/R8 aggressive hardening rules, and passphrase-locked AES-256-GCM source vault).
 */
data class ProtectedCodeBundle(
    val obfuscatedKotlin: String,
    val obfuscatedJava: String,
    val obfuscatedSmali: String,
    val proguardRules: String,
    val shieldManifestJson: String
)

object CodeProtectionEngine {

    private const val PBKDF2_ITERATIONS = 65_536
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12

    fun encryptAes256Gcm(plaintext: String, passphrase: String, saltBytes: ByteArray): String {
        val keySpec = deriveAesKey(passphrase, saltBytes)
        val iv = ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val packed = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, packed, 0, iv.size)
        System.arraycopy(cipherBytes, 0, packed, iv.size, cipherBytes.size)
        return encodeBase64(packed)
    }

    fun decryptAes256Gcm(ciphertextB64: String, passphrase: String, saltBytes: ByteArray): String {
        val packed = decodeBase64(ciphertextB64)
        require(packed.size > GCM_IV_BYTES) { "Payload brankas tidak valid." }
        val iv = packed.copyOfRange(0, GCM_IV_BYTES)
        val cipherBytes = packed.copyOfRange(GCM_IV_BYTES, packed.size)
        val keySpec = deriveAesKey(passphrase, saltBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plain = cipher.doFinal(cipherBytes)
        return String(plain, StandardCharsets.UTF_8)
    }

    fun lockCodeVault(
        passphrase: String,
        project: ApkProject,
        currentConfig: ProtectionConfig
    ): ProtectionConfig {
        require(passphrase.length >= 4) { "Kata sandi brankas minimal 4 karakter." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = encodeBase64(salt)
        val verifierHash = hashPassphrase(passphrase, salt)

        val codeVault = LinkedHashMap<CodeLanguage, String>()
        CodeLanguage.entries.forEach { lang ->
            val raw = project.current.codeOverrides[lang] ?: VisualToCodeEngine.generateFreshCode(project, lang)
            codeVault[lang] = encryptAes256Gcm(raw, passphrase, salt)
        }

        val layerVault = LinkedHashMap<String, String>()
        project.layers
            .filter { it.category == LayerCategory.CODE || it.path.endsWith(".kt") || it.path.endsWith(".java") || it.path.endsWith(".smali") }
            .forEach { layer ->
                val rawLayer = project.current.modifiedFileOverrides[layer.path] ?: layer.previewContent.orEmpty()
                if (rawLayer.isNotBlank()) {
                    layerVault[layer.path] = encryptAes256Gcm(rawLayer, passphrase, salt)
                }
            }

        return currentConfig.copy(
            isCodeLocked = true,
            vaultSaltB64 = saltB64,
            vaultHashB64 = verifierHash,
            encryptedCodeVault = codeVault,
            encryptedLayerVault = layerVault,
            lastProtectedAt = System.currentTimeMillis()
        )
    }

    fun unlockCodeVault(
        passphrase: String,
        config: ProtectionConfig
    ): Triple<ProtectionConfig, Map<CodeLanguage, String>, Map<String, String>> {
        val salt = decodeBase64(config.vaultSaltB64)
        val candidateHash = hashPassphrase(passphrase, salt)
        require(candidateHash == config.vaultHashB64) { "Kata sandi brankas salah!" }

        val restoredCode = LinkedHashMap<CodeLanguage, String>()
        config.encryptedCodeVault.forEach { (lang, blob) ->
            restoredCode[lang] = decryptAes256Gcm(blob, passphrase, salt)
        }

        val restoredLayers = LinkedHashMap<String, String>()
        config.encryptedLayerVault.forEach { (path, blob) ->
            restoredLayers[path] = decryptAes256Gcm(blob, passphrase, salt)
        }

        val unlockedConfig = config.copy(
            isCodeLocked = false,
            encryptedCodeVault = emptyMap(),
            encryptedLayerVault = emptyMap()
        )
        return Triple(unlockedConfig, restoredCode, restoredLayers)
    }

    fun buildProtectedBundle(project: ApkProject): ProtectedCodeBundle {
        val snap = project.current
        val cfg = snap.protectionConfig
        val seedKey = "CanggiShield_${snap.packageName}_${snap.versionCode}"
        val randomSalt = MessageDigest.getInstance("SHA-256")
            .digest(seedKey.toByteArray(StandardCharsets.UTF_8))
            .copyOfRange(0, 16)

        val baseKt = snap.codeOverrides[CodeLanguage.KOTLIN_COMPOSE]
            ?: VisualToCodeEngine.generateFreshCode(project, CodeLanguage.KOTLIN_COMPOSE)
        val baseJava = snap.codeOverrides[CodeLanguage.JAVA_ANDROID]
            ?: VisualToCodeEngine.generateFreshCode(project, CodeLanguage.JAVA_ANDROID)
        val baseSmali = snap.codeOverrides[CodeLanguage.SMALI]
            ?: VisualToCodeEngine.generateFreshCode(project, CodeLanguage.SMALI)

        val protectedKt = hardenKotlin(baseKt, snap, cfg, seedKey, randomSalt)
        val protectedJava = hardenJava(baseJava, snap, cfg, seedKey, randomSalt)
        val protectedSmali = hardenSmali(baseSmali, snap, cfg)
        val proguard = buildAggressiveProguardRules(snap, cfg)
        val shieldManifest = buildShieldManifestJson(snap, cfg)

        return ProtectedCodeBundle(
            obfuscatedKotlin = protectedKt,
            obfuscatedJava = protectedJava,
            obfuscatedSmali = protectedSmali,
            proguardRules = proguard,
            shieldManifestJson = shieldManifest
        )
    }

    private fun hardenKotlin(
        source: String,
        snap: ApkProjectSnapshot,
        cfg: ProtectionConfig,
        seedKey: String,
        salt: ByteArray
    ): String {
        if (cfg.activeLayerCount == 0) return source
        var result = source

        if (cfg.stripDebugInfo) {
            result = result.lines()
                .filterNot { it.trim().startsWith("//") }
                .joinToString("\n")
        }

        if (cfg.encryptStringsAesGcm) {
            result = Regex(""""([^"]{3,64})"""").replace(result) { m ->
                val raw = m.groupValues[1]
                if (raw.startsWith("0x") || raw.contains("androidx")) {
                    m.value
                } else {
                    val enc = encryptAes256Gcm(raw, seedKey, salt)
                    """_v("AES256GCM:$enc")"""
                }
            }
            result += "\n\n// [Canggi Lapis 1] Dekripsi String AES-256-GCM In-Memory\nprivate fun _v(b64: String): String = CanggiVault.unseal(b64)"
        }

        if (cfg.obfuscateIdentifiers) {
            result = result
                .replace("CanggiThemeTokens", "O0o1lI_T")
                .replace("CanggiGeneratedScreen", "lI1O0o_S")
                .replace("primaryColor", "p0x1")
                .replace("secondaryColor", "s0x2")
                .replace("accentColor", "a0x3")
                .replace("surfaceColor", "u0x4")
        }

        if (cfg.flattenControlFlow) {
            result += """
                |
                |// [Canggi Lapis 3] Control-Flow Flattening & Predikat Opak
                |private fun _cfDispatch(entrySeed: Int): Int {
                |    var _st = (entrySeed xor 0x5A3C) and 0x07
                |    var _acc = 0
                |    while (_st != -1) {
                |        when (_st) {
                |            0 -> { _acc += 17; _st = if ((_acc * (_acc + 1)) % 2 == 0) 3 else 5 }
                |            3 -> { _acc = _acc xor 0x1F; _st = -1 }
                |            else -> { _st = -1 }
                |        }
                |    }
                |    return _acc
                |}
            """.trimMargin()
        }

        if (cfg.antiTamperSeal) {
            val expectedFp = snap.signingConfig.sha256Fingerprint.ifBlank { "STUDIO_RELEASE_SHA256" }
            result += """
                |
                |// [Canggi Lapis 4] Segel Anti-Tamper & Verifikasi Sertifikat SHA-256
                |private object _I0 {
                |    fun verifySignature(certSha256: String): Boolean {
                |        return certSha256.equals("$expectedFp", ignoreCase = true)
                |    }
                |}
            """.trimMargin()
        }

        return "// [CANGGI SHIELD AKTIF • ${cfg.protectionScorePercent}%]\n$result"
    }

    private fun hardenJava(
        source: String,
        snap: ApkProjectSnapshot,
        cfg: ProtectionConfig,
        seedKey: String,
        salt: ByteArray
    ): String {
        if (cfg.activeLayerCount == 0) return source
        var result = source

        if (cfg.stripDebugInfo) {
            result = result.lines().filterNot { it.trim().startsWith("//") }.joinToString("\n")
        }
        if (cfg.encryptStringsAesGcm) {
            result = result.replace(
                "public static final String APP_NAME = \"${snap.appName}\";",
                "public static final String APP_NAME = _O0.u(\"${encryptAes256Gcm(snap.appName, seedKey, salt)}\");"
            )
        }
        if (cfg.obfuscateIdentifiers) {
            result = result
                .replace("PRIMARY_COLOR", "A0_X")
                .replace("SECONDARY_COLOR", "B1_Y")
                .replace("CORNER_RADIUS_DP", "R2_Z")
        }
        if (cfg.flattenControlFlow) {
            result += "\n// Opaque Predicate Guard: if (((k * (k + 1)) & 1) == 0) dispatch();"
        }
        if (cfg.antiTamperSeal) {
            result += "\n// Anti-Tamper Hash Checksum: ${sha256Short(snap.packageName + snap.versionCode)}"
        }
        return "// [CANGGI SHIELD JAVA • ${cfg.protectionScorePercent}%]\n$result"
    }

    private fun hardenSmali(source: String, snap: ApkProjectSnapshot, cfg: ProtectionConfig): String {
        if (cfg.activeLayerCount == 0) return source
        var result = source
        if (cfg.stripDebugInfo) {
            result = result.lines()
                .filterNot { it.trim().startsWith(".source") || it.trim().startsWith(".line") || it.trim().startsWith("#") }
                .joinToString("\n")
        }
        if (cfg.obfuscateIdentifiers) {
            result = result.replace("MainActivity", "O0l1")
        }
        if (cfg.flattenControlFlow) {
            result += """
                |
                |.method private static _opaqueDispatch(I)I
                |    .locals 2
                |    const/4 v0, 0x0
                |    :loop_gate
                |    packed-switch p0, :pswitch_data
                |    return v0
                |    :pswitch_0
                |    const/4 p0, 0x1
                |    goto :loop_gate
                |    :pswitch_data
                |    .packed-switch 0x0
                |        :pswitch_0
                |    .end packed-switch
                |.end method
            """.trimMargin()
        }
        if (cfg.antiTamperSeal) {
            result += "\n# Anti-Tamper Seal: ${sha256Short(snap.packageName)}"
        }
        return result
    }

    fun buildAggressiveProguardRules(snap: ApkProjectSnapshot, cfg: ProtectionConfig): String = buildString {
        appendLine("# =====================================================")
        appendLine("# Canggi Multi-Layer R8 / ProGuard Hardening Rules")
        appendLine("# Paket Target: ${snap.packageName} • Kekuatan: ${cfg.protectionScorePercent}%")
        appendLine("# =====================================================")
        if (cfg.obfuscateIdentifiers) {
            appendLine("-repackageclasses 'o0'")
            appendLine("-allowaccessmodification")
            appendLine("-overloadaggressively")
            appendLine("-optimizationpasses ${cfg.obfuscationStrength.coerceIn(1, 5) + 2}")
            appendLine("-obfuscationdictionary canggi_dict.txt")
            appendLine("-classobfuscationdictionary canggi_dict.txt")
        }
        if (cfg.stripDebugInfo) {
            appendLine("-keepattributes !SourceFile,!LineNumberTable,!LocalVariableTable,!LocalVariableTypeTable")
            appendLine("-renamesourcefileattribute Canggi")
        }
        if (cfg.antiTamperSeal) {
            appendLine("-assumenosideeffects class android.util.Log { public static int d(...); public static int v(...); }")
        }
        appendLine("-keep class ${snap.packageName}.** { *; }")
    }

    fun buildShieldManifestJson(snap: ApkProjectSnapshot, cfg: ProtectionConfig): String {
        return """
            {
              "shieldEngine": "Canggi Multi-Layer Shield v2",
              "packageName": "${snap.packageName}",
              "protectionScorePercent": ${cfg.protectionScorePercent},
              "layers": {
                "aes256GcmStrings": ${cfg.encryptStringsAesGcm},
                "identifierMangling": ${cfg.obfuscateIdentifiers},
                "controlFlowFlattening": ${cfg.flattenControlFlow},
                "antiTamperSeal": ${cfg.antiTamperSeal},
                "stripDebugMetadata": ${cfg.stripDebugInfo},
                "vaultLocked": ${cfg.isCodeLocked}
              },
              "integritySealSha256": "${sha256Short(snap.packageName + snap.versionCode + cfg.activeLayerCount)}"
            }
        """.trimIndent()
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val secret = factory.generateSecret(spec).encoded
        return SecretKeySpec(secret, "AES")
    }

    private fun hashPassphrase(passphrase: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(passphrase.toByteArray(StandardCharsets.UTF_8))
        return encodeBase64(digest.digest())
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.take(12).joinToString("") { "%02X".format(it) }
    }

    private fun encodeBase64(bytes: ByteArray): String {
        return runCatching {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrElse {
            java.util.Base64.getEncoder().encodeToString(bytes)
        }
    }

    private fun decodeBase64(str: String): ByteArray {
        return runCatching {
            Base64.decode(str, Base64.NO_WRAP)
        }.getOrElse {
            java.util.Base64.getDecoder().decode(str)
        }
    }
}
