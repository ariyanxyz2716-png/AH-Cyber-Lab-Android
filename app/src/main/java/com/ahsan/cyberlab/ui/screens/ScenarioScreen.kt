package com.ahsan.cyberlab.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ahsan.cyberlab.R
import com.ahsan.cyberlab.core.AttackScenarioCenter
import com.ahsan.cyberlab.ui.components.Bullet
import com.ahsan.cyberlab.ui.components.ModuleTopBar
import com.ahsan.cyberlab.ui.components.ResultCard
import com.ahsan.cyberlab.ui.components.SectionTitle
import com.ahsan.cyberlab.ui.components.VerticalSpacer

/** Attack Scenario Center — scripted, fictional training scenarios. */
@Composable
fun ScenarioScreen(onBack: () -> Unit) {
    var selected by remember { mutableStateOf(AttackScenarioCenter.scenarios.first()) }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(scroll)
    ) {
        ModuleTopBar(stringResource(R.string.module_scenario), stringResource(R.string.desc_scenario), onBack)
        Text("Interactive attack-lifecycle training. Every scenario is fictional and simulated locally.")

        SectionTitle("Choose a scenario")
        AttackScenarioCenter.scenarios.forEach { scenario ->
            Button(
                onClick = { selected = scenario },
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            ) { Text(scenario.title) }
        }

        VerticalSpacer()
        ResultCard(title = selected.title) {
            Text(selected.description)
        }

        SectionTitle(stringResource(R.string.lifecycle))
        selected.lifecycle.forEach { step ->
            Text(step.phase + " — " + step.title, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text(step.description)
            VerticalSpacer()
        }

        SectionTitle(stringResource(R.string.defensive_response))
        selected.defensiveResponse.forEach { Bullet(it) }

        SectionTitle("Key lesson")
        Text(selected.keyLesson)
    }
}
