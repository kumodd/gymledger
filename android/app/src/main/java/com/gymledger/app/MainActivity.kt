package com.gymledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymledger.app.ui.nav.GymLedgerAppRoot
import com.gymledger.app.ui.theme.GymLedgerTheme
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.viewmodel.GymLedgerViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as GymLedgerApp
        setContent {
            val vm: GymLedgerViewModel = viewModel(factory = GymLedgerViewModel.Factory(app))
            val uiState by vm.uiState.collectAsState()
            GymLedgerTheme(
                appTheme = uiState.settings.theme,
                themePalette = uiState.settings.themePalette
            ) {
                val isDark = LocalGymColors.current.isDark
                val view = LocalView.current
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
                GymLedgerAppRoot(vm = vm, uiState = uiState)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as? GymLedgerApp ?: return
        lifecycleScope.launch {
            app.restTimerController.restoreFromPersistence()
        }
    }
}
