package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

data class ParsedManifestInfo(
    val packageName: String?,
    val versionName: String?,
    val versionCode: Int?,
    val minSdk: Int?,
    val targetSdk: Int?,
    val appLabel: String?,
    val permissions: List<String>,
    val xmlText: String
)

/**
 * Decodes Android Binary XML (AXML, chunk type 0x00080003) from compiled APKs
 * into readable XML and structured manifest fields, with plain-text XML fallback.
 */
object AxmlBinaryParser {

    private const val CHUNK_AXML_FILE = 0x00080003
    private const val CHUNK_STRING_POOL = 0x001C0001
    private const val CHUNK_RESOURCE_IDS = 0x00080180
    private const val CHUNK_START_NAMESPACE = 0x00100100
    private const val CHUNK_END_NAMESPACE = 0x00100101
    private const val CHUNK_START_TAG = 0x00100102
    private const val CHUNK_END_TAG = 0x00100103
    private const val CHUNK_TEXT = 0x00100104

    fun parse(bytes: ByteArray): ParsedManifestInfo {
        if (bytes.size < 8) {
            return ParsedManifestInfo(null, null, null, null, null, null, emptyList(), "")
        }

        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val firstChunk = buffer.getInt(0)
        if (firstChunk != CHUNK_AXML_FILE) {
            val text = bytes.toString(StandardCharsets.UTF_8)
            return parsePlainTextXml(text)
        }

        return try {
            decodeBinaryAxml(bytes)
        } catch (_: Exception) {
            ParsedManifestInfo(
                packageName = null,
                versionName = null,
                versionCode = null,
                minSdk = null,
                targetSdk = null,
                appLabel = null,
                permissions = emptyList(),
                xmlText = "<!-- Binary AXML (${bytes.size} bytes) -->"
            )
        }
    }

    private fun decodeBinaryAxml(bytes: ByteArray): ParsedManifestInfo {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.position(8) // Skip file magic & total size

        var strings: List<String> = emptyList()
        var packageName: String? = null
        var versionName: String? = null
        var versionCode: Int? = null
        var minSdk: Int? = null
        var targetSdk: Int? = null
        var appLabel: String? = null
        val permissions = mutableListOf<String>()
        val xmlOut = StringBuilder("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")
        var indent = 0

        while (buf.remaining() >= 8) {
            val chunkStart = buf.position()
            val chunkType = buf.int
            val chunkSize = buf.int
            if (chunkSize < 8 || chunkStart + chunkSize > bytes.size) break

            when (chunkType) {
                CHUNK_STRING_POOL -> {
                    strings = parseStringPool(bytes, chunkStart)
                }
                CHUNK_RESOURCE_IDS, CHUNK_START_NAMESPACE, CHUNK_END_NAMESPACE, CHUNK_TEXT -> {
                    // Handled structurally; advance past chunk
                }
                CHUNK_START_TAG -> {
                    if (chunkStart + 36 <= bytes.size) {
                        buf.position(chunkStart + 16) // skip header + lineNumber + 0xFFFFFFFF
                        val nsIdx = buf.int
                        val nameIdx = buf.int
                        val attrStart = buf.short.toInt() and 0xFFFF
                        val attrSize = buf.short.toInt() and 0xFFFF
                        val attrCount = buf.short.toInt() and 0xFFFF

                        val tagName = strings.getOrNull(nameIdx) ?: "tag"
                        val indentStr = "  ".repeat(indent)
                        xmlOut.append(indentStr).append("<").append(tagName)

                        val attrsBase = chunkStart + 16 + attrStart
                        for (i in 0 until attrCount) {
                            val offset = attrsBase + i * maxOf(20, attrSize)
                            if (offset + 20 > chunkStart + chunkSize) break
                            buf.position(offset)
                            val attrNsIdx = buf.int
                            val attrNameIdx = buf.int
                            val rawValIdx = buf.int
                            val valueType = (buf.get(offset + 15).toInt() and 0xFF)
                            val data = buf.getInt(offset + 16)

                            val attrName = strings.getOrNull(attrNameIdx) ?: "attr_$i"
                            val nsPrefix = if (attrNsIdx >= 0) "android:" else ""
                            val attrValue = when {
                                rawValIdx >= 0 && rawValIdx < strings.size -> strings[rawValIdx]
                                valueType == 0x03 && data in strings.indices -> strings[data]
                                valueType == 0x10 -> data.toString()
                                valueType == 0x11 -> "0x${data.toUInt().toString(16)}"
                                valueType == 0x12 -> if (data != 0) "true" else "false"
                                valueType == 0x01 -> "@0x${data.toUInt().toString(16)}"
                                else -> data.toString()
                            }

                            xmlOut.append("\n").append(indentStr).append("    ")
                                .append(nsPrefix).append(attrName)
                                .append("=\"").append(attrValue).append("\"")

                            when (tagName) {
                                "manifest" -> when (attrName) {
                                    "package" -> packageName = attrValue
                                    "versionName" -> versionName = attrValue
                                    "versionCode" -> versionCode = attrValue.toIntOrNull()
                                }
                                "uses-sdk" -> when (attrName) {
                                    "minSdkVersion" -> minSdk = attrValue.toIntOrNull()
                                    "targetSdkVersion" -> targetSdk = attrValue.toIntOrNull()
                                }
                                "application" -> if (attrName == "label" && !attrValue.startsWith("@0x")) {
                                    appLabel = attrValue
                                }
                                "uses-permission", "uses-permission-sdk-23" -> {
                                    if (attrName == "name" && attrValue.isNotBlank()) {
                                        permissions.add(attrValue)
                                    }
                                }
                            }
                        }
                        xmlOut.append(">\n")
                        indent++
                    }
                }
                CHUNK_END_TAG -> {
                    if (chunkStart + 24 <= bytes.size) {
                        buf.position(chunkStart + 20)
                        val nameIdx = buf.int
                        val tagName = strings.getOrNull(nameIdx) ?: "tag"
                        indent = maxOf(0, indent - 1)
                        xmlOut.append("  ".repeat(indent)).append("</").append(tagName).append(">\n")
                    }
                }
            }
            buf.position(chunkStart + chunkSize)
        }

        return ParsedManifestInfo(
            packageName = packageName,
            versionName = versionName,
            versionCode = versionCode,
            minSdk = minSdk,
            targetSdk = targetSdk,
            appLabel = appLabel,
            permissions = permissions.distinct(),
            xmlText = xmlOut.toString()
        )
    }

