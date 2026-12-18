package com.ahsan.cyberlab.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Digital Forensics Lab — pure-JVM core.
 * Log parsing, evidence timelines, duplicate detection by hash.
 * PDF generation lives in the Android wrapper (android.graphics.pdf.PdfDocument).
 */
object ForensicsLab {

    enum class LogLevel { DEBUG, INFO, WARN, ERROR, CRITICAL, UNKNOWN }

    data class LogEntry(
        val lineNumber: Int,
        val timestamp: String?,
        val level: LogLevel,
        val message: String,
        val suspicious: Boolean,
        val reason: String?
    )

    data class LogReport(
        val totalLines: Int,
        val entries: List<LogEntry>,
        val levelCounts: Map<LogLevel, Int>,
        val suspiciousCount: Int,
        val suspiciousReasons: List<String>
    )

    data class EvidenceItem(
        val id: String,
        val label: String,
        val timestamp: String,
        val detail: String
    )

    private val suspiciousPatterns: List<Pair<Regex, String>> = listOf(
        Regex("(?i)failed (login|password|auth)") to "Failed login/auth attempts",
        Regex("(?i)(brute.?force|too many attempts)") to "Possible brute-force pattern",
        Regex("(?i)(sql.?injection|union select|drop table)") to "Possible SQL injection attempt",
        Regex("(?i)(unauthorized|forbidden|403)") to "Unauthorized access attempts",
        Regex("(?i)(malware|virus|trojan|ransomware)") to "Malware keyword in logs",
        Regex("(?i)(root|sudo|privilege escalation)") to "Privilege-escalation activity",
        Regex("(?i)(exfiltrat|upload.*unknown|data leak)") to "Possible data exfiltration",
        Regex("(?i)(port scan|nmap)") to "Port-scanning activity",
        Regex("(?i)(exception|stack trace|fatal)") to "Application errors / crashes",
        Regex("(?i)(invalid token|expired token|session hijack)") to "Session/token problems"
    )

    private val timestampPatterns = listOf(
        Regex("\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}"),
        Regex("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2}"),
        Regex("\\d{2}:\\d{2}:\\d{2}")
    )

    /** Parses log text line by line: timestamp, level, message, suspicious flags. */
    fun parseLog(text: String): LogReport {
        val lines = text.lines().filter { it.isNotBlank() }
        val entries = mutableListOf<LogEntry>()
        val reasons = mutableListOf<String>()
        for ((index, line) in lines.withIndex()) {
            val timestamp = timestampPatterns.firstNotNullOfOrNull { it.find(line)?.value }
            val level = when {
                line.contains("CRITICAL", ignoreCase = true) || line.contains("FATAL", ignoreCase = true) -> LogLevel.CRITICAL
                line.contains("ERROR", ignoreCase = true) -> LogLevel.ERROR
                line.contains("WARN", ignoreCase = true) -> LogLevel.WARN
                line.contains("INFO", ignoreCase = true) -> LogLevel.INFO
                line.contains("DEBUG", ignoreCase = true) -> LogLevel.DEBUG
                else -> LogLevel.UNKNOWN
            }
            val hit = suspiciousPatterns.firstOrNull { it.first.containsMatchIn(line) }
            if (hit != null && hit.second !in reasons) reasons += hit.second
            entries += LogEntry(
                lineNumber = index + 1, timestamp = timestamp, level = level,
                message = line.trim(), suspicious = hit != null, reason = hit?.second
            )
        }
        val counts = LogLevel.values().associateWith { level -> entries.count { it.level == level } }
        return LogReport(
            totalLines = lines.size, entries = entries, levelCounts = counts,
            suspiciousCount = entries.count { it.suspicious }, suspiciousReasons = reasons
        )
    }

    /** Builds a chronological evidence timeline from labelled items. */
    fun buildTimeline(items: List<EvidenceItem>): List<EvidenceItem> {
        return items.sortedBy { it.timestamp }
    }

    fun nowIso(): String {
        return DateTimeFormatter.ISO_LOCAL_DATE_TIME.withZone(ZoneId.systemDefault()).format(Instant.now())
    }

    /** Groups files by SHA-256 hash — groups with more than one file are duplicates. */
    fun findDuplicates(files: List<Pair<String, ByteArray>>): Map<String, List<String>> {
        val byHash = mutableMapOf<String, MutableList<String>>()
        for ((name, bytes) in files) {
            byHash.getOrPut(HashUtils.sha256(bytes)) { mutableListOf() } += name
        }
        return byHash.filterValues { it.size > 1 }
    }

    /** Verifies file bytes against an expected hash (SHA-256 or SHA-512, auto-detected by length). */
    fun verifyHash(bytes: ByteArray, expectedHash: String): Pair<Boolean, String> {
        val clean = expectedHash.trim().lowercase()
        return when (clean.length) {
            64 -> {
                val actual = HashUtils.sha256(bytes)
                val ok = actual.equals(clean, ignoreCase = true)
                ok to if (ok) "SHA-256 match — file integrity verified." else "SHA-256 MISMATCH — file may be altered or corrupted. Expected $clean, got $actual."
            }
            128 -> {
                val actual = HashUtils.sha512(bytes)
                val ok = actual.equals(clean, ignoreCase = true)
                ok to if (ok) "SHA-512 match — file integrity verified." else "SHA-512 MISMATCH — file may be altered or corrupted."
            }
            else -> false to "Expected hash must be 64 hex chars (SHA-256) or 128 hex chars (SHA-512)."
        }
    }
}
