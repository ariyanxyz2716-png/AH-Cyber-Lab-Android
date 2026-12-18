package com.ahsan.cyberlab.core

import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Static APK analyzer.
 *
 * - Reads the APK as a ZIP archive only. NEVER executes anything inside it.
 * - Parses the binary AndroidManifest.xml with [AxmlParser].
 * - Inspects META-INF signing files and the APK Signature Scheme v2 block magic.
 * Pure JVM — unit-testable with synthetic APK bytes.
 */
object ApkAnalyzer {

    data class SuspiciousPermission(val permission: String, val reason: String, val severity: String)

    data class ApkReport(
        val fileName: String,
        val fileSizeBytes: Long,
        val sha256: String,
        val manifest: AxmlParser.ManifestData?,
        val parseError: String?,
        val entryCount: Int,
        val dexCount: Int,
        val hasNativeLibs: Boolean,
        val signingFiles: List<String>,
        val hasV2SignatureBlock: Boolean,
        val suspiciousPermissions: List<SuspiciousPermission>,
        val warnings: List<String>,
        val riskScore: Int,
        val riskLevel: String
    )

    private val suspiciousPermissions: Map<String, Pair<String, String>> = mapOf(
        "android.permission.READ_SMS" to ("Reads SMS messages — often abused to steal OTP codes" to "HIGH"),
        "android.permission.SEND_SMS" to ("Sends SMS — can send premium-rate messages" to "HIGH"),
        "android.permission.RECEIVE_SMS" to ("Intercepts incoming SMS — OTP theft risk" to "HIGH"),
        "android.permission.READ_CALL_LOG" to ("Reads call history" to "MEDIUM"),
        "android.permission.RECORD_AUDIO" to ("Records microphone audio" to "HIGH"),
        "android.permission.CAMERA" to ("Uses the camera" to "MEDIUM"),
        "android.permission.ACCESS_FINE_LOCATION" to ("Precise location tracking" to "MEDIUM"),
        "android.permission.ACCESS_BACKGROUND_LOCATION" to ("Location tracking in the background" to "HIGH"),
        "android.permission.READ_CONTACTS" to ("Reads the contact list" to "MEDIUM"),
        "android.permission.SYSTEM_ALERT_WINDOW" to ("Draws over other apps — overlay / tap-jacking risk" to "HIGH"),
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to ("Accessibility service — can read screen content and input" to "HIGH"),
        "android.permission.REQUEST_INSTALL_PACKAGES" to ("Can install other apps" to "HIGH"),
        "android.permission.BIND_DEVICE_ADMIN" to ("Device-admin rights — hard to remove" to "HIGH"),
        "android.permission.CALL_PHONE" to ("Places calls directly" to "MEDIUM"),
        "android.permission.PROCESS_OUTGOING_CALLS" to ("Monitors outgoing calls" to "MEDIUM"),
        "android.permission.READ_PHONE_STATE" to ("Reads phone identity / call state" to "LOW"),
        "android.permission.WRITE_EXTERNAL_STORAGE" to ("Writes to shared storage" to "LOW"),
        "android.permission.READ_EXTERNAL_STORAGE" to ("Reads shared storage" to "LOW"),
        "android.permission.RECEIVE_BOOT_COMPLETED" to ("Starts automatically at boot" to "LOW")
    )

    fun analyze(fileName: String, bytes: ByteArray): ApkReport = analyze(fileName, bytes, ByteArrayInputStream(bytes))

    fun analyze(fileName: String, bytes: ByteArray, stream: InputStream): ApkReport {
        val sha = HashUtils.sha256(bytes)
        var manifestBytes: ByteArray? = null
        var entryCount = 0
        var dexCount = 0
        var hasNativeLibs = false
        val signingFiles = mutableListOf<String>()
        var parseError: String? = null

        try {
            ZipInputStream(stream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    entryCount++
                    val name = entry.name
                    when {
                        name == "AndroidManifest.xml" -> manifestBytes = zip.readBytes()
                        name.endsWith(".dex") -> dexCount++
                        name.startsWith("lib/") && name.endsWith(".so") -> hasNativeLibs = true
                        name.startsWith("META-INF/") && (name.endsWith(".RSA") || name.endsWith(".SF") || name.endsWith(".MF")) ->
                            signingFiles += name
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } catch (e: Exception) {
            parseError = "Not a readable ZIP/APK archive: ${e.message}"
        }

        val manifest: AxmlParser.ManifestData? = try {
            manifestBytes?.let { AxmlParser.toManifestData(AxmlParser.parseElements(it)) }
        } catch (e: Exception) {
            parseError = "AndroidManifest.xml could not be parsed: ${e.message}"
            null
        }
        if (manifestBytes == null && parseError == null) {
            parseError = "AndroidManifest.xml not found inside the archive."
        }

        val hasV2 = containsBytes(bytes, "APK Sig Block 42".toByteArray(Charsets.US_ASCII))

        val suspicious = (manifest?.permissions ?: emptyList()).mapNotNull { perm ->
            suspiciousPermissions[perm]?.let { (reason, severity) ->
                SuspiciousPermission(perm, reason, severity)
            }
        }

        val warnings = mutableListOf<String>()
        if (manifest?.debuggable == true) warnings += "App is debuggable — a release build should never be debuggable."
        if (manifest?.allowBackup == true) warnings += "allowBackup is true — app data can be extracted via backup."
        if (manifest?.targetSdk.isNullOrBlank()) warnings += "targetSdkVersion is missing."
        if (signingFiles.isEmpty()) warnings += "No META-INF signing files found — the APK may be unsigned."
        if (!hasV2) warnings += "No APK Signature Scheme v2 block detected (v1-only signing is weaker)."
        if (dexCount == 0) warnings += "No classes.dex found — not a normal Android app package."

        var score = 0
        score += suspicious.sumOf { when (it.severity) { "HIGH" -> 15; "MEDIUM" -> 8; else -> 3 } }
        if (manifest?.debuggable == true) score += 15
        if (signingFiles.isEmpty()) score += 10
        if (!hasV2) score += 5
        val finalScore = score.coerceIn(0, 100)
        val level = when {
            finalScore >= 60 -> "HIGH"
            finalScore >= 30 -> "MEDIUM"
            else -> "LOW"
        }

        return ApkReport(
            fileName = fileName, fileSizeBytes = bytes.size.toLong(), sha256 = sha,
            manifest = manifest, parseError = parseError, entryCount = entryCount,
            dexCount = dexCount, hasNativeLibs = hasNativeLibs, signingFiles = signingFiles,
            hasV2SignatureBlock = hasV2, suspiciousPermissions = suspicious,
            warnings = warnings, riskScore = finalScore, riskLevel = level
        )
    }

    private fun containsBytes(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }
}
