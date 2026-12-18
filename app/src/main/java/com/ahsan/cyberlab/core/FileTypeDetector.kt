package com.ahsan.cyberlab.core

/**
 * File-type identification by magic bytes (file signatures).
 * Pure JVM — no Android dependency.
 */
object FileTypeDetector {

    data class FileType(val name: String, val extension: String, val mime: String, val description: String)

    private data class Signature(val magic: ByteArray, val offset: Int, val type: FileType)

    private val signatures = listOf(
        Signature(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A), 0,
            FileType("PNG image", "png", "image/png", "Portable Network Graphics image")),
        Signature(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()), 0,
            FileType("JPEG image", "jpg", "image/jpeg", "JPEG image (JFIF/Exif)")),
        Signature(byteArrayOf(0x47, 0x49, 0x46, 0x38), 0,
            FileType("GIF image", "gif", "image/gif", "Graphics Interchange Format image")),
        Signature(byteArrayOf(0x25, 0x50, 0x44, 0x46), 0,
            FileType("PDF document", "pdf", "application/pdf", "Portable Document Format")),
        Signature(byteArrayOf(0x50, 0x4B, 0x03, 0x04), 0,
            FileType("ZIP archive", "zip", "application/zip", "ZIP archive (also APK/JAR/DOCX/XLSX container)")),
        Signature(byteArrayOf(0x50, 0x4B, 0x05, 0x06), 0,
            FileType("ZIP archive (empty)", "zip", "application/zip", "Empty ZIP archive")),
        Signature(byteArrayOf(0x7F, 0x45, 0x4C, 0x46), 0,
            FileType("ELF executable", "elf", "application/x-elf", "Linux ELF executable — never execute unknown files")),
        Signature(byteArrayOf(0x4D, 0x5A), 0,
            FileType("PE executable", "exe", "application/x-msdownload", "Windows PE executable — never execute unknown files")),
        Signature(byteArrayOf(0x52, 0x49, 0x46, 0x46), 0,
            FileType("RIFF container", "riff", "application/octet-stream", "RIFF container (WAV/AVI/WebP)")),
        Signature(byteArrayOf(0x1F, 0x8B.toByte()), 0,
            FileType("GZIP archive", "gz", "application/gzip", "GZIP compressed archive")),
        Signature(byteArrayOf(0x42, 0x4D), 0,
            FileType("BMP image", "bmp", "image/bmp", "Windows Bitmap image")),
        Signature(byteArrayOf(0x00, 0x00, 0x01, 0x00), 0,
            FileType("ICO icon", "ico", "image/x-icon", "Windows icon file")),
        Signature(byteArrayOf(0x25, 0x21, 0x3C, 0x3C), 0,
            FileType("PostScript", "ps", "application/postscript", "PostScript document")),
        Signature(byteArrayOf(0xFF.toByte(), 0xFE.toByte()), 0,
            FileType("UTF-16LE text", "txt", "text/plain", "UTF-16LE encoded text")),
        Signature(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), 0,
            FileType("UTF-8 text (BOM)", "txt", "text/plain", "UTF-8 text with byte-order mark")),
        Signature(byteArrayOf(0xCA.toByte(), 0xFE.toByte(), 0xBA.toByte(), 0xBE.toByte()), 0,
            FileType("Java class / Mach-O", "class", "application/java-vm", "Java class file or Mach-O universal binary")),
        Signature(byteArrayOf(0x64, 0x65, 0x78, 0x0A), 0,
            FileType("DEX bytecode", "dex", "application/octet-stream", "Android Dalvik executable (inside APKs)")),
        Signature(byteArrayOf(0x03, 0x00, 0x08, 0x00), 0,
            FileType("Android binary XML", "axml", "application/octet-stream", "Android binary XML (e.g. AndroidManifest.xml)"))
    )

    /** Identifies a file from its first bytes. Returns null when no known signature matches. */
    fun identify(bytes: ByteArray): FileType? {
        for (sig in signatures) {
            if (bytes.size < sig.offset + sig.magic.size) continue
            var match = true
            for (i in sig.magic.indices) {
                if (bytes[sig.offset + i] != sig.magic[i]) { match = false; break }
            }
            if (match) return sig.type
        }
        return null
    }

    /** True when the file is an APK: a ZIP whose first entries include AndroidManifest.xml / classes.dex. */
    fun looksLikeApk(bytes: ByteArray): Boolean {
        if (identify(bytes)?.extension != "zip") return false
        val text = String(bytes, 0, minOf(bytes.size, 65536), Charsets.ISO_8859_1)
        return text.contains("AndroidManifest.xml")
    }

    /** Hex dump of the first [count] bytes, for display. */
    fun hexHeader(bytes: ByteArray, count: Int = 16): String {
        return bytes.take(count).joinToString(" ") { String.format("%02X", it.toInt() and 0xFF) }
    }
}
