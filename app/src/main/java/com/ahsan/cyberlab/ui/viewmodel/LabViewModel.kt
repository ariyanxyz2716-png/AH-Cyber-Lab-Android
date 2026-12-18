package com.ahsan.cyberlab.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahsan.cyberlab.core.ApkAnalyzer
import com.ahsan.cyberlab.core.AttackScenarioCenter
import com.ahsan.cyberlab.core.FileTypeDetector
import com.ahsan.cyberlab.core.ForensicsLab
import com.ahsan.cyberlab.core.HashUtils
import com.ahsan.cyberlab.core.ImageAnalyzerCore
import com.ahsan.cyberlab.core.MalwareBehaviorLab
import com.ahsan.cyberlab.core.PhishingLab
import com.ahsan.cyberlab.core.UrlAnalyzer
import com.ahsan.cyberlab.data.HistoryStore
import com.ahsan.cyberlab.data.ImageAnalyzer
import com.ahsan.cyberlab.data.PdfReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared ViewModel (MVVM) for all eight modules.
 * Heavy work (file reading, hashing, APK parsing) runs on Dispatchers.IO.
 * Nothing here touches the network.
 */
class LabViewModel(application: Application) : AndroidViewModel(application) {

    private val store = HistoryStore(application)
    private val app = application

    private val _historyList = MutableStateFlow(store.loadAll())
    val historyList: StateFlow<List<HistoryStore.HistoryEntry>> = _historyList.asStateFlow()

    // --- URL Lab ---
    private val _urlReport = MutableStateFlow<UrlAnalyzer.UrlReport?>(null)
    val urlReport: StateFlow<UrlAnalyzer.UrlReport?> = _urlReport.asStateFlow()
    private val _redirectReports = MutableStateFlow<List<UrlAnalyzer.UrlReport>>(emptyList())
    val redirectReports: StateFlow<List<UrlAnalyzer.UrlReport>> = _redirectReports.asStateFlow()

    // --- Phishing Lab ---
    private val _phishingResult = MutableStateFlow<String?>(null)
    val phishingResult: StateFlow<String?> = _phishingResult.asStateFlow()
    private val _formAnalysis = MutableStateFlow<PhishingLab.FormAnalysis?>(null)
    val formAnalysis: StateFlow<PhishingLab.FormAnalysis?> = _formAnalysis.asStateFlow()

    // --- Malware Lab ---
    private val _malwareResult = MutableStateFlow<MalwareBehaviorLab.SimulationResult?>(null)
    val malwareResult: StateFlow<MalwareBehaviorLab.SimulationResult?> = _malwareResult.asStateFlow()

    // --- APK Lab ---
    private val _apkReport = MutableStateFlow<ApkAnalyzer.ApkReport?>(null)
    val apkReport: StateFlow<ApkAnalyzer.ApkReport?> = _apkReport.asStateFlow()
    private val _apkBusy = MutableStateFlow(false)
    val apkBusy: StateFlow<Boolean> = _apkBusy.asStateFlow()

    // --- Image Lab ---
    private val _imageReport = MutableStateFlow<ImageAnalyzer.ImageReport?>(null)
    val imageReport: StateFlow<ImageAnalyzer.ImageReport?> = _imageReport.asStateFlow()
    private val _imageBusy = MutableStateFlow(false)
    val imageBusy: StateFlow<Boolean> = _imageBusy.asStateFlow()

    // --- Forensics Lab ---
    private val _logReport = MutableStateFlow<ForensicsLab.LogReport?>(null)
    val logReport: StateFlow<ForensicsLab.LogReport?> = _logReport.asStateFlow()
    private val _hashResult = MutableStateFlow<Pair<Boolean, String>?>(null)
    val hashResult: StateFlow<Pair<Boolean, String>?> = _hashResult.asStateFlow()
    private val _fileInfo = MutableStateFlow<Triple<String, FileTypeDetector.FileType?, Pair<String, String>>?>(null)
    val fileInfo: StateFlow<Triple<String, FileTypeDetector.FileType?, Pair<String, String>>?> = _fileInfo.asStateFlow()

    // --- Shared status / export ---
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    fun refreshHistory() {
        _historyList.value = store.loadAll()
    }

    private fun record(module: String, title: String, summary: String, riskLevel: String, riskScore: Int) {
        store.add(module, title, summary, riskLevel, riskScore)
        refreshHistory()
    }

    // ---------- URL ----------
    fun analyzeUrl(input: String) {
        val report = UrlAnalyzer.analyze(input)
        _urlReport.value = report
        if (report.valid) {
            record("Malicious URL Lab", report.host ?: input, "Score ${report.score}/100 — ${report.riskLevel}", report.riskLevel, report.score)
        }
    }

    fun analyzeRedirectChain(pasted: String) {
        val reports = UrlAnalyzer.analyzeRedirectChain(pasted)
        _redirectReports.value = reports
        val worst = reports.maxByOrNull { it.score }
        if (worst != null) {
            record("Malicious URL Lab", "Redirect chain (${reports.size} hops)", "Worst hop score ${worst.score}/100 — ${worst.riskLevel}", worst.riskLevel, worst.score)
        }
    }

