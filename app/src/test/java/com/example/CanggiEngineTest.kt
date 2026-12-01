package com.example

import com.example.engine.ApkInspectorEngine
import com.example.engine.AxmlBinaryParser
import com.example.engine.CodeLanguage
import com.example.engine.DexInspectorEngine
import com.example.engine.OfflineTranslatorEngine
import com.example.engine.ProjectSourceType
import com.example.engine.VisualToCodeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CanggiEngineTest {

    @Test
    fun translatorTranslatesStandardUiPhrasesAcrossLocales() {
        assertEquals("Sign In", OfflineTranslatorEngine.translateText("Masuk", "en"))
        assertEquals("保存", OfflineTranslatorEngine.translateText("Simpan", "ja"))
        assertEquals("Pengaturan", OfflineTranslatorEngine.translateText("Settings", "id"))
        assertEquals("Ajustes", OfflineTranslatorEngine.translateText("Pengaturan", "es"))
    }

    @Test
    fun blueprintProjectGeneratesStructuredLayersAndPermissions() {
        val project = ApkInspectorEngine.createBlueprintProject(
            title = "Studio Test",
            packageName = "com.canggi.testapp",
            sourceType = ProjectSourceType.BLUEPRINT_COMMERCE
        )

        assertEquals("Studio Test", project.current.appName)
        assertEquals("com.canggi.testapp", project.current.packageName)
        assertTrue(project.layers.any { it.path == "AndroidManifest.xml" })
        assertTrue(project.layers.any { it.path == "classes.dex" })
        assertTrue(project.current.strings.any { it.key == "btn_checkout" })
        assertTrue(project.current.permissions.any { it.permissionName == "android.permission.CAMERA" && it.isEnabled })
    }

    @Test
    fun axmlParserParsesManifestAttributesAndPermissions() {
        val sampleXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android"
                package="com.demo.sample"
                android:versionCode="7"
                android:versionName="2.1.0">
                <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35" />
                <uses-permission android:name="android.permission.INTERNET" />
                <application android:label="DemoApp" />
            </manifest>
        """.trimIndent().toByteArray()

        val parsed = AxmlBinaryParser.parse(sampleXml)
        assertEquals("com.demo.sample", parsed.packageName)
        assertEquals(7, parsed.versionCode)
        assertEquals("2.1.0", parsed.versionName)
        assertEquals(26, parsed.minSdk)
        assertEquals(35, parsed.targetSdk)
        assertEquals("DemoApp", parsed.appLabel)
        assertTrue(parsed.permissions.contains("android.permission.INTERNET"))
    }

    @Test
    fun visualToCodeGeneratesKotlinJavaSmaliAndSyncsEditsBack() {
        val project = ApkInspectorEngine.createBlueprintProject(
            title = "Studio Awal",
            packageName = "com.canggi.awal",
            sourceType = ProjectSourceType.BLUEPRINT_UTILITY
        )

        val kt = VisualToCodeEngine.generateFreshCode(project, CodeLanguage.KOTLIN_COMPOSE)
        val java = VisualToCodeEngine.generateFreshCode(project, CodeLanguage.JAVA_ANDROID)
        val smali = VisualToCodeEngine.generateFreshCode(project, CodeLanguage.SMALI)

        assertTrue(kt.contains("object CanggiThemeTokens"))
        assertTrue(java.contains("public class MainActivity extends AppCompatActivity"))
        assertTrue(smali.contains(".class public Lcom/canggi/awal/MainActivity;"))

        val editedKt = kt
            .replace("""appName = "Studio Awal"""", """appName = "Studio Pro"""")
            .replace("cornerRadiusDp = 16.dp", "cornerRadiusDp = 24.dp")
        val synced = VisualToCodeEngine.parseCodeBackToVisual(editedKt, project.current)

        assertEquals("Studio Pro", synced.appName)
        assertEquals(24f, synced.cornerRadiusDp)
    }

    @Test
    fun dexInspectorParsesMinimalDexHeader() {
        val buf = ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("dex\n039\u0000".toByteArray())
        buf.putInt(32, 128)
        buf.putInt(56, 42)
        buf.putInt(64, 15)
        buf.putInt(88, 120)
        buf.putInt(96, 8)

        val summary = DexInspectorEngine.parseDexHeader("classes.dex", buf.array())
        assertNotNull(summary)
        assertEquals("039", summary!!.version)
        assertEquals(42, summary.stringCount)
        assertEquals(15, summary.typeCount)
        assertEquals(120, summary.methodCount)
        assertEquals(8, summary.classCount)
    }

    @Test
    fun parseUiNodesFromCodeExtractsComposeXmlAndSmaliWidgets() {
        val composeCode = """
            Text("Dasbor Utama", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = "", onValueChange = {}, label = { Text("Cari Produk") })
            Switch(checked = true, onCheckedChange = {})
            Button(onClick = {}) { Text("Bayar Sekarang") }
        """.trimIndent()
        val composeNodes = VisualToCodeEngine.parseUiNodesFromCode(composeCode, CodeLanguage.KOTLIN_COMPOSE)
        assertTrue(composeNodes.any { it.type == com.example.engine.UiNodeType.HEADING && it.label == "Dasbor Utama" })
        assertTrue(composeNodes.any { it.type == com.example.engine.UiNodeType.INPUT && it.label == "Cari Produk" })
        assertTrue(composeNodes.any { it.type == com.example.engine.UiNodeType.SWITCH })
        assertTrue(composeNodes.any { it.type == com.example.engine.UiNodeType.BUTTON && it.label == "Bayar Sekarang" })

        val xmlCode = """
            <LinearLayout>
                <TextView android:text="Judul XML" />
                <EditText android:hint="Masukkan Email" />
                <Button android:text="Masuk" />
            </LinearLayout>
        """.trimIndent()
        val xmlNodes = VisualToCodeEngine.parseUiNodesFromCode(xmlCode, CodeLanguage.XML_LAYOUT)
        assertEquals(3, xmlNodes.size)
        assertEquals(com.example.engine.UiNodeType.HEADING, xmlNodes[0].type)
        assertEquals(com.example.engine.UiNodeType.INPUT, xmlNodes[1].type)
        assertEquals(com.example.engine.UiNodeType.BUTTON, xmlNodes[2].type)

        val smaliCode = """
            const-string v0, "App Canggi"
            const-string v1, "Aktifkan"
        """.trimIndent()
        val smaliNodes = VisualToCodeEngine.parseUiNodesFromCode(smaliCode, CodeLanguage.SMALI)
        assertEquals(2, smaliNodes.size)
        assertEquals("App Canggi", smaliNodes[0].label)
        assertEquals(com.example.engine.UiNodeType.BUTTON, smaliNodes[1].type)
    }

    @Test
    fun buttonSnippetIncludesActionTargetAndCodeExplainerAnalyzesManifestAndShield() {
        val btnCode = VisualToCodeEngine.buildButtonSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Checkout",
            actionType = com.example.engine.ButtonActionType.NAVIGATE_SCREEN,
            target = "PaymentScreen"
        )
        val parsedBtns = VisualToCodeEngine.parseUiNodesFromCode(btnCode, CodeLanguage.KOTLIN_COMPOSE)
        assertEquals(1, parsedBtns.size)
        assertEquals("Checkout", parsedBtns[0].label)
        assertEquals(com.example.engine.ButtonActionType.NAVIGATE_SCREEN, parsedBtns[0].actionType)
        assertEquals("PaymentScreen", parsedBtns[0].actionTarget)

        val project = ApkInspectorEngine.createBlueprintProject(
            title = "ShieldDemo",
            packageName = "com.canggi.shield",
            sourceType = ProjectSourceType.BLUEPRINT_COMMERCE
        )
        val manifestLayer = project.layers.first { it.path == "AndroidManifest.xml" }
        val explanation = com.example.engine.CodeExplainerEngine.explainLayer(manifestLayer, project)
        assertTrue(explanation.title.contains("Manifest"))
        assertTrue(explanation.detectedSymbols.any { it.contains("com.canggi.shield") })

        val lockedCfg = com.example.engine.CodeProtectionEngine.lockCodeVault(
            passphrase = "rahasia123",
            project = project,
            currentConfig = project.current.protectionConfig.copy(
                encryptStringsAesGcm = true,
                obfuscateIdentifiers = true,
                flattenControlFlow = true,
                antiTamperSeal = true,
                stripDebugInfo = true
            )
        )
        assertTrue(lockedCfg.isCodeLocked)
        assertTrue(lockedCfg.encryptedCodeVault.containsKey(CodeLanguage.KOTLIN_COMPOSE))

        val (_, restoredCode, _) = com.example.engine.CodeProtectionEngine.unlockCodeVault("rahasia123", lockedCfg)
        assertTrue(restoredCode[CodeLanguage.KOTLIN_COMPOSE].orEmpty().contains("ShieldDemo"))
    }

    @Test
    fun postGetPopupButtonAndInputRoleParsingWorksAcrossLanguages() {
        val postBtn = VisualToCodeEngine.buildButtonSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Bayar POS",
            actionType = com.example.engine.ButtonActionType.HTTP_POST,
            target = "https://api.toko.id/pos",
            payload = """{"total":50000}"""
        )
        val popupBtn = VisualToCodeEngine.buildButtonSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Hapus Item",
            actionType = com.example.engine.ButtonActionType.POPUP_DIALOG,
            target = "Konfirmasi",
            payload = "Hapus barang ini?"
        )
        val searchInput = VisualToCodeEngine.buildInputSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Cari Barang",
            inputRole = com.example.engine.InputFieldRole.SEARCH_GET,
            actionType = com.example.engine.ButtonActionType.HTTP_GET,
            target = "https://api.toko.id/search?q="
        )

        val nodes = VisualToCodeEngine.parseUiNodesFromCode(
            listOf(postBtn, popupBtn, searchInput).joinToString("\n"),
            CodeLanguage.KOTLIN_COMPOSE
        )
        assertEquals(3, nodes.size)
        assertEquals(com.example.engine.ButtonActionType.HTTP_POST, nodes[0].actionType)
        assertEquals("https://api.toko.id/pos", nodes[0].actionTarget)
        assertEquals("""{"total":50000}""", nodes[0].actionPayload)

        assertEquals(com.example.engine.ButtonActionType.POPUP_DIALOG, nodes[1].actionType)
        assertEquals("Konfirmasi", nodes[1].actionTarget)
        assertEquals("Hapus barang ini?", nodes[1].actionPayload)

        assertEquals(com.example.engine.UiNodeType.INPUT, nodes[2].type)
        assertEquals(com.example.engine.InputFieldRole.SEARCH_GET, nodes[2].inputRole)
        assertEquals(com.example.engine.ButtonActionType.HTTP_GET, nodes[2].actionType)

        val xmlInput = VisualToCodeEngine.buildInputSnippet(
            language = CodeLanguage.XML_LAYOUT,
            label = "PIN Kasir",
            inputRole = com.example.engine.InputFieldRole.PASSWORD_PIN,
            actionType = com.example.engine.ButtonActionType.HTTP_POST,
            target = "https://api.toko.id/pin"
        )
        val xmlNodes = VisualToCodeEngine.parseUiNodesFromCode(xmlInput, CodeLanguage.XML_LAYOUT)
        assertEquals(1, xmlNodes.size)
        assertEquals(com.example.engine.InputFieldRole.PASSWORD_PIN, xmlNodes[0].inputRole)
        assertEquals(com.example.engine.ButtonActionType.HTTP_POST, xmlNodes[0].actionType)
    }

    @Test
    fun overlayPlayStopRemoteAndPhotoVideoUploadCodeSyncAndSerialization() {
        val overlayBtn = VisualToCodeEngine.buildButtonSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Aktifkan Overlay",
            actionType = com.example.engine.ButtonActionType.TOGGLE_OVERLAY,
            target = "280x160dp"
        )
        val playStopBtn = VisualToCodeEngine.buildButtonSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Play/Stop",
            actionType = com.example.engine.ButtonActionType.OVERLAY_PLAY_STOP,
            target = "PlayerWidget"
        )
        val remoteBtn = VisualToCodeEngine.buildButtonSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Remote TV",
            actionType = com.example.engine.ButtonActionType.OVERLAY_REMOTE,
            target = "DPAD_CONTROL"
        )
        val videoInput = VisualToCodeEngine.buildInputSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Pilih Video Produk",
            inputRole = com.example.engine.InputFieldRole.UPLOAD_VIDEO,
            actionType = com.example.engine.ButtonActionType.UPLOAD_MEDIA,
            target = "https://api.toko.id/upload"
        )

        val nodes = VisualToCodeEngine.parseUiNodesFromCode(
            listOf(overlayBtn, playStopBtn, remoteBtn, videoInput).joinToString("\n"),
            CodeLanguage.KOTLIN_COMPOSE
        )
        assertEquals(4, nodes.size)
        assertEquals(com.example.engine.ButtonActionType.TOGGLE_OVERLAY, nodes[0].actionType)
        assertEquals(com.example.engine.ButtonActionType.OVERLAY_PLAY_STOP, nodes[1].actionType)
        assertEquals(com.example.engine.ButtonActionType.OVERLAY_REMOTE, nodes[2].actionType)
        assertEquals(com.example.engine.UiNodeType.INPUT, nodes[3].type)
        assertEquals(com.example.engine.InputFieldRole.UPLOAD_VIDEO, nodes[3].inputRole)
        assertEquals(com.example.engine.ButtonActionType.UPLOAD_MEDIA, nodes[3].actionType)

        val smaliRemote = VisualToCodeEngine.buildButtonSnippet(
            language = CodeLanguage.SMALI,
            label = "Remote Overlay",
            actionType = com.example.engine.ButtonActionType.OVERLAY_REMOTE,
            target = "DPAD_CONTROL"
        )
        val smaliNodes = VisualToCodeEngine.parseUiNodesFromCode(smaliRemote, CodeLanguage.SMALI)
        assertEquals(1, smaliNodes.size)
        assertEquals(com.example.engine.ButtonActionType.OVERLAY_REMOTE, smaliNodes[0].actionType)

        val xmlUpload = VisualToCodeEngine.buildInputSnippet(
            language = CodeLanguage.XML_LAYOUT,
            label = "Unggah Foto & Video",
            inputRole = com.example.engine.InputFieldRole.UPLOAD_MEDIA_ALL,
            actionType = com.example.engine.ButtonActionType.UPLOAD_MEDIA,
            target = "https://api.toko.id/media"
        )
        val xmlUploadNodes = VisualToCodeEngine.parseUiNodesFromCode(xmlUpload, CodeLanguage.XML_LAYOUT)
        assertEquals(1, xmlUploadNodes.size)
        assertEquals(com.example.engine.InputFieldRole.UPLOAD_MEDIA_ALL, xmlUploadNodes[0].inputRole)
        assertEquals(com.example.engine.ButtonActionType.UPLOAD_MEDIA, xmlUploadNodes[0].actionType)

        val customized = com.example.engine.OverlayConfig(
            enabled = true,
            controlMode = com.example.engine.OverlayControlMode.REMOTE_DPAD,
            widthDp = 292f,
            heightDp = 178f,
            opacity = 0.85f,
            cornerRadiusDp = 24f,
            isPlaying = true,
            activeRemoteKey = "OK"
        )
        assertTrue(customized.enabled)
        assertEquals(com.example.engine.OverlayControlMode.REMOTE_DPAD, customized.controlMode)
        assertEquals(292f, customized.widthDp)
        assertEquals("OK", customized.activeRemoteKey)
    }

    @Test
    fun multiActionButtonChainAndVisualNodeEditReplaceWorkAcrossLanguages() {
        val actions = listOf(
            com.example.engine.ButtonActionStep(
                com.example.engine.ButtonActionType.HTTP_POST,
                "https://api.toko.id/order",
                """{"qty":2}"""
            ),
            com.example.engine.ButtonActionStep(
                com.example.engine.ButtonActionType.SHOW_MESSAGE,
                "Pesanan terkirim!",
                ""
            ),
            com.example.engine.ButtonActionStep(
                com.example.engine.ButtonActionType.NAVIGATE_SCREEN,
                "ResiScreen",
                ""
            )
        )
        val ktSnippet = VisualToCodeEngine.buildButtonSnippetForActions(
            language = CodeLanguage.KOTLIN_COMPOSE,
            label = "Kirim & Pindah",
            actions = actions
        )
        val parsedKt = VisualToCodeEngine.parseUiNodesFromCode(ktSnippet, CodeLanguage.KOTLIN_COMPOSE)
        assertEquals(1, parsedKt.size)
        assertEquals(3, parsedKt[0].allActions.size)
        assertEquals(com.example.engine.ButtonActionType.HTTP_POST, parsedKt[0].allActions[0].actionType)
        assertEquals(com.example.engine.ButtonActionType.SHOW_MESSAGE, parsedKt[0].allActions[1].actionType)
        assertEquals(com.example.engine.ButtonActionType.NAVIGATE_SCREEN, parsedKt[0].allActions[2].actionType)

        // Replace clicked visual node in multi-line Kotlin code
        val updatedKt = VisualToCodeEngine.replaceUiNodeInCode(
            code = ktSnippet,
            node = parsedKt[0],
            newSnippet = VisualToCodeEngine.buildButtonSnippetForActions(
                language = CodeLanguage.KOTLIN_COMPOSE,
                label = "Selesai",
                actions = listOf(
                    com.example.engine.ButtonActionStep(com.example.engine.ButtonActionType.OVERLAY_AUTO_MACRO, "3s", "AutoTapScroll"),
                    com.example.engine.ButtonActionStep(com.example.engine.ButtonActionType.OVERLAY_QUICK_API, "https://api.toko.id/ping", "")
                )
            )
        )
        val reParsed = VisualToCodeEngine.parseUiNodesFromCode(updatedKt, CodeLanguage.KOTLIN_COMPOSE)
        assertEquals(1, reParsed.size)
        assertEquals("Selesai", reParsed[0].label)
        assertEquals(2, reParsed[0].allActions.size)
        assertEquals(com.example.engine.ButtonActionType.OVERLAY_AUTO_MACRO, reParsed[0].allActions[0].actionType)
        assertEquals(com.example.engine.ButtonActionType.OVERLAY_QUICK_API, reParsed[0].allActions[1].actionType)

        // Test XML & Smali multi-action chains
        val xmlSnippet = VisualToCodeEngine.buildButtonSnippetForActions(
            language = CodeLanguage.XML_LAYOUT,
            label = "Multi XML",
            actions = actions
        )
        val xmlNodes = VisualToCodeEngine.parseUiNodesFromCode(xmlSnippet, CodeLanguage.XML_LAYOUT)
        assertEquals(1, xmlNodes.size)
        assertEquals(3, xmlNodes[0].allActions.size)

        val smaliSnippet = VisualToCodeEngine.buildButtonSnippetForActions(
            language = CodeLanguage.SMALI,
            label = "Multi Smali",
            actions = actions
        )
        val smaliNodes = VisualToCodeEngine.parseUiNodesFromCode(smaliSnippet, CodeLanguage.SMALI)
        assertEquals(1, smaliNodes.size)
        assertEquals(3, smaliNodes[0].allActions.size)

        // Test node deletion
        val deleted = VisualToCodeEngine.deleteUiNodeInCode(updatedKt, reParsed[0])
        assertTrue(VisualToCodeEngine.parseUiNodesFromCode(deleted, CodeLanguage.KOTLIN_COMPOSE).isEmpty())
    }

    @Test
    fun dexSmaliEditorAndStringColorReturnRulesWorkAcrossLanguages() {
        val project = ApkInspectorEngine.createBlueprintProject(
            title = "Kasir Overlay",
            packageName = "com.canggi.kasir",
            sourceType = ProjectSourceType.BLUEPRINT_COMMERCE
        )

        val generatedDexSmali = DexInspectorEngine.buildEditableDexSmali("classes.dex", null, project)
        assertTrue(generatedDexSmali.contains(".class public Lcom/canggi/kasir/MainActivity;"))
        assertTrue(generatedDexSmali.contains("return-void"))
        val dexNodes = VisualToCodeEngine.parseUiNodesFromCode(generatedDexSmali, CodeLanguage.SMALI)
        assertTrue(dexNodes.isNotEmpty())

        val overriddenProj = project.copy(
            current = project.current.copy(
                modifiedFileOverrides = mapOf("classes.dex" to ".class public Lcom/custom/Edited;\nconst-string v0, \"Tersimpan\"")
            )
        )
        val overriddenDex = DexInspectorEngine.buildEditableDexSmali("classes.dex", generatedDexSmali, overriddenProj)
        assertTrue(overriddenDex.contains("Tersimpan"))

        val strSmali = VisualToCodeEngine.buildStringRuleSnippet(
            language = CodeLanguage.SMALI,
            keyOrReg = "v5",
            value = "https://api.kasir.id/v2",
            ruleType = com.example.engine.StringRuleType.API_ENDPOINT,
            boundAction = com.example.engine.ButtonActionStep(
                com.example.engine.ButtonActionType.HTTP_POST,
                "https://api.kasir.id/v2",
                """{"ping":true}"""
            ),
            protectFlag = true
        )
        assertTrue(strSmali.contains("const-string v5"))
        assertTrue(strSmali.contains("rule:API_ENDPOINT"))
        assertTrue(strSmali.contains("[PROTECTED_AES]"))

        val strKotlin = VisualToCodeEngine.buildStringRuleSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            keyOrReg = "msg_sukses",
            value = "Transaksi Berhasil",
            ruleType = com.example.engine.StringRuleType.TOAST_MESSAGE,
            boundAction = com.example.engine.ButtonActionStep(
                com.example.engine.ButtonActionType.SHOW_MESSAGE,
                "Transaksi Berhasil"
            ),
            protectFlag = false
        )
        assertTrue(strKotlin.contains("val msg_sukses ="))
        assertTrue(strKotlin.contains("showToast(\"Transaksi Berhasil\")"))

        val colorKotlin = VisualToCodeEngine.buildColorRuleSnippet(
            language = CodeLanguage.KOTLIN_COMPOSE,
            keyOrReg = "overlayBg",
            hexColor = "#FF10B981",
            targetRule = com.example.engine.ColorRuleTarget.OVERLAY_WIDGET,
            boundAction = com.example.engine.ButtonActionStep(
                com.example.engine.ButtonActionType.TOGGLE_OVERLAY,
                "224x148dp"
            )
        )
        assertTrue(colorKotlin.contains("Color(0xFF10B981)"))
        assertTrue(colorKotlin.contains("target:OVERLAY_WIDGET"))
        assertTrue(colorKotlin.contains("overlay:224x148dp"))

        val returnSmali = VisualToCodeEngine.buildReturnRuleSnippet(
            language = CodeLanguage.SMALI,
            methodName = "isPremiumUser",
            returnType = com.example.engine.ReturnRuleType.RETURN_TRUE,
            returnValue = "",
            conditionRule = "Saat Klik",
            preReturnAction = com.example.engine.ButtonActionStep(
                com.example.engine.ButtonActionType.NAVIGATE_SCREEN,
                "VipScreen"
            )
        )
        assertTrue(returnSmali.contains("const/4 v0, 0x1"))
        assertTrue(returnSmali.contains("return v0"))
        assertTrue(returnSmali.contains("redirect:VipScreen"))
    }
}
