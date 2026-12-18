package com.ahsan.cyberlab.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
import com.ahsan.cyberlab.ui.components.Bullet
import com.ahsan.cyberlab.ui.components.ModuleTopBar
import com.ahsan.cyberlab.ui.components.ResultCard
import com.ahsan.cyberlab.ui.components.SectionTitle
import com.ahsan.cyberlab.ui.components.ThinSpacer
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

/** Security Intelligence Dashboard — local history, statistics, search, export. */
@Composable
fun IntelScreen(vm: LabViewModel, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val history by vm.historyList.collectAsState()
    val status by vm.status.collectAsState()

    val filtered = if (query.isBlank()) history else history.filter {
        it.title.contains(query, ignoreCase = true) ||
            it.summary.contains(query, ignoreCase = true) ||
            it.module.contains(query, ignoreCase = true) ||
            it.riskLevel.contains(query, ignoreCase = true)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val lines = mutableListOf<String>()
            lines += "# Security Intelligence Report"
            lines += "Total analyses: ${history.size}"
            lines += "High risk: ${history.count { it.riskLevel == "HIGH" || it.riskLevel == "CRITICAL" }}"
            lines += "Medium risk: ${history.count { it.riskLevel == "MEDIUM" }}"
            lines += "Low / safe: ${history.count { it.riskLevel == "LOW" || it.riskLevel == "SAFE" }}"
            lines += "## Analysis history"
            history.take(100).forEach { entry ->
                lines += "${entry.timestamp} — [${entry.module}] ${entry.title} — ${entry.riskLevel} (${entry.riskScore}/100). ${entry.summary}"
            }
            vm.exportPdf(uri, "Intelligence Report", lines)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ModuleTopBar(stringResource(R.string.module_intel), stringResource(R.string.desc_intel), onBack)

        Row(modifier = Modifier.fillMaxWidth()) {
            ResultCard(title = stringResource(R.string.total_analyses)) {
                Text(history.size.toString(), style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
            }
        }
        ThinSpacer()
        Text("Risk level statistics:", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Bullet("CRITICAL / HIGH: ${history.count { it.riskLevel == "HIGH" || it.riskLevel == "CRITICAL" }}")
        Bullet("MEDIUM: ${history.count { it.riskLevel == "MEDIUM" }}")
        Bullet("LOW: ${history.count { it.riskLevel == "LOW" }}")
        Bullet("SAFE: ${history.count { it.riskLevel == "SAFE" }}")
        ThinSpacer()
        Text("By module:", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        history.groupBy { it.module }.forEach { (module, entries) ->
            Bullet("$module: ${entries.size}")
        }

        SectionTitle(stringResource(R.string.search))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text(stringResource(R.string.search)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { pdfLauncher.launch("AH-Cyber-Lab-Intelligence-Report.pdf") }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.export_pdf))
            }
            Spacer(modifier = Modifier.padding(4.dp))
            OutlinedButton(onClick = { vm.clearHistory() }, modifier = Modifier.weight(1f)) {
                Text("Clear history")
            }
        }
        status?.let { ThinSpacer(); Text(it) }

        Spacer(modifier = Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            Text(stringResource(R.string.no_history))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered) { entry ->
                    ResultCard(title = "[${entry.module}] ${entry.title}") {
                        Text(entry.summary)
                        ThinSpacer()
                        Text("${entry.timestamp} — ${entry.riskLevel} (${entry.riskScore}/100)", style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
