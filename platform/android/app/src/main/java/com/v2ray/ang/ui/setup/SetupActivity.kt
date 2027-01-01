package com.v2ray.ang.ui.setup

import androidx.compose.runtime.Composable
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity

/** Hosts the setup flow when it is opened again from Settings. */
class SetupActivity : BaseComponentActivity() {
    @Composable
    override fun ScreenContent() {
        SetupFlow(replay = true, onFinished = { finish() })
    }
}
