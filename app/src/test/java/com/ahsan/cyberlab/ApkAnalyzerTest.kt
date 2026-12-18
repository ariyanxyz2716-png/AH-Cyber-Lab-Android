package com.ahsan.cyberlab

import com.ahsan.cyberlab.core.ApkAnalyzer
import com.ahsan.cyberlab.core.AxmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builds a minimal, valid binary AndroidManifest.xml (AXML) in memory and a
 * synthetic APK (ZIP) around it, then verifies the parser extracts the facts.
 */
class ApkAnalyzerTest {

    private val strings = listOf(
        "manifest",                       // 0
        "package",                        // 1
        "com.example.test",               // 2
        "versionCode",                    // 3
        "versionName",                    // 4
        "1.0",                            // 5
        "uses-sdk",                       // 6
        "minSdkVersion",                  // 7
        "targetSdkVersion",               // 8
        "uses-permission",                // 9
        "name",                           // 10
        "android.permission.CAMERA",      // 11
        "android.permission.INTERNET",    // 12
        "activity",                       // 13
        ".MainActivity",                  // 14
        "http://schemas.android.com/apk/res/android" // 15
    )

    private fun idx(s: String) = strings.indexOf(s)

    private fun utf8StringBytes(s: String): ByteArray {
        val bytes = s.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        out.write(s.length) // utf16 char count (all test strings < 128 chars)
        out.write(bytes.size) // byte length
        out.write(bytes)
        out.write(0)
        return out.toByteArray()
    }

    private fun buildStringPool(): ByteArray {
        val data = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()
        var pos = 0
        for (s in strings) {
            offsets += pos
            val b = utf8StringBytes(s)
            data.write(b)
            pos += b.size
        }
        val stringData = data.toByteArray()
        val stringsStart = 28 + 4 * strings.size
        val chunkSize = stringsStart + stringData.size
        val buf = ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(0x0001)
        buf.putShort(28)
        buf.putInt(chunkSize)
        buf.putInt(strings.size)
        buf.putInt(0) // styleCount
        buf.putInt(0x100) // UTF-8 flag
        buf.putInt(stringsStart)
        buf.putInt(0) // stylesStart
        offsets.forEach { buf.putInt(it) }
        buf.put(stringData)
        return buf.array()
    }

    private fun startElement(nameIdx: Int, attrs: List<Triple<Int, Int, Int>>): ByteArray {
        // attrs: (nsIdx or -1, nameIdx, typedValue: Pair<dataType, data> encoded as dataType<<32 | data)
        val chunkSize = 36 + 20 * attrs.size
        val buf = ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(0x0102)
        buf.putShort(16)
        buf.putInt(chunkSize)
        buf.putInt(1) // lineNumber
        buf.putInt(-1) // comment
        buf.putInt(-1) // ns
        buf.putInt(nameIdx)
        buf.putShort(20) // attributeStart
        buf.putShort(20) // attributeSize
        buf.putShort(attrs.size.toShort())
        buf.putShort((-1).toShort()) // idIndex
        buf.putShort((-1).toShort()) // classIndex
        buf.putShort((-1).toShort()) // styleIndex
        for ((ns, attrName, packed) in attrs) {
            val dataType = (packed ushr 24) and 0xFF
            val data = packed and 0x00FFFFFF
            // NOTE: data values in this test are small; pack dataType in the high byte.
            buf.putInt(ns)
            buf.putInt(attrName)
            buf.putInt(-1) // rawValue
            buf.putShort(8)
            buf.put(0)
            buf.put(dataType.toByte())
            buf.putInt(data)
        }
        return buf.array()
    }

    private fun stringAttr(ns: Int, name: String, value: String): Triple<Int, Int, Int> {
        val packed = (0x03 shl 24) or idx(value)
        return Triple(ns, idx(name), packed)
    }

    private fun intAttr(ns: Int, name: String, value: Int): Triple<Int, Int, Int> {
        val packed = (0x10 shl 24) or value
        return Triple(ns, idx(name), packed)
    }

