package com.ahsan.cyberlab.core

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal binary AndroidManifest.xml (AXML) parser.
 * Pure JVM — operates on raw bytes, never executes anything.
 *
 * Format summary (little-endian):
 *  file header: u16 type 0x0003, u16 headerSize 8, u32 size
 *  string-pool chunk 0x0001, resource-map 0x0180 (skipped),
 *  start-namespace 0x0100, end-namespace 0x0101,
 *  start-element 0x0102, end-element 0x0103.
 * Attribute values: typed value, 8 bytes (u16 size, u8 zero, u8 dataType, u32 data).
 */
object AxmlParser {

    data class Attribute(val namespace: String?, val name: String, val value: String)

    data class Element(val name: String, val attributes: List<Attribute>)

    data class ManifestData(
        val packageName: String?,
        val versionCode: String?,
        val versionName: String?,
        val minSdk: String?,
        val targetSdk: String?,
        val permissions: List<String>,
        val activities: List<String>,
        val services: List<String>,
        val receivers: List<String>,
        val providers: List<String>,
        val debuggable: Boolean,
        val allowBackup: Boolean?
    )

    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

    fun parseElements(bytes: ByteArray): List<Element> {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (buf.remaining() < 8) return emptyList()
        val fileType = buf.short.toInt() and 0xFFFF
        if (fileType != 0x0003) return emptyList()
        buf.short // headerSize
        buf.int   // file size

        var strings: List<String> = emptyList()
        val elements = mutableListOf<Element>()

        while (buf.remaining() >= 8) {
            val chunkStart = buf.position()
            val chunkType = buf.short.toInt() and 0xFFFF
            buf.short // headerSize
            val chunkSize = buf.int
            if (chunkSize < 8) break
            val bodyEnd = (chunkStart + chunkSize).coerceAtMost(bytes.size)
            when (chunkType) {
                0x0001 -> { // string pool
                    strings = readStringPool(buf, chunkStart, bodyEnd)
                }
                0x0102 -> { // start element
                    elements += readStartElement(buf, strings)
                }
                else -> {
                    // skip unknown chunk
                }
            }
            buf.position(bodyEnd)
        }
        return elements
    }

    private fun readStringPool(buf: ByteBuffer, chunkStart: Int, bodyEnd: Int): List<String> {
        val stringCount = buf.int
        buf.int // styleCount
        val flags = buf.int
        val stringsStart = buf.int
        buf.int // stylesStart
        val utf8 = (flags and 0x00000100) != 0
        val offsets = IntArray(stringCount) { if (buf.remaining() >= 4) buf.int else 0 }
        val base = chunkStart + stringsStart
        val result = mutableListOf<String>()
        for (i in 0 until stringCount) {
            val pos = base + offsets[i]
            if (pos < 0 || pos >= bytesSize(buf)) { result += ""; continue }
            result += readString(buf, pos, utf8)
        }
        return result
    }

    private fun bytesSize(buf: ByteBuffer): Int = buf.capacity()

    private fun readString(buf: ByteBuffer, pos: Int, utf8: Boolean): String {
        val saved = buf.position()
        buf.position(pos)
        val result = try {
            if (utf8) {
                readUtf8Length(buf) // utf16 char count
                val byteLen = readUtf8Length(buf)
                val bytes = ByteArray(byteLen)
                buf.get(bytes)
                String(bytes, Charsets.UTF_8)
            } else {
                var len = buf.short.toInt() and 0xFFFF
                if (len and 0x8000 != 0) {
                    val high = buf.short.toInt() and 0xFFFF
                    len = ((len and 0x7FFF) shl 16) or high
                }
                val chars = CharArray(len)
                for (i in 0 until len) chars[i] = buf.short.toInt().toChar()
                String(chars)
            }
        } catch (e: Exception) {
            ""
        }
        buf.position(saved)
        return result
    }

