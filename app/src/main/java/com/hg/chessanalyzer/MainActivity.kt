package com.hg.chessanalyzer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hg.chessanalyzer.ui.AnalysisScreen
import com.hg.chessanalyzer.ui.HGTheme
import com.hg.chessanalyzer.ui.HistoryScreen
import com.hg.chessanalyzer.ui.HomeScreen
import com.hg.chessanalyzer.ui.LocalPalette
import com.hg.chessanalyzer.ui.ReviewScreen
import com.hg.chessanalyzer.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppViewModel = viewModel()
            HGApp(vm)
        }
    }
}

@Composable
fun HGApp(vm: AppViewModel) {
    HGTheme(vm.settings.appTheme) {
        val p = LocalPalette.current
        val snack = remember { SnackbarHostState() }
        LaunchedEffect(vm.message) {
            vm.message?.let { snack.showSnackbar(it); vm.message = null }
        }
        BackHandler(enabled = vm.stack.size > 1) { vm.back() }
        Box(Modifier.fillMaxSize().background(p.bg).systemBarsPadding()) {
            AnimatedContent(
                targetState = vm.screen,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 12 }) togetherWith fadeOut(tween(140))
                },
                label = "nav",
            ) { s ->
                when (s) {
                    Screen.HOME -> HomeScreen(vm)
                    Screen.ANALYSIS -> AnalysisScreen(vm)
                    Screen.REVIEW -> ReviewScreen(vm)
                    Screen.HISTORY -> HistoryScreen(vm)
                    Screen.SETTINGS -> SettingsScreen(vm)
                }
            }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
        }
    }
}