    private fun parseStringPool(bytes: ByteArray, chunkStart: Int): List<String> {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val stringCount = buf.getInt(chunkStart + 8)
        val flags = buf.getInt(chunkStart + 16)
        val stringsStart = buf.getInt(chunkStart + 20)
        val isUtf8 = (flags and (1 shl 8)) != 0

        val offsetsBase = chunkStart + 28
        val dataBase = chunkStart + stringsStart
        val result = ArrayList<String>(maxOf(0, minOf(stringCount, 8000)))

        for (i in 0 until minOf(stringCount, 8000)) {
            if (offsetsBase + i * 4 + 4 > bytes.size) break
            val strOffset = buf.getInt(offsetsBase + i * 4)
            var pos = dataBase + strOffset
            if (pos < 0 || pos >= bytes.size) {
                result.add("")
                continue
            }
            if (isUtf8) {
                // Skip UTF-16 char len
                val b1 = bytes[pos++].toInt() and 0xFF
                if ((b1 and 0x80) != 0 && pos < bytes.size) pos++
                // Read UTF-8 byte len
                if (pos >= bytes.size) { result.add(""); continue }
                var byteLen = bytes[pos++].toInt() and 0xFF
                if ((byteLen and 0x80) != 0 && pos < bytes.size) {
                    byteLen = ((byteLen and 0x7F) shl 8) or (bytes[pos++].toInt() and 0xFF)
                }
                val end = minOf(bytes.size, pos + maxOf(0, byteLen))
                result.add(String(bytes, pos, end - pos, StandardCharsets.UTF_8))
            } else {
                if (pos + 2 > bytes.size) { result.add(""); continue }
                var charLen = buf.getShort(pos).toInt() and 0xFFFF
                pos += 2
                if ((charLen and 0x8000) != 0 && pos + 2 <= bytes.size) {
                    charLen = ((charLen and 0x7FFF) shl 16) or (buf.getShort(pos).toInt() and 0xFFFF)
                    pos += 2
                }
                val byteLen = charLen * 2
                val end = minOf(bytes.size, pos + maxOf(0, byteLen))
                result.add(String(bytes, pos, end - pos, StandardCharsets.UTF_16LE))
            }
        }
        return result
    }

    private fun parsePlainTextXml(xml: String): ParsedManifestInfo {
        val pkg = Regex("""package\s*=\s*"([^"]+)"""").find(xml)?.groupValues?.get(1)
        val vName = Regex("""android:versionName\s*=\s*"([^"]+)"""").find(xml)?.groupValues?.get(1)
        val vCode = Regex("""android:versionCode\s*=\s*"(\d+)"""").find(xml)?.groupValues?.get(1)?.toIntOrNull()
        val minSdk = Regex("""android:minSdkVersion\s*=\s*"(\d+)"""").find(xml)?.groupValues?.get(1)?.toIntOrNull()
        val targetSdk = Regex("""android:targetSdkVersion\s*=\s*"(\d+)"""").find(xml)?.groupValues?.get(1)?.toIntOrNull()
        val label = Regex("""android:label\s*=\s*"([^"@][^"]*)"""").find(xml)?.groupValues?.get(1)
        val perms = Regex("""<uses-permission[^>]*android:name\s*=\s*"([^"]+)"""").findAll(xml)
            .map { it.groupValues[1] }.distinct().toList()
        return ParsedManifestInfo(pkg, vName, vCode, minSdk, targetSdk, label, perms, xml)
    }
}
