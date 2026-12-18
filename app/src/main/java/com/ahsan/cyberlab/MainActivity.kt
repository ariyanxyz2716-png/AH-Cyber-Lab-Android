package com.ahsan.cyberlab

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ahsan.cyberlab.data.LanguageManager
import com.ahsan.cyberlab.ui.screens.ApkScreen
import com.ahsan.cyberlab.ui.screens.DashboardScreen
import com.ahsan.cyberlab.ui.screens.ForensicsScreen
import com.ahsan.cyberlab.ui.screens.ImageScreen
import com.ahsan.cyberlab.ui.screens.IntelScreen
import com.ahsan.cyberlab.ui.screens.MalwareScreen
import com.ahsan.cyberlab.ui.screens.PhishingScreen
import com.ahsan.cyberlab.ui.screens.ScenarioScreen
import com.ahsan.cyberlab.ui.screens.UrlScreen
import com.ahsan.cyberlab.ui.theme.CyberLabTheme
import com.ahsan.cyberlab.ui.viewmodel.LabViewModel

object Routes {
    const val DASHBOARD = "dashboard"
    const val PHISHING = "phishing"
    const val MALWARE = "malware"
    const val URL = "url"
    const val SCENARIO = "scenario"
    const val APK = "apk"
    const val IMAGE = "image"
    const val FORENSICS = "forensics"
    const val INTEL = "intel"
}

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CyberLabTheme {
                CyberLabApp()
            }
        }
    }
}

@Composable
fun CyberLabApp() {
    val navController = rememberNavController()
    val vm: LabViewModel = viewModel()
    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(vm = vm, onOpen = { route -> navController.navigate(route) })
            }
            composable(Routes.PHISHING) {
                PhishingScreen(vm = vm, onBack = { navController.popBackStack() })
            }
            composable(Routes.MALWARE) {
                MalwareScreen(vm = vm, onBack = { navController.popBackStack() })
            }
            composable(Routes.URL) {
                UrlScreen(vm = vm, onBack = { navController.popBackStack() })
            }
            composable(Routes.SCENARIO) {
                ScenarioScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.APK) {
                ApkScreen(vm = vm, onBack = { navController.popBackStack() })
            }
            composable(Routes.IMAGE) {
                ImageScreen(vm = vm, onBack = { navController.popBackStack() })
            }
            composable(Routes.FORENSICS) {
                ForensicsScreen(vm = vm, onBack = { navController.popBackStack() })
            }
            composable(Routes.INTEL) {
                IntelScreen(vm = vm, onBack = { navController.popBackStack() })
            }
        }
    }
}
