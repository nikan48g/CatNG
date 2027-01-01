package com.v2ray.ang.ui.bento

import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object BentoPreferences {

    private val dockTabsState: MutableStateFlow<List<BentoDestination>> by lazy {
        MutableStateFlow(dockTabs())
    }

    fun dockTabs(): List<BentoDestination> =
        BentoNav.parse(MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_DOCK_TABS))

    /** Dock tabs observable by every composed dock, so an edit in Settings updates it at once. */
    fun dockTabsFlow(): StateFlow<List<BentoDestination>> = dockTabsState.asStateFlow()

    fun saveDockTabs(tabs: List<BentoDestination>) {
        val encoded = BentoNav.encode(tabs)
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_DOCK_TABS, encoded)
        dockTabsState.value = BentoNav.parse(encoded)
    }

    fun settingsTiles(
        available: Collection<String>,
        defaults: List<BentoTileSlot>,
    ): BentoLayout =
        BentoTiles.decode(
            raw = MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_SETTINGS_TILES),
            available = available,
            defaults = defaults,
        )

    fun saveSettingsTiles(layout: BentoLayout) {
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_SETTINGS_TILES, BentoTiles.encode(layout))
    }

    fun dockAutoHide(): Boolean =
        MmkvManager.decodeSettingsBool(AppConfig.PREF_BENTO_DOCK_AUTO_HIDE, true)

    fun saveDockAutoHide(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_DOCK_AUTO_HIDE, enabled)
    }
}
