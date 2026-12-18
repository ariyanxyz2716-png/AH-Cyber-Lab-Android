package com.ahsan.cyberlab

import com.ahsan.cyberlab.core.UrlAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlAnalyzerTest {

    @Test
    fun safeUrl_scoresLow() {
        val report = UrlAnalyzer.analyze("https://www.google.com/search?q=android")
        assertTrue(report.valid)
        assertEquals("SAFE", report.riskLevel)
        assertTrue(report.score < 10)
    }

    @Test
    fun punycode_isDetected() {
        val report = UrlAnalyzer.analyze("https://xn--pple-43d.com/login")
        assertTrue(report.isPunycode)
        assertTrue(report.score >= 30)
        assertTrue(report.indicators.any { it.code == "PUNYCODE" })
    }

    @Test
    fun atSignObfuscation_isDetected() {
        val report = UrlAnalyzer.analyze("https://www.google.com@evil-login.example-train.tk/verify")
        assertTrue(report.indicators.any { it.code == "AT_SIGN" || it.code == "USERINFO_OBFUSCATION" })
        assertTrue(report.score >= 30)
    }

    @Test
    fun ipHost_isDetected() {
        val report = UrlAnalyzer.analyze("http://192.168.0.15/login?verify=1")
        assertTrue(report.isIpHost)
        assertTrue(report.indicators.any { it.code == "IP_HOST" })
    }

    @Test
    fun hexIp_isDetected() {
        val report = UrlAnalyzer.analyze("http://0xC0A8000F/login")
        assertTrue(report.indicators.any { it.code == "HEX_IP" })
    }

    @Test
    fun suspiciousKeywords_andTld_raiseScore() {
        val report = UrlAnalyzer.analyze("http://secure-verify-bank-login.example-train.tk/login?urgent=1")
        assertTrue(report.score >= 30)
        assertTrue(report.indicators.any { it.code == "SUSPICIOUS_KEYWORDS" })
        assertTrue(report.indicators.any { it.code == "SUSPICIOUS_TLD" })
    }

    @Test
    fun brandImpersonation_isDetected() {
        val report = UrlAnalyzer.analyze("https://paypal-secure-verify.example.com/login")
        assertTrue(report.indicators.any { it.code == "BRAND_IMPERSONATION" })
    }

    @Test
    fun http_isFlagged_notHttps() {
        val report = UrlAnalyzer.analyze("http://example.com/page")
        assertTrue(report.indicators.any { it.code == "NOT_HTTPS" })
    }

    @Test
    fun invalidUrl_isReported() {
        val report = UrlAnalyzer.analyze("not a url at all !!!")
        assertFalse(report.valid)
        assertEquals("INVALID", report.riskLevel)
    }

    @Test
    fun redirectChain_analysesEachHopWithoutFetching() {
        val reports = UrlAnalyzer.analyzeRedirectChain(
            "https://bit.ly/abc123\nhttps://evil-login.example-train.tk/verify"
        )
        assertEquals(2, reports.size)
        assertTrue(reports[0].indicators.any { it.code == "URL_SHORTENER" })
        assertTrue(reports[1].score > reports[0].score)
    }

    @Test
    fun fictionalGenerator_usesNonResolvingTrainingDomains() {
        val url = UrlAnalyzer.generateFictionalMaliciousUrl("bank")
        assertTrue(url.contains("example-train"))
        assertTrue(url.contains("bank"))
    }

    @Test
    fun qrInspection_analysesDecodedContent() {
        val report = UrlAnalyzer.inspectQrContent("https://xn--pple-43d.com/login")
        assertTrue(report.isPunycode)
    }
}
