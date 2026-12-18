package com.ahsan.cyberlab.core

/**
 * Image security analysis — pure-JVM core.
 * (EXIF reading lives in the Android wrapper [ImageAnalyzer] using
 * androidx.exifinterface; this core covers signatures, hashes and LSB statistics.)
 */
object ImageAnalyzerCore {

    data class LsbAnalysis(
        val sampleCount: Int,
        val lsbOneRatio: Double,     // fraction of LSBs that are 1 (random data ≈ 0.5)
        val chiSquareHint: String,
        val verdict: String
    )

    /**
     * Least-significant-bit statistics over image pixel bytes.
     * A ratio very close to 0.5 with high entropy can hint at hidden data,
     * but it is only an exercise — it never proves steganography.
     */
    fun analyzeLsb(pixelBytes: ByteArray): LsbAnalysis {
        if (pixelBytes.isEmpty()) {
            return LsbAnalysis(0, 0.0, "No pixel data", "No data to analyze.")
        }
        var ones = 0
        for (b in pixelBytes) if (b.toInt() and 1 == 1) ones++
        val ratio = ones.toDouble() / pixelBytes.size
        val deviation = kotlin.math.abs(ratio - 0.5)
        val verdict = when {
            deviation < 0.01 -> "LSB distribution looks random (ratio ${"%.3f".format(ratio)}) — " +
                "consistent with hidden data OR with naturally noisy/compressed pixels. " +
                "Treat as a hint only; verify by other means."
            deviation < 0.05 -> "LSB distribution is close to random — inconclusive."
            else -> "LSB distribution is skewed (ratio ${"%.3f".format(ratio)}) — no strong steganography hint."
        }
        val hint = if (deviation < 0.01) "chi-square: low deviation from uniform" else "chi-square: noticeable deviation"
        return LsbAnalysis(pixelBytes.size, ratio, hint, verdict)
    }

    /** Metadata warnings for fields that commonly leak private information. */
    fun metadataWarnings(exif: Map<String, String>): List<String> {
        val warnings = mutableListOf<String>()
        val lat = exif["GPSLatitude"] ?: exif["GPS Latitude"]
        val lon = exif["GPSLongitude"] ?: exif["GPS Longitude"]
        if (lat != null || lon != null) {
            warnings += "GPS location is embedded in this image — sharing it reveals where it was taken."
        }
        if (exif.keys.any { it.contains("Make", ignoreCase = true) || it.contains("Model", ignoreCase = true) }) {
            warnings += "Device make/model is embedded in the metadata."
        }
        if (exif.keys.any { it.contains("DateTime", ignoreCase = true) }) {
            warnings += "Capture date/time is embedded in the metadata."
        }
        if (exif.keys.any { it.contains("Software", ignoreCase = true) }) {
            warnings += "Editing software is recorded in the metadata."
        }
        if (exif.keys.any { it.contains("UserComment", ignoreCase = true) || it.contains("Description", ignoreCase = true) }) {
            warnings += "A user comment/description is embedded — check it before sharing."
        }
        return warnings
    }

    /** Compares two files by hash — true when identical. */
    fun integrityMatches(bytesA: ByteArray, bytesB: ByteArray): Boolean {
        return HashUtils.sha256(bytesA) == HashUtils.sha256(bytesB)
    }
}
