package com.example.data

import com.example.engine.ApkLayerEntry
import com.example.engine.ApkPermissionItem
import com.example.engine.ApkProject
import com.example.engine.ApkProjectSnapshot
import com.example.engine.ApkStringEntry
import com.example.engine.CodeLanguage
import com.example.engine.IconMaskShape
import com.example.engine.IconOverlayBadge
import com.example.engine.LayerCategory
import com.example.engine.OverlayConfig
import com.example.engine.OverlayControlMode
import com.example.engine.PermissionRisk
import com.example.engine.ProjectSourceType
import com.example.engine.ProtectionConfig
import com.example.engine.SigningAlgorithm
import com.example.engine.SigningConfig
import com.example.engine.SigningMode
import org.json.JSONArray
import org.json.JSONObject

object ProjectSerializer {

    fun toJson(project: ApkProject): String {
        val root = JSONObject()
        root.put("id", project.id)
        root.put("sourceType", project.sourceType.name)
        root.put("sourceUri", project.sourceUri ?: JSONObject.NULL)
        root.put("totalSizeBytes", project.totalSizeBytes)
        root.put("originalAppName", project.originalAppName)
        root.put("originalPackageName", project.originalPackageName)
        root.put("originalVersionName", project.originalVersionName)
        root.put("originalVersionCode", project.originalVersionCode)
        root.put("originalMinSdk", project.originalMinSdk)
        root.put("originalTargetSdk", project.originalTargetSdk)
        root.put("originalPrimaryColor", project.originalPrimaryColor)
        root.put("originalSecondaryColor", project.originalSecondaryColor)
        root.put("originalIconPath", project.originalIconPath ?: JSONObject.NULL)
        root.put("decodedManifestXml", project.decodedManifestXml)
        root.put("updatedAt", project.updatedAt)

        val layersArr = JSONArray()
        project.layers.forEach { layer ->
            layersArr.put(JSONObject().apply {
                put("path", layer.path)
                put("category", layer.category.name)
                put("compressedSize", layer.compressedSize)
                put("uncompressedSize", layer.uncompressedSize)
                put("isModified", layer.isModified)
                put("isVisible", layer.isVisible)
                put("previewContent", layer.previewContent ?: JSONObject.NULL)
                put("isImage", layer.isImage)
            })
        }
        root.put("layers", layersArr)
        root.put("current", snapshotToJson(project.current))
        return root.toString()
    }

    fun fromJson(json: String): ApkProject {
        val root = JSONObject(json)
        val layersArr = root.getJSONArray("layers")
        val layers = buildList {
            for (i in 0 until layersArr.length()) {
                val obj = layersArr.getJSONObject(i)
                add(
                    ApkLayerEntry(
                        path = obj.getString("path"),
                        category = LayerCategory.valueOf(obj.getString("category")),
                        compressedSize = obj.getLong("compressedSize"),
                        uncompressedSize = obj.getLong("uncompressedSize"),
                        isModified = obj.optBoolean("isModified", false),
                        isVisible = obj.optBoolean("isVisible", true),
                        previewContent = if (obj.isNull("previewContent")) null else obj.getString("previewContent"),
                        isImage = obj.optBoolean("isImage", false)
                    )
                )
            }
        }
        return ApkProject(
            id = root.getString("id"),
            sourceType = ProjectSourceType.valueOf(root.getString("sourceType")),
            sourceUri = if (root.isNull("sourceUri")) null else root.getString("sourceUri"),
            totalSizeBytes = root.getLong("totalSizeBytes"),
            originalAppName = root.getString("originalAppName"),
            originalPackageName = root.getString("originalPackageName"),
            originalVersionName = root.getString("originalVersionName"),
            originalVersionCode = root.getInt("originalVersionCode"),
            originalMinSdk = root.getInt("originalMinSdk"),
            originalTargetSdk = root.getInt("originalTargetSdk"),
            originalPrimaryColor = root.getLong("originalPrimaryColor"),
            originalSecondaryColor = root.getLong("originalSecondaryColor"),
            originalIconPath = if (root.isNull("originalIconPath")) null else root.getString("originalIconPath"),
            decodedManifestXml = root.getString("decodedManifestXml"),
            layers = layers,
            current = snapshotFromJson(root.getJSONObject("current")),
            updatedAt = root.getLong("updatedAt")
        )
    }

