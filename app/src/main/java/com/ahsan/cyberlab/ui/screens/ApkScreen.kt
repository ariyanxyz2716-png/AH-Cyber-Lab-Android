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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.ahsan.cyberlab.ui.components.RiskBadge
import com.ahsan.cyberlab.ui.components.SectionTitle
import com.ahsan.cyberlab.ui.components.ThinSpacer
import com.ahsan.cyberlab.ui.components.VerticalSpacer
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

/**
 * APK Security Analyzer — static analysis only.
 * Imported APKs are read as ZIP archives and NEVER executed.
 */
@Composable
fun ApkScreen(vm: LabViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val report by vm.apkReport.collectAsState()
    val busy by vm.apkBusy.collectAsState()
    val scroll = rememberScrollState()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var name = "unknown.apk"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) name = cursor.getString(index)
            }
            vm.analyzeApk(uri, name)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(scroll)
    ) {
        ModuleTopBar(stringResource(R.string.module_apk), stringResource(R.string.desc_apk), onBack)
        Text("Import an APK with the system file picker. It is parsed as a ZIP archive and its binary manifest is read. The APK is never installed or executed, and the file is never modified.")

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { launcher.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*")) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy
        ) { Text(stringResource(R.string.pick_file) + " (.apk)") }
        if (busy) {
            VerticalSpacer()
            CircularProgressIndicator()
        }

        report?.let { r ->
            VerticalSpacer()
            ResultCard(title = "Static security report — ${r.fileName}") {
                RiskBadge(r.riskLevel, r.riskScore)
                ThinSpacer()
                KeyValueRow("Size", "${r.fileSizeBytes} bytes")
                KeyValueRow("Entries", r.entryCount.toString())
                KeyValueRow("DEX files", r.dexCount.toString())
                KeyValueRow("Native libs", if (r.hasNativeLibs) "yes" else "no")
                ThinSpacer()
                Text(stringResource(R.string.sha256), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                MonoText(r.sha256)
            }

            r.parseError?.let { Text("Parse error: $it", color = com.ahsan.cyberlab.ui.theme.CyberRed) }

            r.manifest?.let { m ->
                SectionTitle("Manifest")
                ResultCard(title = "Package & SDK") {
                    KeyValueRow(stringResource(R.string.package_name), m.packageName ?: "—")
                    KeyValueRow("Version code", m.versionCode ?: "—")
                    KeyValueRow("Version name", m.versionName ?: "—")
                    KeyValueRow("minSdk", m.minSdk ?: "—")
                    KeyValueRow("targetSdk", m.targetSdk ?: "—")
                    KeyValueRow("Debuggable", m.debuggable.toString())
                    KeyValueRow("allowBackup", m.allowBackup?.toString() ?: "—")
                }
                SectionTitle(stringResource(R.string.permissions) + " (${m.permissions.size})")
                if (m.permissions.isEmpty()) Text("No permissions declared.")
                m.permissions.forEach { Bullet(it) }
                SectionTitle("Components")
                KeyValueRow(stringResource(R.string.activities), m.activities.size.toString())
                m.activities.forEach { MonoText(it) }
                KeyValueRow(stringResource(R.string.services), m.services.size.toString())
                m.services.forEach { MonoText(it) }
                KeyValueRow(stringResource(R.string.receivers), m.receivers.size.toString())
                m.receivers.forEach { MonoText(it) }
                KeyValueRow("Providers", m.providers.size.toString())
                m.providers.forEach { MonoText(it) }
            }

            SectionTitle("Suspicious permissions")
            if (r.suspiciousPermissions.isEmpty()) Text("None flagged.")
            r.suspiciousPermissions.forEach { p ->
                Bullet("[${p.severity}] ${p.permission} — ${p.reason}")
            }

            SectionTitle(stringResource(R.string.signing))
            KeyValueRow("V2 signature block", if (r.hasV2SignatureBlock) "detected" else "not detected")
            if (r.signingFiles.isEmpty()) Text("No META-INF signing files found.")
            r.signingFiles.forEach { MonoText(it) }

            SectionTitle("Warnings")
            if (r.warnings.isEmpty()) Text("None.")
            r.warnings.forEach { Bullet(it) }
        }
    }
}