    private fun buildManifest(): ByteArray {
        val out = ByteArrayOutputStream()
        val pool = buildStringPool()
        val manifestEl = startElement(
            idx("manifest"), listOf(
                stringAttr(-1, "package", "com.example.test"),
                intAttr(-1, "versionCode", 1),
                stringAttr(-1, "versionName", "1.0")
            )
        )
        val sdkEl = startElement(
            idx("uses-sdk"), listOf(
                intAttr(-1, "minSdkVersion", 26),
                intAttr(-1, "targetSdkVersion", 35)
            )
        )
        val permEl = startElement(
            idx("uses-permission"), listOf(
                stringAttr(idx("http://schemas.android.com/apk/res/android"), "name", "android.permission.CAMERA")
            )
        )
        val permEl2 = startElement(
            idx("uses-permission"), listOf(
                stringAttr(idx("http://schemas.android.com/apk/res/android"), "name", "android.permission.INTERNET")
            )
        )
        val activityEl = startElement(
            idx("activity"), listOf(
                stringAttr(idx("http://schemas.android.com/apk/res/android"), "name", ".MainActivity")
            )
        )
        val bodySize = pool.size + manifestEl.size + sdkEl.size + permEl.size + permEl2.size + activityEl.size
        val total = 8 + bodySize
        val header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        header.putShort(0x0003)
        header.putShort(8)
        header.putInt(total)
        out.write(header.array())
        out.write(pool)
        out.write(manifestEl)
        out.write(sdkEl)
        out.write(permEl)
        out.write(permEl2)
        out.write(activityEl)
        return out.toByteArray()
    }

    @Test
    fun axmlParser_extractsManifestFacts() {
        val elements = AxmlParser.parseElements(buildManifest())
        val data = AxmlParser.toManifestData(elements)
        assertEquals("com.example.test", data.packageName)
        assertEquals("1", data.versionCode)
        assertEquals("1.0", data.versionName)
        assertEquals("26", data.minSdk)
        assertEquals("35", data.targetSdk)
        assertTrue(data.permissions.contains("android.permission.CAMERA"))
        assertTrue(data.permissions.contains("android.permission.INTERNET"))
        assertTrue(data.activities.contains(".MainActivity"))
    }

    @Test
    fun axmlParser_handlesEmptyBytes() {
        assertTrue(AxmlParser.parseElements(ByteArray(0)).isEmpty())
        assertTrue(AxmlParser.parseElements(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)).isEmpty())
    }

    @Test
    fun apkAnalyzer_reportsSyntheticApk() {
        val manifestBytes = buildManifest()
        val zipOut = ByteArrayOutputStream()
        ZipOutputStream(zipOut).use { zip ->
            zip.putNextEntry(ZipEntry("AndroidManifest.xml"))
            zip.write(manifestBytes)
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("classes.dex"))
            zip.write(byteArrayOf(0x64, 0x65, 0x78, 0x0A, 0, 0, 0, 0))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("META-INF/MANIFEST.MF"))
            zip.write("Manifest-Version: 1.0\n".toByteArray())
            zip.closeEntry()
        }
        val apkBytes = zipOut.toByteArray()
        val report = ApkAnalyzer.analyze("test.apk", apkBytes)

        assertEquals("com.example.test", report.manifest?.packageName)
        assertEquals("26", report.manifest?.minSdk)
        assertEquals("35", report.manifest?.targetSdk)
        assertEquals(1, report.dexCount)
        assertTrue(report.signingFiles.any { it.contains("MANIFEST.MF") })
        // CAMERA is a suspicious permission (MEDIUM)
        assertTrue(report.suspiciousPermissions.any { it.permission == "android.permission.CAMERA" })
        // INTERNET is not flagged as suspicious
        assertTrue(report.suspiciousPermissions.none { it.permission == "android.permission.INTERNET" })
        assertTrue(report.sha256.length == 64)
    }

    @Test
    fun apkAnalyzer_rejectsNonZip() {
        val report = ApkAnalyzer.analyze("not-an-apk.apk", "this is not a zip file".toByteArray())
        assertTrue(report.parseError != null)
        assertEquals(null, report.manifest)
    }
}
