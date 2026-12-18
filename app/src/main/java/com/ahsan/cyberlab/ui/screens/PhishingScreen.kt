package com.ahsan.cyberlab.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ahsan.cyberlab.R
import com.ahsan.cyberlab.core.PhishingLab
import com.ahsan.cyberlab.ui.components.Bullet
import com.ahsan.cyberlab.ui.components.ModuleTopBar
import com.ahsan.cyberlab.ui.components.ResultCard
import com.ahsan.cyberlab.ui.components.RiskBadge
import com.ahsan.cyberlab.ui.components.SectionTitle
import com.ahsan.cyberlab.ui.components.ThinSpacer
import com.ahsan.cyberlab.ui.components.VerticalSpacer
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

/**
 * Phishing Lab — fictional local-only training.
 * The mock login screens live inside the app; dummy credentials are accepted
 * and immediately discarded (see PhishingLab.submitDummyCredentials).
 */
@Composable
fun PhishingScreen(vm: LabViewModel, onBack: () -> Unit) {
    var selected by remember { mutableStateOf(PhishingLab.templates.first()) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var formUrl by remember { mutableStateOf("") }
    var hasPassword by remember { mutableStateOf(true) }
    var asksOtp by remember { mutableStateOf(false) }
    var asksCard by remember { mutableStateOf(false) }
    var hasHttps by remember { mutableStateOf(false) }
    val result by vm.phishingResult.collectAsState()
    val formAnalysis by vm.formAnalysis.collectAsState()
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(scroll)
    ) {
        ModuleTopBar(stringResource(R.string.module_phishing), stringResource(R.string.desc_phishing), onBack)
        Text(stringResource(R.string.training_only), color = com.ahsan.cyberlab.ui.theme.CyberAmber)

        SectionTitle("1 · Choose a fictional scenario")
        Row(modifier = Modifier.fillMaxWidth()) {
            PhishingLab.templates.forEach { template ->
                Button(
                    onClick = { selected = template },
                    modifier = Modifier.padding(end = 6.dp)
                ) { Text(template.id.uppercase()) }
            }
        }

        VerticalSpacer()
        ResultCard(title = "Fictional message — ${selected.brand}") {
            Text("From: ${selected.sender}")
            Text("Subject: ${selected.subject}")
            ThinSpacer()
            Text(selected.body)
            ThinSpacer()
            Text("Link: ${selected.fakeUrl}", fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
        }

        SectionTitle("2 · Red flags in this message")
        selected.redFlags.forEach { Bullet(it) }

        SectionTitle("3 · Try the fake login (dummy data only)")
        Text("Use obviously fake details, e.g. user@example.com / demo1234.")
        ThinSpacer()
        OutlinedTextField(
            value = username, onValueChange = { username = it },
            label = { Text("Username / email (dummy)") },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password (dummy)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                vm.submitDummyCredentials(selected.id, username, password)
                username = ""
                password = ""
            },
            enabled = username.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Sign in (simulation)") }
        result?.let {
            ThinSpacer()
            Text(it, color = com.ahsan.cyberlab.ui.theme.CyberGreen)
            Text(stringResource(R.string.credentials_discarded))
        }

        SectionTitle("4 · Analyze a real login form you received")
        OutlinedTextField(
            value = formUrl, onValueChange = { formUrl = it },
            label = { Text(stringResource(R.string.enter_url)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        CheckRow("Form has a password field", hasPassword) { hasPassword = it }
        CheckRow("Form asks for an OTP code", asksOtp) { asksOtp = it }
        CheckRow("Form asks for card details", asksCard) { asksCard = it }
        CheckRow("Page uses HTTPS", hasHttps) { hasHttps = it }
        Button(
            onClick = { vm.analyzeLoginForm(formUrl, hasPassword, asksOtp, asksCard, hasHttps) },
            enabled = formUrl.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.analyze)) }
        formAnalysis?.let { analysis ->
            VerticalSpacer()
            ResultCard(title = "Form analysis") {
                RiskBadge(if (analysis.score >= 60) "HIGH" else if (analysis.score >= 30) "MEDIUM" else "LOW", analysis.score)
                ThinSpacer()
                Text(analysis.verdict)
                analysis.indicators.forEach { Bullet(it) }
            }
        }

        SectionTitle(stringResource(R.string.walkthrough))
        PhishingLab.walkthrough(selected).forEach { Bullet(it) }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}