    fun generateFictionalUrl(kind: String): String = UrlAnalyzer.generateFictionalMaliciousUrl(kind)

    // ---------- Phishing ----------
    fun submitDummyCredentials(templateId: String, user: String, pass: String) {
        val message = PhishingLab.submitDummyCredentials(templateId, user, pass)
        _phishingResult.value = message
        record("Phishing Lab", "Training login — $templateId", "Dummy credentials discarded immediately", "LOW", 0)
    }

    fun analyzeLoginForm(url: String, hasPassword: Boolean, asksOtp: Boolean, asksCard: Boolean, hasHttps: Boolean) {
        val analysis = PhishingLab.analyzeForm(url, hasPassword, asksOtp, asksCard, hasHttps)
        _formAnalysis.value = analysis
        val level = if (analysis.score >= 60) "HIGH" else if (analysis.score >= 30) "MEDIUM" else "LOW"
        record("Phishing Lab", "Form analysis — $url", analysis.verdict, level, analysis.score)
    }

    // ---------- Malware ----------
    fun runMalwareSimulation(family: MalwareBehaviorLab.MalwareFamily) {
        val result = MalwareBehaviorLab.simulate(family)
        _malwareResult.value = result
        record("Malware Behavior Lab", result.title, "Synthetic simulation — ${result.triggeredRules.size} rules triggered", result.severityLabel, result.severityScore)
    }

    // ---------- APK ----------
    fun analyzeApk(uri: Uri, fileName: String) {
        _apkBusy.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                val report = ApkAnalyzer.analyze(fileName, bytes)
                withContext(Dispatchers.Main) {
                    _apkReport.value = report
                    record(
                        "APK Security Analyzer", report.manifest?.packageName ?: fileName,
                        "Risk ${report.riskLevel} — ${report.suspiciousPermissions.size} suspicious permissions",
                        report.riskLevel, report.riskScore
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { _status.value = "APK analysis failed: ${e.message}" }
            } finally {
                _apkBusy.value = false
            }
        }
    }

    // ---------- Image ----------
    fun analyzeImage(uri: Uri, fileName: String) {
        _imageBusy.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val report = ImageAnalyzer.analyze(app, uri, fileName)
                withContext(Dispatchers.Main) {
                    _imageReport.value = report
                    val level = if (report.metadataWarnings.isNotEmpty()) "MEDIUM" else "LOW"
                    record(
                        "Image Security Analyzer", fileName,
                        "${report.fileType?.name ?: "Unknown type"} — ${report.metadataWarnings.size} metadata warnings",
                        level, if (level == "MEDIUM") 40 else 5
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { _status.value = "Image analysis failed: ${e.message}" }
            } finally {
                _imageBusy.value = false
            }
        }
    }

    // ---------- Forensics ----------
    fun analyzeLog(text: String) {
        val report = ForensicsLab.parseLog(text)
        _logReport.value = report
        val level = if (report.suspiciousCount > 5) "HIGH" else if (report.suspiciousCount > 0) "MEDIUM" else "LOW"
        record("Digital Forensics Lab", "Log analysis", "${report.totalLines} lines — ${report.suspiciousCount} suspicious", level, report.suspiciousCount * 10)
    }

    fun verifyFileHash(uri: Uri, fileName: String, expectedHash: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                val type = FileTypeDetector.identify(bytes)
                val hashes = HashUtils.sha256(bytes) to HashUtils.sha512(bytes)
                val (ok, message) = if (expectedHash.isBlank()) {
                    true to "No expected hash supplied — hashes computed for reference only."
                } else {
                    ForensicsLab.verifyHash(bytes, expectedHash)
                }
                withContext(Dispatchers.Main) {
                    _fileInfo.value = Triple(fileName, type, hashes)
                    _hashResult.value = ok to message
                    record("Digital Forensics Lab", "Hash verification — $fileName", message, if (ok) "LOW" else "HIGH", if (ok) 0 else 80)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { _status.value = "Hash verification failed: ${e.message}" }
            }
        }
    }

    fun compareImageIntegrity(a: ByteArray, b: ByteArray): Boolean = ImageAnalyzerCore.integrityMatches(a, b)

    // ---------- PDF export ----------
    fun exportPdf(uri: Uri, title: String, lines: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = PdfReportGenerator.writeReport(app, uri, title, lines)
            withContext(Dispatchers.Main) {
                _status.value = if (ok) "PDF report exported." else "PDF export failed."
            }
        }
    }

    fun clearHistory() {
        store.clear()
        refreshHistory()
    }

    fun clearStatus() { _status.value = null }
    fun clearUrlReport() { _urlReport.value = null; _redirectReports.value = emptyList() }
    fun clearPhishing() { _phishingResult.value = null; _formAnalysis.value = null }
    fun clearMalware() { _malwareResult.value = null }
    fun clearApk() { _apkReport.value = null }
    fun clearImage() { _imageReport.value = null }
    fun clearForensics() { _logReport.value = null; _hashResult.value = null; _fileInfo.value = null }
}
