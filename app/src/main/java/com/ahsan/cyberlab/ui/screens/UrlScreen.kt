package com.ahsan.cyberlab.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ahsan.cyberlab.R
import com.ahsan.cyberlab.core.UrlAnalyzer
import com.ahsan.cyberlab.ui.components.Bullet
import com.ahsan.cyberlab.ui.components.KeyValueRow
import com.ahsan.cyberlab.ui.components.ModuleTopBar
import com.ahsan.cyberlab.ui.components.ResultCard
import com.ahsan.cyberlab.ui.components.RiskBadge
import com.ahsan.cyberlab.ui.components.SectionTitle
import com.ahsan.cyberlab.ui.components.ThinSpacer
import com.ahsan.cyberlab.ui.components.VerticalSpacer
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

/**
 * Malicious URL Lab — real parsing, no fetching.
 * The app never opens the analysed URL and never follows redirects.
 */
@Composable
fun UrlScreen(vm: LabViewModel, onBack: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var chainInput by remember { mutableStateOf("") }
    var qrInput by remember { mutableStateOf("") }
    val report by vm.urlReport.collectAsState()
    val chain by vm.redirectReports.collectAsState()
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(scroll)
    ) {
        ModuleTopBar(stringResource(R.string.module_url), stringResource(R.string.desc_url), onBack)
        Text("This lab parses URLs only. It never visits them, never follows redirects over the network, and never sends credentials.")

        SectionTitle("1 · Analyze a URL")
        OutlinedTextField(
            value = input, onValueChange = { input = it },
            label = { Text(stringResource(R.string.enter_url)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { vm.analyzeUrl(input) }, enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.analyze))
        }
        report?.let { UrlReportCard(it) }

        SectionTitle("2 · Redirect-chain analysis (paste one URL per line)")
        Text("Paste a chain you already observed — the lab analyses each hop locally. No hop is fetched.")
        OutlinedTextField(
            value = chainInput, onValueChange = { chainInput = it },
            label = { Text("https://short.example/abc\nhttps://final.example/login") },
            modifier = Modifier.fillMaxWidth().height(110.dp), maxLines = 5
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { vm.analyzeRedirectChain(chainInput) }, enabled = chainInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Analyze chain")
        }
        chain.forEachIndexed { index, hop ->
            ThinSpacer()
            Text("Hop ${index + 1}: ${hop.host ?: hop.rawInput}")
            RiskBadge(hop.riskLevel, hop.score)
        }

        SectionTitle("3 · QR code URL inspection")
        Text("Scan the QR code with your camera app, then paste the decoded text here — the lab never opens it.")
        OutlinedTextField(
            value = qrInput, onValueChange = { qrInput = it },
            label = { Text("Paste decoded QR content") },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { vm.analyzeUrl(qrInput) }, enabled = qrInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Inspect QR content")
        }

        SectionTitle("4 · Fictional malicious URL generator (training only)")
        Text("Generates clearly fictional URLs on .example-train domains for training. They cannot resolve to real sites.")
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { input = vm.generateFictionalUrl("bank") }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.generate_fictional_url))
        }
        VerticalSpacer()
    }
}

@Composable
private fun UrlReportCard(report: UrlAnalyzer.UrlReport) {
    VerticalSpacer()
    ResultCard(title = "Analysis result") {
        if (!report.valid) {
            Text(report.indicators.firstOrNull()?.message ?: "Invalid URL.")
            return@ResultCard
        }
        RiskBadge(report.riskLevel, report.score)
        ThinSpacer()
        KeyValueRow("Scheme", report.scheme ?: "—")
        KeyValueRow("Host", report.host ?: "—")
        report.decodedHost?.let { KeyValueRow("Decoded (IDN)", it) }
        KeyValueRow("Port", if (report.port == -1) "default" else report.port.toString())
        KeyValueRow("Path", report.path ?: "/")
        KeyValueRow("Subdomains", report.subdomainCount.toString())
        KeyValueRow("IP host", if (report.isIpHost) "YES" else "no")
        KeyValueRow("Punycode", if (report.isPunycode) "YES" else "no")
        ThinSpacer()
        Text("Indicators:", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        report.indicators.forEach { Bullet("[${it.severity}] ${it.message}") }
    }
}
