package com.ahsan.cyberlab.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ahsan.cyberlab.R
import com.ahsan.cyberlab.ui.components.Bullet
import com.ahsan.cyberlab.ui.components.KeyValueRow
import com.ahsan.cyberlab.ui.components.ModuleTopBar
import com.ahsan.cyberlab.ui.components.MonoText
import com.ahsan.cyberlab.ui.components.ResultCard
import com.ahsan.cyberlab.ui.components.SectionTitle
import com.ahsan.cyberlab.ui.components.ThinSpacer
import com.ahsan.cyberlab.ui.components.VerticalSpacer
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

/** Digital Forensics Lab — hash verification, file type, log analysis, PDF export. */
@Composable
fun ForensicsScreen(vm: LabViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    var logText by remember { mutableStateOf("") }
    var expectedHash by remember { mutableStateOf("") }
    val logReport by vm.logReport.collectAsState()
    val hashResult by vm.hashResult.collectAsState()
    val fileInfo by vm.fileInfo.collectAsState()
    val status by vm.status.collectAsState()
    val scroll = rememberScrollState()

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var name = "unknown file"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) name = cursor.getString(index)
            }
            vm.verifyFileHash(uri, name, expectedHash)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val lines = mutableListOf<String>()
            lines += "# Digital Forensics Report"
            fileInfo?.let { (name, type, hashes) ->
                lines += "## File"
                lines += "Name: $name"
                lines += "Type: ${type?.name ?: "Unknown signature"}"
                lines += "SHA-256: ${hashes.first}"
                lines += "SHA-512: ${hashes.second}"
            }
            hashResult?.let { lines += "Verification: ${it.second}" }
            logReport?.let { report ->
                lines += "## Log analysis"
                lines += "Total lines: ${report.totalLines}"
                lines += "Suspicious lines: ${report.suspiciousCount}"
                lines += "Findings: ${report.suspiciousReasons.joinToString("; ")}"
            }
            vm.exportPdf(uri, "Forensics Report", lines)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(scroll)
    ) {
        ModuleTopBar(stringResource(R.string.module_forensics), stringResource(R.string.desc_forensics), onBack)
        Text("Verify file integrity, identify file types and analyse logs — all locally. Evidence is stored only on this device.")

        SectionTitle("1 · Hash verification & file type")
        OutlinedTextField(
            value = expectedHash, onValueChange = { expectedHash = it },
            label = { Text(stringResource(R.string.expected_hash)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { fileLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.pick_file))
        }
        fileInfo?.let { (name, type, hashes) ->
            VerticalSpacer()
            ResultCard(title = name) {
                KeyValueRow(stringResource(R.string.file_signature), type?.let { "${it.name} (.${it.extension})" } ?: "Unknown signature")
                type?.let { KeyValueRow("Description", it.description) }
                ThinSpacer()
                Text(stringResource(R.string.sha256), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                MonoText(hashes.first)
                Text(stringResource(R.string.sha512), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                MonoText(hashes.second)
            }
        }
        hashResult?.let { (ok, message) ->
            ThinSpacer()
            Text(message, color = if (ok) com.ahsan.cyberlab.ui.theme.CyberGreen else com.ahsan.cyberlab.ui.theme.CyberRed)
        }

        SectionTitle("2 · Log analysis")
        OutlinedTextField(
            value = logText, onValueChange = { logText = it },
            label = { Text(stringResource(R.string.enter_log)) },
            modifier = Modifier.fillMaxWidth().height(140.dp), maxLines = 8
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { vm.analyzeLog(logText) }, enabled = logText.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.analyze))
        }
        logReport?.let { report ->
            VerticalSpacer()
            ResultCard(title = "Log report") {
                KeyValueRow("Total lines", report.totalLines.toString())
                KeyValueRow("Suspicious lines", report.suspiciousCount.toString())
                report.levelCounts.forEach { (level, count) ->
                    if (count > 0) KeyValueRow(level.name, count.toString())
                }
                ThinSpacer()
                Text("Findings:", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                if (report.suspiciousReasons.isEmpty()) Text("No suspicious patterns detected.")
                report.suspiciousReasons.forEach { Bullet(it) }
            }
            SectionTitle(stringResource(R.string.evidence_timeline))
            report.entries.filter { it.suspicious }.take(20).forEach { entry ->
                Text("Line ${entry.lineNumber} [${entry.timestamp ?: "?"}] ${entry.level}: ${entry.message.take(120)}")
            }
        }

        SectionTitle("3 · Export forensic report (PDF)")
        Button(onClick = { pdfLauncher.launch("AH-Cyber-Lab-Forensics-Report.pdf") }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.export_pdf))
        }
        status?.let { ThinSpacer(); Text(it) }
    }
}
