package com.ahsan.cyberlab.data

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.ahsan.cyberlab.core.FileTypeDetector
import com.ahsan.cyberlab.core.HashUtils
import com.ahsan.cyberlab.core.ImageAnalyzerCore
import java.io.InputStream

/**
 * Android image analysis: EXIF via androidx.exifinterface, file signature,
 * SHA-256/SHA-512 via MessageDigest, LSB steganography exercise.
 * Imported files are read only — never modified, never executed.
 */
object ImageAnalyzer {

    data class ImageReport(
        val fileName: String,
        val fileSizeBytes: Long,
        val fileType: FileTypeDetector.FileType?,
        val sha256: String,
        val sha512: String,
        val exif: Map<String, String>,
        val metadataWarnings: List<String>,
        val lsb: ImageAnalyzerCore.LsbAnalysis
    )

    private val exifTags = listOf(
        ExifInterface.TAG_MAKE to "Make",
        ExifInterface.TAG_MODEL to "Model",
        ExifInterface.TAG_DATETIME to "DateTime",
        ExifInterface.TAG_DATETIME_ORIGINAL to "DateTimeOriginal",
        ExifInterface.TAG_GPS_LATITUDE to "GPSLatitude",
        ExifInterface.TAG_GPS_LONGITUDE to "GPSLongitude",
        ExifInterface.TAG_GPS_LATITUDE_REF to "GPSLatitudeRef",
        ExifInterface.TAG_GPS_LONGITUDE_REF to "GPSLongitudeRef",
        ExifInterface.TAG_SOFTWARE to "Software",
        ExifInterface.TAG_IMAGE_WIDTH to "ImageWidth",
        ExifInterface.TAG_IMAGE_LENGTH to "ImageLength",
        ExifInterface.TAG_FOCAL_LENGTH to "FocalLength",
        ExifInterface.TAG_USER_COMMENT to "UserComment",
        ExifInterface.TAG_IMAGE_DESCRIPTION to "ImageDescription",
        ExifInterface.TAG_ORIENTATION to "Orientation"
    )

    fun analyze(context: Context, uri: Uri, fileName: String): ImageReport {
        val bytes: ByteArray = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: ByteArray(0)
        val exif = readExif(context, uri)
        // LSB exercise on the raw bytes (skip the header so magic bytes do not skew it)
        val lsbSample = if (bytes.size > 64) bytes.copyOfRange(64, minOf(bytes.size, 64 + 8192)) else bytes
        return ImageReport(
            fileName = fileName,
            fileSizeBytes = bytes.size.toLong(),
            fileType = FileTypeDetector.identify(bytes),
            sha256 = HashUtils.sha256(bytes),
            sha512 = HashUtils.sha512(bytes),
            exif = exif,
            metadataWarnings = ImageAnalyzerCore.metadataWarnings(exif),
            lsb = ImageAnalyzerCore.analyzeLsb(lsbSample)
        )
    }

    private fun readExif(context: Context, uri: Uri): Map<String, String> {
        val result = mutableMapOf<String, String>()
        try {
            val input: InputStream? = context.contentResolver.openInputStream(uri)
            input?.use { stream ->
                val exif = ExifInterface(stream)
                for ((tag, label) in exifTags) {
                    exif.getAttribute(tag)?.let { result[label] = it }
                }
                // GPS coordinates as decimals when available
                val latLong = exif.latLong
                if (latLong != null) {
                    result["GPSLatitudeDecimal"] = latLong[0].toString()
                    result["GPSLongitudeDecimal"] = latLong[1].toString()
                }
            }
        } catch (e: Exception) {
            result["Error"] = "EXIF could not be read: ${e.message}"
        }
        return result
    }
}