    private fun snapshotToJson(snap: ApkProjectSnapshot): JSONObject {
        val obj = JSONObject()
        obj.put("appName", snap.appName)
        obj.put("packageName", snap.packageName)
        obj.put("versionName", snap.versionName)
        obj.put("versionCode", snap.versionCode)
        obj.put("minSdk", snap.minSdk)
        obj.put("targetSdk", snap.targetSdk)
        obj.put("primaryColor", snap.primaryColor)
        obj.put("secondaryColor", snap.secondaryColor)
        obj.put("accentColor", snap.accentColor)
        obj.put("surfaceColor", snap.surfaceColor)
        obj.put("hueShift", snap.hueShift.toDouble())
        obj.put("saturation", snap.saturation.toDouble())
        obj.put("cornerRadiusDp", snap.cornerRadiusDp.toDouble())
        obj.put("iconMaskShape", snap.iconMaskShape.name)
        obj.put("iconScale", snap.iconScale.toDouble())
        obj.put("iconPaddingDp", snap.iconPaddingDp.toDouble())
        obj.put("iconBgColor", snap.iconBgColor)
        obj.put("iconBadge", snap.iconBadge.name)
        obj.put("customIconPath", snap.customIconPath ?: JSONObject.NULL)
        obj.put("targetLocale", snap.targetLocale)

        val strArr = JSONArray()
        snap.strings.forEach { s ->
            strArr.put(JSONObject().apply {
                put("key", s.key)
                put("originalValue", s.originalValue)
                put("translatedValue", s.translatedValue)
                put("category", s.category)
            })
        }
        obj.put("strings", strArr)

        val permArr = JSONArray()
        snap.permissions.forEach { p ->
            permArr.put(JSONObject().apply {
                put("permissionName", p.permissionName)
                put("shortTitle", p.shortTitle)
                put("description", p.description)
                put("risk", p.risk.name)
                put("isEnabled", p.isEnabled)
            })
        }
        obj.put("permissions", permArr)

        val overridesObj = JSONObject()
        snap.modifiedFileOverrides.forEach { (k, v) -> overridesObj.put(k, v) }
        obj.put("modifiedFileOverrides", overridesObj)

        val s = snap.signingConfig
        obj.put("signingConfig", JSONObject().apply {
            put("enabled", s.enabled)
            put("mode", s.mode.name)
            put("algorithm", s.algorithm.name)
            put("keyAlias", s.keyAlias)
            put("commonName", s.commonName)
            put("organization", s.organization)
            put("countryCode", s.countryCode)
            put("validityYears", s.validityYears)
            put("v1JarSigning", s.v1JarSigning)
            put("v2SchemeEnabled", s.v2SchemeEnabled)
            put("v3SchemeEnabled", s.v3SchemeEnabled)
            put("sha256Fingerprint", s.sha256Fingerprint)
            put("sha1Fingerprint", s.sha1Fingerprint)
            put("privateKeyPath", s.privateKeyPath ?: JSONObject.NULL)
            put("importedKeystoreLabel", s.importedKeystoreLabel ?: JSONObject.NULL)
        })

        val codeObj = JSONObject()
        snap.codeOverrides.forEach { (lang, code) -> codeObj.put(lang.name, code) }
        obj.put("codeOverrides", codeObj)

        val p = snap.protectionConfig
        obj.put("protectionConfig", JSONObject().apply {
            put("encryptStringsAesGcm", p.encryptStringsAesGcm)
            put("obfuscateIdentifiers", p.obfuscateIdentifiers)
            put("flattenControlFlow", p.flattenControlFlow)
            put("antiTamperSeal", p.antiTamperSeal)
            put("stripDebugInfo", p.stripDebugInfo)
            put("obfuscationStrength", p.obfuscationStrength)
            put("isCodeLocked", p.isCodeLocked)
            put("vaultSaltB64", p.vaultSaltB64)
            put("vaultHashB64", p.vaultHashB64)
            put("lastProtectedAt", p.lastProtectedAt)
            put("encryptedCodeVault", JSONObject().apply {
                p.encryptedCodeVault.forEach { (lang, blob) -> put(lang.name, blob) }
            })
            put("encryptedLayerVault", JSONObject().apply {
                p.encryptedLayerVault.forEach { (path, blob) -> put(path, blob) }
            })
        })

        val ov = snap.overlayConfig
        obj.put("overlayConfig", JSONObject().apply {
            put("enabled", ov.enabled)
            put("controlMode", ov.controlMode.name)
            put("widthDp", ov.widthDp.toDouble())
            put("heightDp", ov.heightDp.toDouble())
            put("opacity", ov.opacity.toDouble())
            put("cornerRadiusDp", ov.cornerRadiusDp.toDouble())
            put("isPlaying", ov.isPlaying)
            put("activeRemoteKey", ov.activeRemoteKey)
            put("macroIntervalSec", ov.macroIntervalSec)
            put("macroRunning", ov.macroRunning)
            put("macroCycleCount", ov.macroCycleCount)
            put("quickApiUrl", ov.quickApiUrl)
            put("noteText", ov.noteText)
        })
        return obj
    }

