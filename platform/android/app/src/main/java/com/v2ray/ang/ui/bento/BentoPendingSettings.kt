package com.v2ray.ang.ui.bento

import android.content.Context
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.handler.SettingsChangeManager

/**
 * Applies the restart request left by a settings change as soon as any top-level screen resumes,
 * so a change made in Settings followed by a dock jump to a sibling activity is not lost or
 * delayed until the main screen comes back. The setup-group-tab flag stays for MainActivity, which
 * is the only owner of the group tabs.
 */
object BentoPendingSettings {
    fun applyPendingRestart(context: Context) {
        if (SettingsChangeManager.consumeRestartService()) {
            LauncherManager.restartService(context)
        }
    }
}
