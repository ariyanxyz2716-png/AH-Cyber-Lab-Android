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
import com.ahsan.cyberlab.ui.components.SectionTitle
import com.ahsan.cyberlab.ui.components.ThinSpacer
import com.ahsan.cyberlab.ui.components.VerticalSpacer
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

/** Image Security Analyzer — EXIF, signatures, hashes, LSB exercise. */
@Composable
fun ImageScreen(vm: LabViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val report by vm.imageReport.collectAsState()
    val busy by vm.imageBusy.collectAsState()
    val scroll = rememberScrollState()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var name = "unknown image"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) name = cursor.getString(index)
            }
            vm.analyzeImage(uri, name)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(scroll)
    ) {
        ModuleTopBar(stringResource(R.string.module_image), stringResource(R.string.desc_image), onBack)
        Text("Pick an image. EXIF metadata, file signature and SHA-256/SHA-512 hashes are read locally. The file is never modified or uploaded.")

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { launcher.launch(arrayOf("image/*")) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy
        ) { Text(stringResource(R.string.pick_file) + " (image)") }
        if (busy) {
            VerticalSpacer()
            CircularProgressIndicator()
        }

        report?.let { r ->
            VerticalSpacer()
            ResultCard(title = r.fileName) {
                KeyValueRow("Size", "${r.fileSizeBytes} bytes")
                KeyValueRow(stringResource(R.string.file_signature), r.fileType?.let { "${it.name} (.${it.extension})" } ?: "Unknown signature")
                r.fileType?.let { KeyValueRow("Description", it.description) }
                ThinSpacer()
                Text(stringResource(R.string.sha256), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                MonoText(r.sha256)
                Text(stringResource(R.string.sha512), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                MonoText(r.sha512)
            }

            SectionTitle(stringResource(R.string.exif))
            if (r.exif.isEmpty()) {
                Text("No EXIF metadata found in this file.")
            } else {
                r.exif.forEach { (key, value) -> KeyValueRow(key, value) }
            }

            SectionTitle("Metadata warnings")
            if (r.metadataWarnings.isEmpty()) {
                Text("No sensitive metadata warnings. (Absence of warnings does not prove a file is safe to share.)")
            } else {
                r.metadataWarnings.forEach { Bullet(it) }
            }

            SectionTitle("Steganography exercise (LSB statistics)")
            Text("Samples analysed: ${r.lsb.sampleCount}")
            Text("LSB '1' ratio: ${"%.4f".format(r.lsb.lsbOneRatio)}")
            Text(r.lsb.chiSquareHint)
            Text(r.lsb.verdict)
        }
    }
}
