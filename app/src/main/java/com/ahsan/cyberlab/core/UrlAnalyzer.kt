package com.ahsan.cyberlab.core

import java.net.IDN
import java.net.URI

/**
 * Real URL analysis using java.net.URI.
 *
 * SAFETY: this analyzer NEVER fetches a URL, NEVER sends credentials and
 * NEVER follows redirects over the network. Redirect-chain analysis works
 * only on text the user pastes (e.g. a list of URLs, or a shortener chain
 * they already observed). No INTERNET permission is requested by the app.
 */
object UrlAnalyzer {

    enum class Severity { LOW, MEDIUM, HIGH }

    data class Indicator(val severity: Severity, val code: String, val message: String)

    data class UrlReport(
        val rawInput: String,
        val valid: Boolean,
        val scheme: String?,
        val host: String?,
        val port: Int,
        val path: String?,
        val query: String?,
        val userInfo: String?,
        val isIpHost: Boolean,
        val isPunycode: Boolean,
        val decodedHost: String?,
        val subdomainCount: Int,
        val score: Int,               // 0..100, higher = more suspicious
        val riskLevel: String,        // SAFE / LOW / MEDIUM / HIGH
        val indicators: List<Indicator>
    )

    private val suspiciousKeywords = listOf(
        "login", "verify", "secure", "account", "update", "confirm", "bank",
        "password", "free", "prize", "winner", "urgent", "suspended",
        "wallet", "crypto", "gift", "offer", "signin", "auth"
    )

    private val suspiciousTlds = setOf(
        "tk", "ml", "ga", "cf", "gq", "xyz", "top", "club", "online",
        "site", "fun", "buzz", "work", "live", "click"
    )