    private fun snapshotFromJson(obj: JSONObject): ApkProjectSnapshot {
        val strArr = obj.getJSONArray("strings")
        val strings = buildList {
            for (i in 0 until strArr.length()) {
                val s = strArr.getJSONObject(i)
                add(
                    ApkStringEntry(
                        key = s.getString("key"),
                        originalValue = s.getString("originalValue"),
                        translatedValue = s.getString("translatedValue"),
                        category = s.optString("category", "Antarmuka")
                    )
                )
            }
        }

        val permArr = obj.getJSONArray("permissions")
        val permissions = buildList {
            for (i in 0 until permArr.length()) {
                val p = permArr.getJSONObject(i)
                add(
                    ApkPermissionItem(
                        permissionName = p.getString("permissionName"),
                        shortTitle = p.getString("shortTitle"),
                        description = p.getString("description"),
                        risk = PermissionRisk.valueOf(p.getString("risk")),
                        isEnabled = p.getBoolean("isEnabled")
                    )
                )
            }
        }

        val overridesObj = obj.optJSONObject("modifiedFileOverrides") ?: JSONObject()
        val overrides = LinkedHashMap<String, String>()
        overridesObj.keys().forEach { key ->
            overrides[key] = overridesObj.getString(key)
        }

        val signObj = obj.optJSONObject("signingConfig")
        val signingConfig = if (signObj != null) {
            SigningConfig(
                enabled = signObj.optBoolean("enabled", true),
                mode = runCatching { SigningMode.valueOf(signObj.optString("mode")) }.getOrDefault(SigningMode.STUDIO_DEBUG),
                algorithm = runCatching { SigningAlgorithm.valueOf(signObj.optString("algorithm")) }.getOrDefault(SigningAlgorithm.RSA_2048),
                keyAlias = signObj.optString("keyAlias", "canggi_release"),
                commonName = signObj.optString("commonName", "Canggi Studio Developer"),
                organization = signObj.optString("organization", "Canggi Labs"),
                countryCode = signObj.optString("countryCode", "ID"),
                validityYears = signObj.optInt("validityYears", 25),
                v1JarSigning = signObj.optBoolean("v1JarSigning", true),
                v2SchemeEnabled = signObj.optBoolean("v2SchemeEnabled", true),
                v3SchemeEnabled = signObj.optBoolean("v3SchemeEnabled", true),
                sha256Fingerprint = signObj.optString("sha256Fingerprint", ""),
                sha1Fingerprint = signObj.optString("sha1Fingerprint", ""),
                privateKeyPath = if (signObj.isNull("privateKeyPath")) null else signObj.optString("privateKeyPath"),
                importedKeystoreLabel = if (signObj.isNull("importedKeystoreLabel")) null else signObj.optString("importedKeystoreLabel")
            )
        } else {
            SigningConfig()
        }

        val codeObj = obj.optJSONObject("codeOverrides") ?: JSONObject()
        val codeOverrides = LinkedHashMap<CodeLanguage, String>()
        codeObj.keys().forEach { langKey ->
            runCatching { CodeLanguage.valueOf(langKey) }.getOrNull()?.let { lang ->
                codeOverrides[lang] = codeObj.getString(langKey)
            }
        }

        val protObj = obj.optJSONObject("protectionConfig")
        val protectionConfig = if (protObj != null) {
            val codeVaultObj = protObj.optJSONObject("encryptedCodeVault") ?: JSONObject()
            val codeVault = LinkedHashMap<CodeLanguage, String>()
            codeVaultObj.keys().forEach { langKey ->
                runCatching { CodeLanguage.valueOf(langKey) }.getOrNull()?.let { lang ->
                    codeVault[lang] = codeVaultObj.getString(langKey)
                }
            }
            val layerVaultObj = protObj.optJSONObject("encryptedLayerVault") ?: JSONObject()
            val layerVault = LinkedHashMap<String, String>()
            layerVaultObj.keys().forEach { path ->
                layerVault[path] = layerVaultObj.getString(path)
            }
            ProtectionConfig(
                encryptStringsAesGcm = protObj.optBoolean("encryptStringsAesGcm", false),
                obfuscateIdentifiers = protObj.optBoolean("obfuscateIdentifiers", false),
                flattenControlFlow = protObj.optBoolean("flattenControlFlow", false),
                antiTamperSeal = protObj.optBoolean("antiTamperSeal", false),
                stripDebugInfo = protObj.optBoolean("stripDebugInfo", false),
                obfuscationStrength = protObj.optInt("obfuscationStrength", 3),
                isCodeLocked = protObj.optBoolean("isCodeLocked", false),
                vaultSaltB64 = protObj.optString("vaultSaltB64", ""),
                vaultHashB64 = protObj.optString("vaultHashB64", ""),
                encryptedCodeVault = codeVault,
                encryptedLayerVault = layerVault,
                lastProtectedAt = protObj.optLong("lastProtectedAt", 0L)
            )
        } else {
            ProtectionConfig()
        }

        val ovObj = obj.optJSONObject("overlayConfig")
        val overlayConfig = if (ovObj != null) {
            OverlayConfig(
                enabled = ovObj.optBoolean("enabled", false),
                controlMode = runCatching { OverlayControlMode.valueOf(ovObj.optString("controlMode")) }
                    .getOrDefault(OverlayControlMode.PLAY_STOP),
                widthDp = ovObj.optDouble("widthDp", 224.0).toFloat(),
                heightDp = ovObj.optDouble("heightDp", 148.0).toFloat(),
                opacity = ovObj.optDouble("opacity", 0.94).toFloat(),
                cornerRadiusDp = ovObj.optDouble("cornerRadiusDp", 18.0).toFloat(),
                isPlaying = ovObj.optBoolean("isPlaying", false),
                activeRemoteKey = ovObj.optString("activeRemoteKey", "SIAP"),
                macroIntervalSec = ovObj.optInt("macroIntervalSec", 2),
                macroRunning = ovObj.optBoolean("macroRunning", false),
                macroCycleCount = ovObj.optInt("macroCycleCount", 0),
                quickApiUrl = ovObj.optString("quickApiUrl", "https://api.example.com/pos/ping"),
                noteText = ovObj.optString("noteText", "Catatan cepat overlay aktif...")
            )
        } else {
            OverlayConfig()
        }

        return ApkProjectSnapshot(
            appName = obj.getString("appName"),
            packageName = obj.getString("packageName"),
            versionName = obj.getString("versionName"),
            versionCode = obj.getInt("versionCode"),
            minSdk = obj.getInt("minSdk"),
            targetSdk = obj.getInt("targetSdk"),
            primaryColor = obj.getLong("primaryColor"),
            secondaryColor = obj.getLong("secondaryColor"),
            accentColor = obj.getLong("accentColor"),
            surfaceColor = obj.getLong("surfaceColor"),
            hueShift = obj.getDouble("hueShift").toFloat(),
            saturation = obj.getDouble("saturation").toFloat(),
            cornerRadiusDp = obj.getDouble("cornerRadiusDp").toFloat(),
            iconMaskShape = IconMaskShape.valueOf(obj.getString("iconMaskShape")),
            iconScale = obj.getDouble("iconScale").toFloat(),
            iconPaddingDp = obj.getDouble("iconPaddingDp").toFloat(),
            iconBgColor = obj.getLong("iconBgColor"),
            iconBadge = IconOverlayBadge.valueOf(obj.getString("iconBadge")),
            customIconPath = if (obj.isNull("customIconPath")) null else obj.getString("customIconPath"),
            targetLocale = obj.getString("targetLocale"),
            strings = strings,
            permissions = permissions,
            modifiedFileOverrides = overrides,
            signingConfig = signingConfig,
            codeOverrides = codeOverrides,
            protectionConfig = protectionConfig,
            overlayConfig = overlayConfig
        )
    }
}
