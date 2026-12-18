package com.ahsan.cyberlab.ui.screens

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ahsan.cyberlab.R
import com.ahsan.cyberlab.Routes
import com.ahsan.cyberlab.data.LanguageManager
import com.ahsan.cyberlab.ui.theme.CyberAccent
import com.ahsan.cyberlab.ui.theme.CyberMuted
import com.ahsan.cyberlab.ui.theme.CyberSurfaceLight
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

data class ModuleCard(
    val route: String,
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector
)

private val modules = listOf(
    ModuleCard(Routes.PHISHING, R.string.module_phishing, R.string.desc_phishing, Icons.Filled.Shield),
    ModuleCard(Routes.MALWARE, R.string.module_malware, R.string.desc_malware, Icons.Filled.BugReport),
    ModuleCard(Routes.URL, R.string.module_url, R.string.desc_url, Icons.Filled.Link),
    ModuleCard(Routes.SCENARIO, R.string.module_scenario, R.string.desc_scenario, Icons.Filled.Warning),
    ModuleCard(Routes.APK, R.string.module_apk, R.string.desc_apk, Icons.Filled.Android),
    ModuleCard(Routes.IMAGE, R.string.module_image, R.string.desc_image, Icons.Filled.Image),
    ModuleCard(Routes.FORENSICS, R.string.module_forensics, R.string.desc_forensics, Icons.Filled.Folder),
    ModuleCard(Routes.INTEL, R.string.module_intel, R.string.desc_intel, Icons.Filled.Assessment)
)

@Composable
fun DashboardScreen(vm: LabViewModel, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val history by vm.historyList.collectAsState()
    val lang = LanguageManager.currentLanguage(context)

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Dashboard, contentDescription = null, tint = CyberAccent, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                }
                Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val next = if (lang == LanguageManager.ENGLISH) LanguageManager.BENGALI else LanguageManager.ENGLISH
                    LanguageManager.setLanguage(context, next)
                    (context as? Activity)?.recreate()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceLight),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text(if (lang == LanguageManager.ENGLISH) "বাংলা" else "English")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick stats strip
        val high = history.count { it.riskLevel == "HIGH" || it.riskLevel == "CRITICAL" }
        val medium = history.count { it.riskLevel == "MEDIUM" }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatChip(stringResource(R.string.total_analyses), history.size.toString())
            StatChip(stringResource(R.string.high_risk), high.toString())
            StatChip(stringResource(R.string.medium_risk), medium.toString())
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(modules) { module ->
                Card(
                    modifier = Modifier.fillMaxWidth().height(168.dp).clickable { onOpen(module.route) },
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceLight),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(module.icon, contentDescription = null, tint = CyberAccent, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(stringResource(module.titleRes), style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(module.descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CyberSurfaceLight),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = CyberAccent)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