    private fun readUtf8Length(buf: ByteBuffer): Int {
        val first = buf.get().toInt() and 0xFF
        return if (first and 0x80 != 0) {
            val second = buf.get().toInt() and 0xFF
            ((first and 0x7F) shl 8) or second
        } else {
            first
        }
    }

    private fun readStartElement(buf: ByteBuffer, strings: List<String>): Element {
        buf.int // lineNumber
        buf.int // comment
        val nsIndex = buf.int
        val nameIndex = buf.int
        buf.short // attributeStart
        buf.short // attributeSize
        val attrCount = buf.short.toInt() and 0xFFFF
        buf.short // idIndex
        buf.short // classIndex
        buf.short // styleIndex
        val name = strings.getOrNull(nameIndex) ?: ""
        val ns = if (nsIndex >= 0) strings.getOrNull(nsIndex) else null
        val attrs = mutableListOf<Attribute>()
        repeat(attrCount) {
            if (buf.remaining() < 20) return@repeat
            val aNs = buf.int
            val aName = buf.int
            val rawValue = buf.int
            buf.short // value size (always 8)
            buf.get() // zero
            val dataType = buf.get().toInt() and 0xFF
            val data = buf.int
            val attrName = strings.getOrNull(aName) ?: ""
            val attrNs = if (aNs >= 0) strings.getOrNull(aNs) else null
            val value = when {
                rawValue != -1 -> strings.getOrNull(rawValue) ?: ""
                dataType == 0x03 -> strings.getOrNull(data) ?: ""
                dataType == 0x12 -> if (data != 0) "true" else "false"
                dataType == 0x10 -> data.toString()
                dataType == 0x11 -> "0x" + Integer.toHexString(data)
                dataType == 0x01 -> "@0x" + Integer.toHexString(data)
                else -> data.toString()
            }
            attrs += Attribute(attrNs, attrName, value)
        }
        return Element(name, attrs)
    }

    /** Extracts manifest-level facts from parsed elements. */
    fun toManifestData(elements: List<Element>): ManifestData {
        var packageName: String? = null
        var versionCode: String? = null
        var versionName: String? = null
        var minSdk: String? = null
        var targetSdk: String? = null
        val permissions = mutableListOf<String>()
        val activities = mutableListOf<String>()
        val services = mutableListOf<String>()
        val receivers = mutableListOf<String>()
        val providers = mutableListOf<String>()
        var debuggable = false
        var allowBackup: Boolean? = null

        for (el in elements) {
            when (el.name) {
                "manifest" -> {
                    packageName = el.attr("package")
                    versionCode = el.attr("versionCode")
                    versionName = el.attr("versionName")
                }
                "uses-sdk" -> {
                    minSdk = el.attr("minSdkVersion")
                    targetSdk = el.attr("targetSdkVersion")
                }
                "uses-permission", "uses-permission-sdk-23", "uses-permission-sdk-m" -> {
                    el.attr("name")?.let { permissions += it }
                }
                "activity", "activity-alias" -> el.attr("name")?.let { activities += it }
                "service" -> el.attr("name")?.let { services += it }
                "receiver" -> el.attr("name")?.let { receivers += it }
                "provider" -> el.attr("name")?.let { providers += it }
                "application" -> {
                    debuggable = el.attr("debuggable") == "true"
                    allowBackup = el.attr("allowBackup")?.toBooleanStrictOrNull()
                }
            }
        }
        return ManifestData(
            packageName = packageName, versionCode = versionCode, versionName = versionName,
            minSdk = minSdk, targetSdk = targetSdk, permissions = permissions,
            activities = activities, services = services, receivers = receivers,
            providers = providers, debuggable = debuggable, allowBackup = allowBackup
        )
    }

    private fun Element.attr(localName: String): String? {
        return attributes.firstOrNull { it.name == localName }?.value
    }

    fun isAndroidAttr(attr: Attribute): Boolean = attr.namespace == ANDROID_NS
}
