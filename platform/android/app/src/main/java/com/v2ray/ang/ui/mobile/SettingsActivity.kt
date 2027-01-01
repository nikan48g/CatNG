package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.ui.bento.BentoNavigator
import com.v2ray.ang.ui.bento.BentoPendingSettings
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.settings.BentoSettingsScreen
import com.v2ray.ang.vm.SettingsViewModel
import kotlinx.coroutines.launch

class SettingsActivity : BaseComponentActivity() {

    private val viewModel: SettingsViewModel by viewModels()

    private val settingsActivityLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            BentoPendingSettings.applyPendingRestart(this)
            val refreshGroups = SettingsChangeManager.consumeSetupGroupTab()
            // Keep the refresh request for the main screen, which consumes it when this screen returns.
            if (refreshGroups) SettingsChangeManager.makeSetupGroupTab()
        }

    override fun onResume() {
        super.onResume()
        BentoPendingSettings.applyPendingRestart(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.refreshSystemVpnSettingsAvailability()
            }
        }
    }

    @Composable
    override fun ScreenContent() {
        BentoSettingsScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
            onModeHelpClicked = { viewModel.openModeHelp(this) },
            onSystemVpnSettingsClicked = { viewModel.openSystemVpnSettings(this) },
            onOpenDestination = { destination ->
                settingsActivityLauncher.launch(BentoNavigator.intent(this, destination))
            },
            onOpenActivity = { activityClass ->
                settingsActivityLauncher.launch(Intent(this, activityClass))
            },
        )
    }
}