    private val knownShorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd",
        "buff.ly", "adf.ly", "bit.do", "mcaf.ee", "su.pr", "shorturl.at"
    )

    private val trustedBrands = listOf(
        "google", "facebook", "microsoft", "apple", "amazon", "paypal",
        "bikash", "nagad", "daraz", "brac", "dbbl", "islamibank"
    )

    fun analyze(rawInput: String): UrlReport {
        val input = rawInput.trim()
        val indicators = mutableListOf<Indicator>()
        var score = 0

        val uri: URI? = try {
            val withScheme = if (input.contains("://")) input else "https://$input"
            URI(withScheme)
        } catch (e: Exception) {
            null
        }

        if (uri == null || uri.host.isNullOrBlank() && !looksLikeBareHost(input)) {
            return UrlReport(
                rawInput = input, valid = false, scheme = null, host = null, port = -1,
                path = null, query = null, userInfo = null, isIpHost = false,
                isPunycode = false, decodedHost = null, subdomainCount = 0,
                score = 0, riskLevel = "INVALID",
                indicators = listOf(Indicator(Severity.HIGH, "INVALID_URL", "Could not parse this as a URL."))
            )
        }

        val host = (uri.host ?: input.substringBefore("/").substringBefore("?")).lowercase()
        val scheme = uri.scheme?.lowercase()
        val userInfo = uri.userInfo
        val port = uri.port

        // 1. Scheme
        if (scheme != null && scheme != "https") {
            indicators += Indicator(Severity.MEDIUM, "NOT_HTTPS", "Scheme is '$scheme', not HTTPS — data would not be encrypted.")
            score += 15
        }

        // 2. Credentials embedded in the URL (user:pass@host) — classic phishing trick
        if (userInfo != null) {
            indicators += Indicator(Severity.HIGH, "USERINFO_OBFUSCATION", "URL contains credentials before '@' — the real host is after the last '@'.")
            score += 30
        }
        if ("@" in input) {
            indicators += Indicator(Severity.HIGH, "AT_SIGN", "URL contains '@' — attackers hide the real domain behind it.")
            score += 25
        }

        // 3. IP address as host (decimal, hex or dotted)
        val isIp = isIpHost(host)
        if (isIp) {
            indicators += Indicator(Severity.HIGH, "IP_HOST", "Host is a raw IP address, not a domain name — common in phishing.")
            score += 30
        }

        // 4. Punycode / IDN homograph
        val isPuny = host.contains("xn--")
        var decoded: String? = null
        if (isPuny) {
            decoded = try { IDN.toUnicode(host) } catch (e: Exception) { null }
            indicators += Indicator(Severity.HIGH, "PUNYCODE", "Host uses punycode (xn--) — it may visually imitate a trusted brand. Decoded: ${decoded ?: "unreadable"}.")
            score += 30
        }

        // 5. Excessive subdomains
        val labels = host.split(".").filter { it.isNotEmpty() }
        val subdomains = (labels.size - 2).coerceAtLeast(0)
        if (subdomains >= 3) {
            indicators += Indicator(Severity.MEDIUM, "MANY_SUBDOMAINS", "$subdomains subdomains — deep nesting is used to bury the real domain.")
            score += 15
        }

        // 6. Suspicious TLD
        val tld = labels.lastOrNull()
        if (tld in suspiciousTlds) {
            indicators += Indicator(Severity.MEDIUM, "SUSPICIOUS_TLD", "Top-level domain '.$tld' is frequently abused by phishing sites.")
            score += 10
        }

        // 7. Suspicious keywords
        val foundKeywords = suspiciousKeywords.filter { host.contains(it) || (uri.path ?: "").contains(it) }
        if (foundKeywords.isNotEmpty()) {
            indicators += Indicator(Severity.MEDIUM, "SUSPICIOUS_KEYWORDS", "Contains urgency/account keywords: ${foundKeywords.joinToString(", ")}.")
            score += 10
        }

        // 8. Brand impersonation: trusted brand name in a subdomain / look-alike domain
        val brandHit = trustedBrands.firstOrNull { host.contains(it) && !host.endsWith(".$it.com") && host != "$it.com" && !host.endsWith(".$it.com.bd") }
        if (brandHit != null) {
            indicators += Indicator(Severity.HIGH, "BRAND_IMPERSONATION", "Contains the brand name '$brandHit' but is not that brand's official domain.")
            score += 25
        }

        // 9. Long URL / excessive encoding
        if (input.length > 120) {
            indicators += Indicator(Severity.LOW, "VERY_LONG_URL", "Unusually long URL (${input.length} chars) — often hides the true destination.")
            score += 5
        }
        if (input.contains("%") && Regex("%[0-9A-Fa-f]{2}").findAll(input).count() > 5) {
            indicators += Indicator(Severity.MEDIUM, "HEAVY_ENCODING", "Heavy percent-encoding — used to disguise the real host or path.")
            score += 10
        }

        // 10. URL shortener
        if (host in knownShorteners) {
            indicators += Indicator(Severity.MEDIUM, "URL_SHORTENER", "URL shortener hides the final destination — expand it in a safe sandbox before trusting it.")
            score += 15
        }

        // 11. Non-standard port
        if (port != -1 && port != 80 && port != 443) {
            indicators += Indicator(Severity.LOW, "UNUSUAL_PORT", "Non-standard port $port.")
            score += 5
        }

        // 12. Hex-encoded IP
        if (Regex("^0x[0-9a-fA-F]+$").matches(host)) {
            indicators += Indicator(Severity.HIGH, "HEX_IP", "Host is a hexadecimal IP address — a known obfuscation.")
            score += 30
        }

        val finalScore = score.coerceIn(0, 100)
        val risk = when {
            finalScore >= 60 -> "HIGH"
            finalScore >= 30 -> "MEDIUM"
            finalScore >= 10 -> "LOW"
            else -> "SAFE"
        }
        if (indicators.isEmpty()) {
            indicators += Indicator(Severity.LOW, "NO_INDICATORS", "No suspicious indicators found in the URL structure itself. This does not guarantee the site is safe.")
        }

        return UrlReport(
            rawInput = input, valid = true, scheme = scheme, host = host, port = port,
            path = uri.path, query = uri.query, userInfo = userInfo, isIpHost = isIp,
            isPunycode = isPuny, decodedHost = decoded, subdomainCount = subdomains,
            score = finalScore, riskLevel = risk, indicators = indicators
        )
    }

    /** Analyses a pasted redirect chain (one URL per line). No network calls are made. */
    fun analyzeRedirectChain(pastedChain: String): List<UrlReport> {
        return pastedChain.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { analyze(it) }
    }

    /** Generates a clearly fictional training URL on a .example / .test domain — never a real site. */
    fun generateFictionalMaliciousUrl(kind: String = "bank"): String {
        val templates = mapOf(
            "bank" to "http://secure-verify-bank-login.example-train.tk/login?account=update&urgent=1",
            "delivery" to "https://parcel-track-verify.example-train.xyz/delivery?id=88412&confirm=now",
            "social" to "http://faceb00k-secure-login.example-train.ml/verify?u=you",
            "prize" to "https://you-won-prize-2026.example-train.top/claim?winner=1&free=1",
            "crypto" to "http://wallet-secure-update.example-train.ga/auth?verify=wallet"
        )
        return templates[kind] ?: templates.getValue("bank")
    }

    /** Inspects text decoded from a QR code (user pastes the decoded content). */
    fun inspectQrContent(content: String): UrlReport {
        val trimmed = content.trim()
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.contains("://")) {
            analyze(trimmed)
        } else {
            analyze("https://$trimmed")
        }
    }

    private fun looksLikeBareHost(input: String): Boolean {
        return input.contains(".") && !input.contains(" ")
    }

    private fun isIpHost(host: String): Boolean {
        val dotted = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)
        val hex = Regex("^0x[0-9a-fA-F]+$").matches(host)
        val decimal = host.toLongOrNull() != null && host.all { it.isDigit() }
        return dotted || hex || decimal
    }
}
